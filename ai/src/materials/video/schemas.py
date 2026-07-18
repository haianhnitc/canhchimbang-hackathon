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


class TimelineSegment(BaseModel):
    """One editable timeline segment — the unit a human reviews/edits between
    the content step and the render step."""
    index: int
    title: str = Field(..., min_length=1)
    narration_script: str = Field(
        ..., min_length=1,
        description="Text to be spoken by TTS for this segment."
    )
    visual_notes: str = Field(
        default="",
        description="Description of what should appear on screen for this segment."
    )
    planned_duration_seconds: Optional[float] = Field(
        default=None,
        description="Rough planning estimate only — actual video timing is derived from real TTS audio."
    )


class GenerateVideoContentRequest(BaseModel):
    """API request body for content+timeline generation (pipeline steps 1-2)."""
    topic: str = Field(default="High School Mathematics")
    lecture_content: str = Field(
        ...,
        min_length=1,
        description="Raw lecture content/outline to clarify, expand, and split into a timeline.",
    )
    duration_minutes: int = Field(
        default=5, ge=1, le=30,
        description="Approximate target length of the eventual video, in minutes."
    )
    requirement: Optional[str] = Field(
        default=None,
        description="Additional requirements injected into the content/timeline prompts"
    )


class VideoContentResponse(BaseModel):
    """Fixed API response model for both success and failure cases."""
    status_code: int
    message: str
    title: Optional[str] = Field(default=None, description="Clarified lecture title")
    learning_objectives: Optional[list] = Field(default=None)
    key_concepts: Optional[list] = Field(default=None)
    clarified_content: Optional[str] = Field(default=None, description="Full expanded lecture body text")
    segments: Optional[list[TimelineSegment]] = Field(
        default=None,
        description=(
            "Editable timeline. Review/edit narration_script/visual_notes/title as needed, "
            "then POST this same list (plus title) to /videos/render to produce the video."
        ),
    )


class GenerateVideoFromSegmentsRequest(BaseModel):
    """API request body for the render step (pipeline steps 3-5): takes the
    (possibly human-edited) segments from /videos/content and produces a video."""
    title: Optional[str] = Field(default=None, description="Carried through to the response, not used for rendering")
    segments: list[TimelineSegment] = Field(..., min_length=1)
    voice: Optional[str] = Field(
        default=None,
        description=(
            "edge-tts voice name override, e.g. 'vi-VN-HoaiMyNeural' or "
            "'en-US-AndrewNeural'. Defaults to config.TTS_VOICE."
        ),
    )
