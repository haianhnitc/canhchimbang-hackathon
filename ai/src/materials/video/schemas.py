from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field


class GenerateVideoRequest(BaseModel):
    """API request body for video-lecture generation."""
    topic: str = Field(default="High School Mathematics")
    lecture_content: str = Field(
        ...,
        min_length=1,
        description=(
            "Raw lecture content/outline to clarify, expand, and turn into a "
            "narrated, Manim-animated video."
        ),
    )
    duration_minutes: int = Field(
        default=5, ge=1, le=30,
        description="Approximate target length of the final video, in minutes."
    )
    requirement: Optional[str] = Field(
        default=None,
        description="Additional requirements injected into the content/timeline prompts"
    )
    voice: Optional[str] = Field(
        default=None,
        description=(
            "edge-tts voice name override, e.g. 'vi-VN-HoaiMyNeural' or "
            "'en-US-AndrewNeural'. Defaults to config.TTS_VOICE."
        ),
    )


class VideoResponse(BaseModel):
    """Fixed API response model for both success and failure cases."""
    status_code: int
    message: str
    job_id: Optional[str] = Field(default=None, description="Render job identifier (also the Cloudinary public_id)")
    asset: Optional[dict] = Field(
        default=None,
        description=(
            "Cloudinary upload result: {provider, url, public_id, resource_type, "
            "bytes, format, duration_seconds, width, height}"
        ),
    )
    metadata: Optional[dict] = Field(
        default=None,
        description=(
            "Type-specific extras for the backend to store as JSON: "
            "{title, learning_objectives, segments, total_duration_seconds}"
        ),
    )
