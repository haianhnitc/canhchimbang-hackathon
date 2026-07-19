"""
pipeline.py (slide)
─────────────────────
Steps 3–4: LLM Planner + Validator (with one self-repair retry).

The planner never touches the .pptx — it only sees the layout/placeholder
catalog derived from the TemplateManifest (the "contract") and returns a
SlidePlan: JSON mapping each slide to a layout_id + placeholder content.
The validator checks that plan against the same manifest before the
Renderer is ever allowed to see it.
"""

from __future__ import annotations

from pathlib import Path

from pydantic import ValidationError

from src.core import LLMClient

from .manifest import TemplateManifest
from .schemas import GenerateSlideRequest, SlidePlan

PROMPTS_DIR = Path(__file__).parent / "prompts"
_PLANNER_PROMPT = PROMPTS_DIR / "planner.md"

MAX_REPAIR_ATTEMPTS = 1

_SYSTEM_PROMPT = (
    "Bạn là một trợ lý chỉ trả lời bằng JSON hợp lệ, không kèm giải thích hay markdown fences."
)


# ── Helpers ───────────────────────────────────────────────────────────────────

def _layout_catalog(manifest: TemplateManifest) -> str:
    lines: list[str] = []
    for layout in manifest.layouts.values():
        type_note = f' [{layout.slide_type}]' if layout.slide_type else ""
        header = f'- layout_id: "{layout.layout_id}"{type_note} — {layout.description}'
        if layout.best_for:
            header += f' (hợp nhất cho: {layout.best_for})'
        lines.append(header)
        for ph in layout.placeholders:
            role_note = ' role="title", MỘT dòng duy nhất' if ph.role == "title" else ""
            lines.append(f'    - key: "{ph.key}" (max_chars={ph.max_chars}{role_note})')
    return "\n".join(lines)


def _build_prompt(request: GenerateSlideRequest, manifest: TemplateManifest) -> str:
    template = _PLANNER_PROMPT.read_text(encoding="utf-8")
    return (
        template
        .replace("{lesson_title}", request.lesson.title)
        .replace("{lesson_summary}", request.lesson.summary)
        .replace("{num_slides}", str(request.num_slides))
        .replace("{num_slide_sections}", str(request.num_slide_sections))
        .replace("{style_prompt}", request.style_prompt or "(không có yêu cầu đặc biệt)")
        .replace("{layout_catalog}", _layout_catalog(manifest))
    )


SECTION_HEADER_LAYOUT_ID = "section_header"
MIN_SLIDES_PER_SECTION = 4

# LLMs count characters imprecisely, so content routinely lands a few chars over
# max_chars (e.g. 46 vs 44) and would otherwise hard-fail the whole plan. The
# manifest's max_chars is already only ~70% of the box's physical capacity
# (manifest_writer._CAPACITY_SAFETY_MARGIN) and the renderer shrinks text to fit,
# so a small overflow still renders cleanly — accept up to this tolerance instead
# of rejecting content that would look fine.
MAX_CHARS_TOLERANCE = 1.15


# ── Step 4: Validator ─────────────────────────────────────────────────────────

def validate_plan(
    plan: SlidePlan,
    manifest: TemplateManifest,
    num_slides: int | None = None,
    num_slide_sections: int | None = None,
) -> list[str]:
    """Returns human-readable error messages; an empty list means the plan is valid."""
    errors: list[str] = []

    if num_slides is not None and len(plan.slides) != num_slides:
        errors.append(f"Expected exactly {num_slides} slide(s), got {len(plan.slides)}")

    if num_slide_sections is not None:
        errors.extend(_validate_sections(plan, manifest, num_slide_sections))

    if plan.style is not None and plan.style.decoration_level not in ("full", "minimal"):
        errors.append(
            f"style.decoration_level '{plan.style.decoration_level}' is invalid, "
            "must be 'full' or 'minimal'"
        )

    for i, slide in enumerate(plan.slides):
        layout = manifest.layouts.get(slide.layout_id)
        if layout is None:
            errors.append(
                f"Slide {i}: unknown layout_id '{slide.layout_id}'. "
                f"Available: {sorted(manifest.layouts.keys())}"
            )
            continue

        required_keys = layout.placeholder_keys()
        provided_keys = {p.key for p in slide.placeholders}

        missing = required_keys - provided_keys
        if missing:
            errors.append(f"Slide {i} ({slide.layout_id}): missing placeholder(s) {sorted(missing)}")

        extra = provided_keys - required_keys
        if extra:
            errors.append(f"Slide {i} ({slide.layout_id}): unknown placeholder(s) {sorted(extra)}")

        for ph in slide.placeholders:
            spec = layout.get_placeholder(ph.key)
            if spec is None:
                continue
            joined_len = sum(len(line) for line in ph.content) + max(0, len(ph.content) - 1)
            allowed = int(spec.max_chars * MAX_CHARS_TOLERANCE)
            if joined_len > allowed:
                errors.append(
                    f"Slide {i} ({slide.layout_id}): placeholder '{ph.key}' is {joined_len} "
                    f"chars, exceeds the {allowed}-char limit (max_chars={spec.max_chars} + tolerance)"
                )

    return errors


