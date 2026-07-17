from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field


class GenerateVideoRequest(BaseModel):
    """API request body for video generation (not yet implemented)."""
    topic: str = Field(default="High School Mathematics")
    duration_minutes: int = Field(default=5, ge=1)
    requirement: Optional[str] = Field(
        default=None,
        description="Additional requirements for the video generation pipeline"
    )


class VideoResponse(BaseModel):
    """Fixed API response model for both success and failure cases."""
    status_code: int
    message: str
    data: Optional[list] = Field(default=None, description="List of generated video segment dicts")
