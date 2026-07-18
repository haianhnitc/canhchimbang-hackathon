"""
pipeline.py (video)
────────────────────
End-to-end lecture → video pipeline, split into two independently-callable
stages so a human can review/edit the generated timeline before committing
to the expensive render:

  generate_content_and_timeline()  — Steps 1-2
    Step 1 → Content clarification (JSON object): expand the raw lecture_content
             into a full, detailed lecture (title, objectives, key concepts, body).
    Step 2 → Timeline planning (JSON array): split the clarified content into
             ordered segments, each with a narration script + visual notes.

  render_video_from_segments()  — Steps 3-4
    Step 3 → Per segment:
               a. Synthesize narration audio (edge-tts) → real audio duration.
               b. Generate + self-heal a Manim scene targeting that duration.
               c. Pad video/audio to matching length, mux into one clip.
    Step 4 → Concatenate all segment clips, then mix in quiet looping background
             music under the narration to produce the final video.

  run_pipeline() composes both, unchanged, for one-shot callers (CLI and the
  all-in-one /videos/generate endpoint) that don't need a review step.

Only Step 2's output uses the shared JSON-array retry helper (src.core.json_utils)
since Step 1 returns a single object; Step 3's Manim retry loop lives in
manim_codegen.py (code, not JSON, so it needs its own recovery strategy).
"""

from __future__ import annotations

import json
import shutil
import uuid
from pathlib import Path

from src import config
from src.core import LLMClient
from src.core.json_utils import call_with_retry
from src.core.storage import upload_asset

from . import media_utils, tts
from .manim_codegen import generate_and_render_scene

PROMPTS_DIR = Path(__file__).parent / "prompts"
_PHASE_1 = PROMPTS_DIR / "phase_1_content_clarification.md"
_PHASE_2 = PROMPTS_DIR / "phase_2_timeline.md"

_CLARIFY_REQUIRED_FIELDS = ("title", "learning_objectives", "key_concepts", "clarified_content")
_TIMELINE_REQUIRED_FIELDS = ["index", "title", "narration_script", "visual_notes"]

_CONTENT_JSON_SYSTEM_PROMPT = (
    "Bạn là trợ lý tạo nội dung giáo dục. Trả lời CHỈ bằng một JSON object hợp lệ, "
    "không có markdown fence, không có văn bản nào khác."
)


