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
        lines.append(f'- layout_id: "{layout.layout_id}" — {layout.description}')
        for ph in layout.placeholders:
            lines.append(f'    - key: "{ph.key}" (max_chars={ph.max_chars})')
    return "\n".join(lines)


def _build_prompt(request: GenerateSlideRequest, manifest: TemplateManifest) -> str:
    template = _PLANNER_PROMPT.read_text(encoding="utf-8")
    return (
        template
        .replace("{lesson_title}", request.lesson.title)
        .replace("{lesson_summary}", request.lesson.summary)
        .replace("{num_slides}", str(request.num_slides))
        .replace("{style_prompt}", request.style_prompt or "(không có yêu cầu đặc biệt)")
        .replace("{layout_catalog}", _layout_catalog(manifest))
    )


# ── Step 4: Validator ─────────────────────────────────────────────────────────

def validate_plan(plan: SlidePlan, manifest: TemplateManifest, num_slides: int | None = None) -> list[str]:
    """Returns human-readable error messages; an empty list means the plan is valid."""
    errors: list[str] = []

    if num_slides is not None and len(plan.slides) != num_slides:
        errors.append(f"Expected exactly {num_slides} slide(s), got {len(plan.slides)}")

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
            if joined_len > spec.max_chars:
                errors.append(
                    f"Slide {i} ({slide.layout_id}): placeholder '{ph.key}' is {joined_len} "
                    f"chars, exceeds max_chars={spec.max_chars}"
                )

    return errors


# ── Step 3: LLM Planner (with self-repair against the Validator) ────────────

def plan_slides(
    request: GenerateSlideRequest,
    manifest: TemplateManifest,
    client: LLMClient | None = None,
) -> SlidePlan:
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
        try:
            plan = SlidePlan.model_validate(raw)
        except ValidationError as exc:
            last_errors = [str(exc)]
            continue

        errors = validate_plan(plan, manifest, request.num_slides)
        if not errors:
            return plan
        last_errors = errors

    raise ValueError(
        f"SlidePlan failed validation after {MAX_REPAIR_ATTEMPTS + 1} attempt(s):\n"
        + "\n".join(last_errors)
    )
