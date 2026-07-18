from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field


# ── Request ───────────────────────────────────────────────────────────────────

class GenerateRecommendationRequest(BaseModel):
    """API request body."""
    survey_text: str = Field(
        ..., min_length=1,
        description=(
            "Raw pre-course onboarding survey, one answered question per line: "
            "'Q<id>|<question>|<code snippet or empty>|<answer>'. Multiple-choice "
            "answers are ';'-separated."
        ),
    )
    course_name: Optional[str] = Field(
        default=None,
        description="Name of the course the student is onboarding into.",
    )


# ── Structured recommendation data ───────────────────────────────────────────

class StudyPlanStage(BaseModel):
    stage: str = Field(..., description="Short name for this stage, e.g. 'Tuần 1-2: Làm quen cú pháp'")
    duration_weeks: int = Field(..., ge=1)
    topics: list[str] = Field(..., min_length=1)
    goal: str = Field(..., description="What the student should be able to do by the end of this stage")


class RecommendationData(BaseModel):
    learner_profile: str = Field(
        ..., min_length=1,
        description="Short paragraph characterizing the student based on their survey answers.",
    )
    weekly_study_hours: float = Field(
        ..., ge=0,
        description="Recommended weekly study time outside class, derived from the student's stated availability.",
    )
    estimated_completion_weeks: int = Field(
        ..., ge=1,
        description="Estimated number of weeks to complete the course at the recommended pace.",
    )
    study_plan: list[StudyPlanStage] = Field(..., min_length=1)
    recommended_projects: list[str] = Field(
        ..., min_length=1,
        description="End-of-course project ideas tailored to the student's stated goals/interests.",
    )
    focus_topics: list[str] = Field(
        ..., min_length=1,
        description="Topics to lean into during the course based on the student's interests.",
    )


class RecommendationResponse(BaseModel):
    """Fixed API response model for both success and failure cases."""
    status_code: int
    message: str
    data: Optional[RecommendationData] = Field(default=None)
