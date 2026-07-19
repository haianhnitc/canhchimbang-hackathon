from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field, model_validator


# ── Request ────────────────────────────────────────────────────────────────────

class LessonInput(BaseModel):
    """Lesson content the slide deck is generated from. `title` doubles as the topic."""
    title: str
    summary: str


MIN_SLIDES_PER_SECTION = 4
MIN_TOTAL_SLIDES = 6
# Deck-level framing slides (1 cover + 1 closing) that sit outside the
# num_slide_sections chapters — see planner.md's flow rule.
FRAMING_SLIDES = 2


class GenerateSlideRequest(BaseModel):
    """API request body for the LLM Planner step (POST /slides/plan)."""
    lesson: LessonInput
    num_slide_sections: int = Field(
        default=1, ge=1, description="Number of chapters/sections the lesson must be split into"
    )
    num_slides: Optional[int] = Field(
        default=None,
        ge=1,
        description=(
            "Exact number of slides the planner must produce. If omitted, it is derived from "
            "num_slide_sections as max(6, num_slide_sections * 4 + 2) — the +2 reserves room "
            "for a standalone cover and closing slide outside the chapters. If provided, it "
            "must be at least that floor."
        ),
    )
    style_prompt: Optional[str] = Field(
        default=None,
        description="Free-text presentation-style guidance injected into the planner prompt",
    )
    template_id: str = Field(
        default="lesson_default",
        description="Registry key selecting which .pptx template/manifest to plan/render against",
    )

    @model_validator(mode="after")
    def _resolve_num_slides(self) -> "GenerateSlideRequest":
        min_required = max(
            MIN_TOTAL_SLIDES,
            self.num_slide_sections * MIN_SLIDES_PER_SECTION + FRAMING_SLIDES,
        )
        if self.num_slides is None:
            self.num_slides = min_required
        elif self.num_slides < min_required:
            raise ValueError(
                f"num_slides={self.num_slides} is too low for num_slide_sections="
                f"{self.num_slide_sections}: each section needs at least "
                f"{MIN_SLIDES_PER_SECTION} slides, plus {FRAMING_SLIDES} for a standalone "
                f"cover/closing, and the deck needs at least {MIN_TOTAL_SLIDES} slides total, "
                f"so num_slides must be >= {min_required}"
            )
        return self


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


class DeckStyle(BaseModel):
    """
    The planner LLM's interpretation of `style_prompt` into concrete, renderable
    knobs.
    """
    decoration_level: str = Field(
        default="full",
        description="'full' keeps every decorative shape; 'minimal' strips shapes the manifest marks removable",
    )


class SlidePlan(BaseModel):
    """
    Output of POST /slides/plan and input of POST /slides/generate.

    Self-describing: carries the `template_id` it was planned against, so
    /slides/generate needs nothing but this JSON body to resolve the same
    TemplateManifest and render. The LLM itself never sees/sets template_id —
    pipeline.plan_slides() stamps it on after planning.
    """
    template_id: str
    num_slides: int
    num_slide_sections: int
    slides: list[SlideItem] = Field(default_factory=list)
    style: Optional[DeckStyle] = None

    @model_validator(mode="after")
    def _require_slides(self) -> "SlidePlan":
        if not self.slides:
            raise ValueError("SlidePlan must contain at least one slide")
        return self


# ── Response ───────────────────────────────────────────────────────────────────

class SlideResponse(BaseModel):
    """
    Fixed API response model for POST /slides/generate (success and failure).

    Mirrors the video service's VideoResponse: the AI renders the deck, uploads
    the .pptx to Cloudinary itself, and hands the backend only the URL +
    metadata — the backend persists this and never touches the file bytes.
    """
    status_code: int
    message: str
    job_id: Optional[str] = Field(default=None, description="Render job id (also the Cloudinary public_id)")
    asset: Optional[dict] = Field(
        default=None,
        description=(
            "Cloudinary upload result: {provider, url, public_id, resource_type, "
            "bytes, format, duration_seconds, width, height}"
        ),
    )
    metadata: Optional[dict] = Field(
        default=None,
        description="Type-specific extras for the backend to store as JSON: {template_id, slide_count}",
    )
