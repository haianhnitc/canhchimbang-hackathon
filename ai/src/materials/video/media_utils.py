"""
media_utils.py
──────────────
ffmpeg/ffprobe helpers shared by the video pipeline: probing durations,
padding video/audio so a segment's clip and its narration match in length,
muxing them together, concatenating segment clips, and mixing in quiet
looping background music under the concatenated narration.

Manim's own renderer (via pyav) does not give us a CLI ffmpeg/ffprobe binary
guarantee, so these shell out to the system `ffmpeg`/`ffprobe` explicitly
(installed as an apt package — see Dockerfile).
"""

from __future__ import annotations

import subprocess
from pathlib import Path


def _run(cmd: list[str]) -> None:
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        raise RuntimeError(
            f"Command failed: {' '.join(cmd)}\n{result.stderr[-2000:]}"
        )


def probe_duration(path: Path) -> float:
    """Return the duration of a media file (audio or video), in seconds."""
    cmd = [
        "ffprobe", "-v", "error",
        "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1",
        str(path),
    ]
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        raise RuntimeError(f"ffprobe failed on {path}:\n{result.stderr[-2000:]}")
    return float(result.stdout.strip())


def pad_video_to_duration(video_path: Path, target_seconds: float, out_path: Path) -> None:
    """Re-encode `video_path` to exactly (at least) `target_seconds`, cloning the
    last frame to fill any gap, so it never plays shorter than its narration."""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    current = probe_duration(video_path)
    extra = max(0.0, target_seconds - current)

    vf = f"tpad=stop_mode=clone:stop_duration={extra:.3f}" if extra > 0.05 else None
    cmd = ["ffmpeg", "-y", "-i", str(video_path)]
    if vf:
        cmd += ["-vf", vf]
    cmd += ["-c:v", "libx264", "-pix_fmt", "yuv420p", "-r", "30", str(out_path)]
    _run(cmd)


def pad_audio_to_duration(audio_path: Path, target_seconds: float, out_path: Path) -> None:
    """Pad `audio_path` with trailing silence up to `target_seconds` total."""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    cmd = [
        "ffmpeg", "-y", "-i", str(audio_path),
        "-af", f"apad=whole_dur={target_seconds:.3f}",
        "-ar", "44100", "-c:a", "aac",
        str(out_path),
    ]
    _run(cmd)


def mux_video_audio(video_path: Path, audio_path: Path, out_path: Path) -> None:
    """Combine a (silent) video clip with its narration track into one clip.

    Callers are expected to have already padded both inputs to matching
    durations (see pad_video_to_duration/pad_audio_to_duration) so `-shortest`
    below is just a safety net, not the primary sync mechanism.
    """
    out_path.parent.mkdir(parents=True, exist_ok=True)
    cmd = [
        "ffmpeg", "-y",
        "-i", str(video_path), "-i", str(audio_path),
        "-map", "0:v:0", "-map", "1:a:0",
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-r", "30",
        "-c:a", "aac", "-ar", "44100",
        "-shortest",
        "-movflags", "+faststart",
        str(out_path),
    ]
    _run(cmd)


def add_background_music(
    video_path: Path, music_path: Path, out_path: Path, volume: float = 0.12
) -> None:
    """Mix looping background music under `video_path`'s existing narration track.

    The music is looped to cover the full video and trimmed to match it
    (`duration=first`); `normalize=0` keeps amix from also quieting down the
    narration, so only the music's own `volume` filter controls its level.
    """
    out_path.parent.mkdir(parents=True, exist_ok=True)
    cmd = [
        "ffmpeg", "-y",
        "-i", str(video_path),
        "-stream_loop", "-1", "-i", str(music_path),
        "-filter_complex",
        f"[1:a]volume={volume:.3f}[bg];"
        "[0:a][bg]amix=inputs=2:duration=first:dropout_transition=3:normalize=0[aout]",
        "-map", "0:v:0", "-map", "[aout]",
        "-c:v", "copy",
        "-c:a", "aac", "-ar", "44100",
        "-shortest",
        "-movflags", "+faststart",
        str(out_path),
    ]
    _run(cmd)


def concat_clips(clip_paths: list[Path], out_path: Path) -> None:
    """Concatenate already-muxed segment clips into the final lecture video.

    Each clip's audio was encoded by a separate mux_video_audio() ffmpeg
    process, so their AAC bitstreams aren't guaranteed identical at the byte
    level even with matching settings. Stream-copying them together via the
    concat demuxer's "-c copy" can produce a container that *reports* a valid
    audio stream (right codec, right duration) but doesn't actually play back
    — a well-known ffmpeg concat gotcha. Re-encoding here (decode every clip,
    encode once) avoids that at the cost of one extra pass.
    """
    out_path.parent.mkdir(parents=True, exist_ok=True)
    list_file = out_path.parent / "concat_list.txt"
    list_file.write_text(
        "\n".join(f"file '{p.resolve()}'" for p in clip_paths),
        encoding="utf-8",
    )
    cmd = [
        "ffmpeg", "-y",
        "-f", "concat", "-safe", "0", "-i", str(list_file),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-r", "30",
        "-c:a", "aac", "-ar", "44100",
        "-movflags", "+faststart",
        str(out_path),
    ]
    _run(cmd)
