from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field, model_validator, AliasChoices


# ── Request / Response ────────────────────────────────────────────────────────

class GenerateExamRequest(BaseModel):
    """API request body."""
    topic: str = Field(default="High School Mathematics")
    num_questions: int = Field(
        default=4, ge=1,
        validation_alias=AliasChoices("num_questions", "n", "numQuestions")
    )
    easy: Optional[int] = Field(default=None, ge=0)
    medium: Optional[int] = Field(default=None, ge=0)
    hard: Optional[int] = Field(default=None, ge=0)
    figure: Optional[int] = Field(
        default=None, ge=0,
        validation_alias=AliasChoices("figure", "figureCount", "figure_count"),
        description="Number of questions that should include a figure_content image description"
    )
    table: Optional[int] = Field(
        default=None, ge=0,
        validation_alias=AliasChoices("table", "tableCount", "table_count"),
        description="Number of questions that should include a table_content markdown table"
    )
    requirement: Optional[str] = Field(
        default=None,
        description="Additional requirements injected into Step 2 and Step 3 prompts"
    )

    @model_validator(mode="after")
    def _validate_figure_table(self) -> "GenerateExamRequest":
        fig = self.figure or 0
        tbl = self.table or 0
        if fig + tbl > self.num_questions:
            raise ValueError(
                f"figure ({fig}) + table ({tbl}) must not exceed "
                f"num_questions ({self.num_questions})"
            )
        return self


class ExamResponse(BaseModel):
    """Fixed API response model for both success and failure cases."""
    status_code: int
    message: str
    data: Optional[str] = Field(default=None, description="Formatted exam text (#Question/#Option/#Answer per question)")
