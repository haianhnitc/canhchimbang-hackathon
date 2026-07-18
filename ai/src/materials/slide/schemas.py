from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field, model_validator


# ── Request ────────────────────────────────────────────────────────────────────

class LessonInput(BaseModel):
    """Lesson content the slide deck is generated from. `title` doubles as the topic."""
    title: str
    summary: str


class GenerateSlideRequest(BaseModel):
    """API request body for the LLM Planner step (POST /slides/plan)."""
    lesson: LessonInput
    num_slides: int = Field(default=6, ge=1, description="Exact number of slides the planner must produce")
    style_prompt: Optional[str] = Field(
        default=None,
        description="Free-text presentation-style guidance injected into the planner prompt",
    )
    template_id: str = Field(
        default="lesson_default",
        description="Registry key selecting which .pptx template/manifest to plan/render against",
    )


# ── SlidePlan (LLM Planner output) ────────────────────────────────────────────

class PlaceholderValue(BaseModel):
    """
    One placeholder's content for a single slide.

    `content` is always a list of strings, one per paragraph/line — a
    single-line placeholder is just a 1-item list. This keeps the renderer's
    paragraph-sync logic (and the repeat-group handling for bullets/quiz
    choices) uniform across every placeholder kind.
    """
    key: str
    content: list[str] = Field(default_factory=list)


class SlideItem(BaseModel):
    """One slide: which layout to use + the content for each of its placeholders."""
    layout_id: str
    placeholders: list[PlaceholderValue] = Field(default_factory=list)

    def get(self, key: str) -> Optional[PlaceholderValue]:
        return next((p for p in self.placeholders if p.key == key), None)


class SlidePlan(BaseModel):
    """
    Output of POST /slides/plan and input of POST /slides/generate.

    Self-describing: carries the `template_id` it was planned against, so
    /slides/generate needs nothing but this JSON body to resolve the same
    TemplateManifest and render. The LLM itself never sees/sets template_id —
    pipeline.plan_slides() stamps it on after planning.
    """
    template_id: str
    slides: list[SlideItem] = Field(default_factory=list)

    @model_validator(mode="after")
    def _require_slides(self) -> "SlidePlan":
        if not self.slides:
            raise ValueError("SlidePlan must contain at least one slide")
        return self


# ── Response ───────────────────────────────────────────────────────────────────

class SlideResponse(BaseModel):
    """Fixed API response model for error cases (success streams pptx bytes instead)."""
    status_code: int
    message: str
    data: Optional[list] = Field(default=None)