def _read_prompt(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def _estimate_segment_count(duration_minutes: int) -> int:
    """Never fewer than 3 (intro/body/summary); see VIDEO_SEGMENT_TARGET_SECONDS
    for why segments are kept short (one focused idea each, not several)."""
    return max(3, round(duration_minutes * 60 / config.VIDEO_SEGMENT_TARGET_SECONDS))


def _clarify_content(client: LLMClient, topic: str, lecture_content: str, requirement: str) -> dict:
    prompt = (
        _read_prompt(_PHASE_1)
        .replace("{topic}", topic)
        .replace("{lecture_content}", lecture_content)
        .replace("{additional_requirements}", requirement)
    )

    last_exc: Exception | None = None
    for _ in range(3):
        try:
            data = client.call_json(
                system_prompt=_CONTENT_JSON_SYSTEM_PROMPT,
                user_prompt=prompt,
                temperature=config.CONTENT_TEMPERATURE,
            )
            missing = [f for f in _CLARIFY_REQUIRED_FIELDS if f not in data]
            if missing:
                raise ValueError(f"Content clarification response missing field(s): {missing}")
            return data
        except ValueError as exc:
            last_exc = exc

    raise ValueError(f"Content clarification failed after 3 attempt(s). Last error: {last_exc}")


def _build_timeline(client: LLMClient, clarified: dict, duration_minutes: int, requirement: str) -> list[dict]:
    segment_count = _estimate_segment_count(duration_minutes)
    prompt = (
        _read_prompt(_PHASE_2)
        .replace("{title}", clarified["title"])
        .replace("{learning_objectives}", json.dumps(clarified["learning_objectives"], ensure_ascii=False))
        .replace("{key_concepts}", json.dumps(clarified["key_concepts"], ensure_ascii=False))
        .replace("{clarified_content}", clarified["clarified_content"])
        .replace("{duration_minutes}", str(duration_minutes))
        .replace("{target_segment_count}", str(segment_count))
        .replace("{additional_requirements}", requirement)
    )
    return call_with_retry(client, prompt, "Timeline", _TIMELINE_REQUIRED_FIELDS)


def generate_content_and_timeline(
    topic: str,
    lecture_content: str,
    duration_minutes: int,
    requirement: str | None = None,
    client: LLMClient | None = None,
) -> dict:
    """
    Execute Steps 1-2 only and return:
      {title, learning_objectives, key_concepts, clarified_content, segments}

    `segments` is meant to be reviewed/edited by a human (or frontend) before
    being passed — as-is or modified — to render_video_from_segments().

    Raises ValueError if content/timeline generation exhausts its retries.
    """
    client = client or LLMClient()
    requirement = requirement or ""

    clarified = _clarify_content(client, topic, lecture_content, requirement)
    timeline = _build_timeline(client, clarified, duration_minutes, requirement)

    return {
        "title": clarified["title"],
        "learning_objectives": clarified["learning_objectives"],
        "key_concepts": clarified["key_concepts"],
        "clarified_content": clarified["clarified_content"],
        "segments": timeline,
    }


def render_video_from_segments(
    segments: list[dict],
    title: str | None = None,
    voice: str | None = None,
    client: LLMClient | None = None,
) -> dict:
    """
    Execute Steps 3-4 only: render each segment (TTS + self-healing Manim +
    mux), then concatenate and mix in background music.

    `segments` must be a list of dicts each with at least: index, title,
    narration_script (visual_notes/planned_duration_seconds optional) — the
    shape produced by generate_content_and_timeline()'s "segments" field,
    optionally edited by a human first.

    Returns a manifest dict:
      {job_id, title, segments, asset, total_duration_seconds}
    `asset` is the Cloudinary upload result (see src.core.storage.upload_asset);
    the local job_dir is deleted after a successful upload.

    Raises ValueError if any segment's Manim render exhausts its retries.
    """
    client = client or LLMClient()

    job_id = uuid.uuid4().hex[:10]
    # Must be absolute: render_scene() runs manim with cwd=job_dir, so a
    # relative job_dir would get re-joined onto itself for any path built
    # from it (e.g. "output/videos/<id>/scenes/x.py" resolved against a cwd
    # of ".../output/videos/<id>" becomes ".../output/videos/<id>/output/videos/<id>/scenes/x.py").
    job_dir = (config.VIDEO_OUTPUT_DIR / job_id).resolve()
    job_dir.mkdir(parents=True, exist_ok=True)

    segments_out: list[dict] = []
    clip_paths: list[Path] = []
    cursor = 0.0

    for seg in segments:
        index = seg["index"]
        seg_title = seg.get("title", f"Segment {index}")
        narration = seg["narration_script"]
        visual_notes = seg.get("visual_notes", "")

        audio_path = job_dir / "audio" / f"segment_{index}.mp3"
        tts.synthesize(narration, audio_path, voice)
        audio_duration = media_utils.probe_duration(audio_path)

        video_path, _code, attempts = generate_and_render_scene(
            client=client,
            segment={"title": seg_title, "narration_script": narration, "visual_notes": visual_notes},
            target_duration=audio_duration,
            job_dir=job_dir,
            index=index,
        )

        # Never let the video cut narration short: the final clip is always
        # at least as long as the audio (video is padded up if it fell short).
        video_duration = media_utils.probe_duration(video_path)
        final_duration = max(video_duration, audio_duration)

        padded_video = job_dir / "padded" / f"segment_{index}.mp4"
        padded_audio = job_dir / "padded" / f"segment_{index}.aac"
        media_utils.pad_video_to_duration(video_path, final_duration, padded_video)
        media_utils.pad_audio_to_duration(audio_path, final_duration, padded_audio)

        clip_path = job_dir / "clips" / f"segment_{index}.mp4"
        media_utils.mux_video_audio(padded_video, padded_audio, clip_path)

        start_time, cursor = cursor, cursor + final_duration

        segments_out.append({
            "index": index,
            "title": seg_title,
            "narration_script": narration,
            "visual_notes": visual_notes,
            "planned_duration_seconds": seg.get("planned_duration_seconds"),
            "audio_duration_seconds": round(audio_duration, 2),
            "video_duration_seconds": round(final_duration, 2),
            "start_time_seconds": round(start_time, 2),
            "end_time_seconds": round(cursor, 2),
            "render_attempts": attempts,
            "manim_scene_path": str((job_dir / "scenes" / f"segment_{index}.py").resolve()),
            "clip_path": str(clip_path.resolve()),
        })
        clip_paths.append(clip_path)

    concat_path = job_dir / "concat.mp4"
    media_utils.concat_clips(clip_paths, concat_path)

    final_path = job_dir / "final.mp4"
    media_utils.add_background_music(
        concat_path,
        config.BACKGROUND_MUSIC_PATH,
        final_path,
        volume=config.BACKGROUND_MUSIC_VOLUME,
    )

    # Upload the finished mp4 to Cloudinary and hand the backend only the URL +
    # metadata. The whole job_dir (scenes, audio, padded clips, final.mp4) is
    # scratch space — delete it once uploaded so renders don't accumulate on disk.
    asset = upload_asset(
        final_path,
        public_id=job_id,
        subfolder="videos",
        resource_type="video",
    )
    shutil.rmtree(job_dir, ignore_errors=True)

    return {
        "job_id": job_id,
        "title": title,
        "segments": segments_out,
        "asset": asset,
        "total_duration_seconds": round(cursor, 2),
    }


def run_pipeline(
    topic: str,
    lecture_content: str,
    duration_minutes: int,
    requirement: str | None = None,
    voice: str | None = None,
    client: LLMClient | None = None,
) -> dict:
    """
    One-shot convenience wrapper (CLI, and the all-in-one /videos/generate
    endpoint): runs generate_content_and_timeline() then immediately
    render_video_from_segments(), with no review step in between.

    Returns a manifest dict:
      {job_id, title, learning_objectives, segments, asset, total_duration_seconds}
    """
    client = client or LLMClient()
    content = generate_content_and_timeline(topic, lecture_content, duration_minutes, requirement, client)
    result = render_video_from_segments(content["segments"], title=content["title"], voice=voice, client=client)
    result["learning_objectives"] = content["learning_objectives"]
    return result
