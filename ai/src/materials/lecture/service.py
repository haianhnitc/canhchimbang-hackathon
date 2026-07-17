"""
service.py (lecture)
─────────────────────
Stub orchestration layer. The lecture generation pipeline (outline → section
content → examples → verification, mirroring the exam pipeline's step shape)
is not implemented yet.
"""

from __future__ import annotations

from .schemas import GenerateLectureRequest


def generate_lecture(request: GenerateLectureRequest) -> list[dict]:
    raise NotImplementedError("Lecture generation pipeline is not implemented yet.")
