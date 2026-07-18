"""
service.py (video)
───────────────────
Thin orchestration layer over pipeline.py's three entry points:
  - generate_video_content(): Steps 1-2, returns an editable timeline
  - render_video():            Steps 3-4, takes a (possibly edited) timeline
  - generate_video():          one-shot convenience (both, no review step)
"""

from __future__ import annotations

from src.core import LLMClient

from .pipeline import generate_content_and_timeline, render_video_from_segments, run_pipeline
from .schemas import GenerateVideoContentRequest, GenerateVideoFromSegmentsRequest, GenerateVideoRequest


def generate_video_content(request: GenerateVideoContentRequest) -> dict:
    """
    Run Steps 1-2 (content clarification + timeline planning) and return:
      {title, learning_objectives, key_concepts, clarified_content, segments}
    for a human/frontend to review and edit before calling render_video().
    """
    client = LLMClient()
    return generate_content_and_timeline(
        topic=request.topic,
        lecture_content=request.lecture_content,
        duration_minutes=request.duration_minutes,
        requirement=request.requirement,
        client=client,
    )


def render_video(request: GenerateVideoFromSegmentsRequest) -> dict:
    """
    Run Steps 3-4 (per-segment TTS + self-healing Manim render + mux, then
    concat + background music) on the given (possibly human-edited) segments.
    Returns the render manifest:
      {job_id, title, segments, output_path, total_duration_seconds}
    """
    client = LLMClient()
    segments = [seg.model_dump() for seg in request.segments]
    return render_video_from_segments(
        segments,
        title=request.title,
        voice=request.voice,
        client=client,
    )


def generate_video(request: GenerateVideoRequest) -> dict:
    """
    One-shot convenience: run the full lecture → video pipeline (Steps 1-4,
    no review step) and return the render manifest:
      {job_id, title, learning_objectives, segments, output_path, total_duration_seconds}
    """
    client = LLMClient()
    return run_pipeline(
        topic=request.topic,
        lecture_content=request.lecture_content,
        duration_minutes=request.duration_minutes,
        requirement=request.requirement,
        voice=request.voice,
        client=client,
    )
