"""
service.py (video)
───────────────────
Stub orchestration layer. The video generation pipeline (script → storyboard →
narration → verification, mirroring the exam pipeline's step shape) is not
implemented yet.
"""

from __future__ import annotations

from .schemas import GenerateVideoRequest


def generate_video(request: GenerateVideoRequest) -> list[dict]:
    raise NotImplementedError("Video generation pipeline is not implemented yet.")
