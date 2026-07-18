"""
service.py (video)
───────────────────
Thin orchestration layer: validates the request, then delegates to
run_pipeline() (content clarification → timeline → per-segment TTS +
self-healing Manim render + mux → final concat).
"""

from __future__ import annotations

from src.core import LLMClient

from .pipeline import run_pipeline
from .schemas import GenerateVideoRequest


def generate_video(request: GenerateVideoRequest) -> dict:
    """
    Run the full lecture → video pipeline and return the render manifest:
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