def _validate_sections(plan: SlidePlan, manifest: TemplateManifest, num_slide_sections: int) -> list[str]:
    """
    A "chương" (section) is a run of slides starting with a section_header
    slide and continuing up to (but not including) the next section_header
    slide, or the end of the deck. Each section must contain at least
    MIN_SLIDES_PER_SECTION slides (the header itself + content slides).
    """
    if SECTION_HEADER_LAYOUT_ID not in manifest.layouts:
        return [
            f"Template '{manifest.template_id}' has no '{SECTION_HEADER_LAYOUT_ID}' layout, "
            "so num_slide_sections is not supported for it"
        ]

    errors: list[str] = []
    header_indices = [i for i, s in enumerate(plan.slides) if s.layout_id == SECTION_HEADER_LAYOUT_ID]

    if len(header_indices) != num_slide_sections:
        errors.append(
            f"Expected exactly {num_slide_sections} '{SECTION_HEADER_LAYOUT_ID}' slide(s), "
            f"got {len(header_indices)}"
        )

    bounds = header_indices + [len(plan.slides)]
    for section_num, (start, end) in enumerate(zip(header_indices, bounds[1:]), start=1):
        span = end - start
        if span < MIN_SLIDES_PER_SECTION:
            errors.append(
                f"Section {section_num} (starting at slide index {start}) has only {span} "
                f"slide(s), needs at least {MIN_SLIDES_PER_SECTION} "
                f"(1 '{SECTION_HEADER_LAYOUT_ID}' + {MIN_SLIDES_PER_SECTION - 1} content slides)"
            )

    return errors


# ── Step 3: LLM Planner (with self-repair against the Validator) ────────────

def plan_slides(
    request: GenerateSlideRequest,
    manifest: TemplateManifest,
    client: LLMClient | None = None,
) -> SlidePlan:
    if SECTION_HEADER_LAYOUT_ID not in manifest.layouts:
        raise ValueError(
            f"Template '{manifest.template_id}' has no '{SECTION_HEADER_LAYOUT_ID}' layout, "
            "so num_slide_sections is not supported for it"
        )

    client = client or LLMClient()
    base_prompt = _build_prompt(request, manifest)

    last_errors: list[str] = []
    for attempt in range(MAX_REPAIR_ATTEMPTS + 1):
        prompt = base_prompt
        if attempt > 0:
            prompt += (
                "\n\n<self_repair>\n"
                "Kế hoạch JSON trước đó của bạn KHÔNG hợp lệ vì các lỗi sau — hãy sửa lại "
                "TOÀN BỘ JSON cho đúng, không chỉ phần bị lỗi:\n"
                + "\n".join(f"- {e}" for e in last_errors)
                + "\n</self_repair>"
            )

        raw = client.call_json(system_prompt=_SYSTEM_PROMPT, user_prompt=prompt)
        raw["template_id"] = manifest.template_id
        raw["num_slides"] = request.num_slides
        raw["num_slide_sections"] = request.num_slide_sections
        try:
            plan = SlidePlan.model_validate(raw)
        except ValidationError as exc:
            last_errors = [str(exc)]
            continue

        errors = validate_plan(plan, manifest, request.num_slides, request.num_slide_sections)
        if not errors:
            return plan
        last_errors = errors

    raise ValueError(
        f"SlidePlan failed validation after {MAX_REPAIR_ATTEMPTS + 1} attempt(s):\n"
        + "\n".join(last_errors)
    )
