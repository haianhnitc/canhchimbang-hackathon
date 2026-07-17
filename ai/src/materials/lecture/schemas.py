from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field


class GenerateLectureRequest(BaseModel):
    """API request body for lecture generation (not yet implemented)."""
    topic: str = Field(default="High School Mathematics")
    num_sections: int = Field(default=3, ge=1)
    requirement: Optional[str] = Field(
        default=None,
        description="Additional requirements for the lecture generation pipeline"
    )


class LectureResponse(BaseModel):
    """Fixed API response model for both success and failure cases."""
    status_code: int
    message: str
    data: Optional[list] = Field(default=None, description="List of generated lecture section dicts")
