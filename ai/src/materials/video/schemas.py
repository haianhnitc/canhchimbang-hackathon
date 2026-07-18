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
    data: Optional[list] = Field(
        default=None,
        description="List of generated video segment dicts (script, visuals, timings, render info)"
    )
    job_id: Optional[str] = Field(default=None, description="Identifier for this render job's output directory")
    title: Optional[str] = Field(default=None, description="Clarified lecture title")
    output_path: Optional[str] = Field(
        default=None, description="Filesystem path to the final rendered lecture video (mp4)"
    )
    total_duration_seconds: Optional[float] = Field(
        default=None, description="Actual total duration of the final video, in seconds"
    )
