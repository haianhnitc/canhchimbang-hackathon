from typing import Literal

from pydantic import BaseModel, Field


RecommendationStatus = Literal[
    "SHOWN",
    "ACCEPTED",
    "DISMISSED",
    "COMPLETED",
    "FAILED",
]


class StatusUpdateRequest(BaseModel):
    status: RecommendationStatus


class LearningEventRequest(BaseModel):
    learner_id: str
    event_type: str
    activity_id: str
    competency_id: str
    is_correct: bool | None = None
    score: float | None = Field(
        default=None,
        ge=0,
        le=1,
    )
    attempt_number: int = Field(
        default=1,
        ge=1,
    )
    hint_used: bool = False
    error_code: str | None = None
    misconception_code: str | None = None