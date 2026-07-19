"""
manifest_writer.py (slide)
─────────────────────────────
Auto-authors a TemplateManifest for a new .pptx: introspect.extract_structure()
gets the raw shape/text inventory, then the LLM is asked to turn that into
layouts + placeholders (which shapes matter, what to call them, what
max_chars is sane, which shapes form a repeat-slot group) — the same job
that used to be done by hand for every new template. The result is
validated against the real file (every shape_path must actually resolve)
before being trusted, with one self-repair retry against the LLM.
"""

from __future__ import annotations

import json
from pathlib import Path

from pydantic import ValidationError
from pptx import Presentation
from pptx.util import Emu

from src.core import LLMClient

from .introspect import extract_structure
from .manifest import TemplateManifest
from .pipeline import SECTION_HEADER_LAYOUT_ID
from .renderer import _CHAR_WIDTH_FACTOR, _LINE_HEIGHT_FACTOR, _MIN_FONT_SCALE, find_shape

# Placeholder keys the planner/pipeline require on the section_header layout.
_SECTION_HEADER_KEYS = {"section_title", "section_number"}

PROMPTS_DIR = Path(__file__).parent / "prompts"
_MANIFEST_PROMPT = PROMPTS_DIR / "manifest_writer.md"

MAX_REPAIR_ATTEMPTS = 1

_SYSTEM_PROMPT = (
    "Bạn là một trợ lý chỉ trả lời bằng JSON hợp lệ, không kèm giải thích hay markdown fences."
)

# Baseline font size (pt) assumed for a placeholder box when the source shape's
# own run doesn't carry an explicit size (falls back to a theme/master default
# we can't easily resolve here) — used only for the capacity sanity-check
# below, not for rendering.
_DEFAULT_BASELINE_PT = 18.0

# _box_capacity_chars is a coarse per-character estimate that doesn't account
# for forced paragraph line breaks (multiple short lines can need more
# vertical space than the same character count reflowed as one block would).
# Requiring max_chars to sit under this margin — not right at the
# mathematical ceiling — leaves headroom for that imprecision and keeps
# generated content comfortably short rather than always shrunk to the floor.
_CAPACITY_SAFETY_MARGIN = 0.7


def _build_prompt(template_id: str, structure: list[dict]) -> str:
    template = _MANIFEST_PROMPT.read_text(encoding="utf-8")
    return (
        template
        .replace("{template_id}", template_id)
        .replace("{slide_structure}", json.dumps(structure, ensure_ascii=False, indent=2))
    )


def _box_capacity_chars(width_in: float, height_in: float, base_pt: float, single_line: bool) -> float:
    """
    Max characters a box can plausibly hold if shrunk all the way to
    _MIN_FONT_SCALE (renderer.py's floor) — the same sizing model
    renderer._bake_autofit_scale uses. A max_chars above this is a promise the
    renderer cannot keep no matter how much it shrinks the font, so it must be
    caught here, before an LLM ever generates content for it.
    """
    min_pt = base_pt * _MIN_FONT_SCALE
    lines = 1.0 if single_line else max(1.0, height_in * 72 / (_LINE_HEIGHT_FACTOR * min_pt))
    chars_per_line = width_in * 72 / (_CHAR_WIDTH_FACTOR * min_pt)
    return chars_per_line * lines


def validate_manifest(manifest: TemplateManifest, pptx_path: Path) -> list[str]:
    """Checks every layout's source_slide_index/shape_path/repeat_slots actually resolve,
    and that each placeholder's max_chars is physically achievable in its box even at
    the renderer's minimum shrink — an undersized box (e.g. a one-line question header
    declared to hold a multi-line quiz block) fails here instead of silently overflowing
    into whatever decoration sits below it at render time."""
    errors: list[str] = []
    prs = Presentation(str(pptx_path))
    num_slides = len(prs.slides)

    for layout_id, layout in manifest.layouts.items():
        if not (0 <= layout.source_slide_index < num_slides):
            errors.append(
                f"Layout '{layout_id}': source_slide_index {layout.source_slide_index} "
                f"out of range (deck has {num_slides} slides)"
            )
            continue

        shapes = prs.slides[layout.source_slide_index].shapes
        for ph in layout.placeholders:
            try:
                shape = find_shape(shapes, ph.shape_path)
            except ValueError as exc:
                errors.append(f"Layout '{layout_id}', placeholder '{ph.key}': {exc}")
                shape = None

            if ph.repeat_slots:
                for slot_name in ph.repeat_slots.slot_shape_names:
                    try:
                        find_shape(shapes, [slot_name])
                    except ValueError as exc:
                        errors.append(
                            f"Layout '{layout_id}', placeholder '{ph.key}' repeat_slots: {exc}"
                        )

            # A shape nested inside a group reports its box (and font) in the
            # group's inflated child-coordinate space, not absolute slide inches,
            # so the capacity estimate is unreliable and throws false positives.
            # Skip the check for grouped shapes; top-level boxes are still checked.
            grouped = len(ph.shape_path) > 1
            if not grouped and shape is not None and shape.width is not None and shape.height is not None:
                base_pt = None
                for paragraph in shape.text_frame.paragraphs:
                    for run in paragraph.runs:
                        if run.font.size is not None:
                            base_pt = run.font.size.pt
                            break
                    if base_pt is not None:
                        break
                base_pt = base_pt or _DEFAULT_BASELINE_PT
                capacity = _box_capacity_chars(
                    Emu(shape.width).inches, Emu(shape.height).inches, base_pt,
                    single_line=(ph.role == "title"),
                ) * _CAPACITY_SAFETY_MARGIN
                if ph.max_chars > capacity:
                    errors.append(
                        f"Layout '{layout_id}', placeholder '{ph.key}': max_chars={ph.max_chars} "
                        f"cannot comfortably fit in its box ({Emu(shape.width).inches:.2f}x"
                        f"{Emu(shape.height).inches:.2f}in) even shrunk to the minimum "
                        f"readable size — safe capacity is ~{int(capacity)} chars. Lower max_chars "
                        f"or point shape_path at a bigger shape. Prefer shorter max_chars over the "
                        f"ceiling anyway — less text, more room for the layout's own illustration."
                    )

        for deco in layout.decorations:
            try:
                find_shape(shapes, [deco.shape_name])
            except ValueError as exc:
                errors.append(f"Layout '{layout_id}', decoration '{deco.shape_name}': {exc}")

    # The pipeline splits a deck into chapters by a layout with this exact name
    # and keys — enforce it here so a non-compliant generation is caught (and
    # self-repaired) at authoring time instead of failing at the first plan.
    section_header = manifest.layouts.get(SECTION_HEADER_LAYOUT_ID)
    if section_header is None:
        errors.append(
            f"No layout named '{SECTION_HEADER_LAYOUT_ID}'. The chapter-divider slide "
            f"(a big title + a short chapter-number badge) MUST be layout_id "
            f"'{SECTION_HEADER_LAYOUT_ID}' with placeholders {sorted(_SECTION_HEADER_KEYS)}."
        )
    else:
        missing = _SECTION_HEADER_KEYS - section_header.placeholder_keys()
        if missing:
            errors.append(
                f"Layout '{SECTION_HEADER_LAYOUT_ID}' is missing required placeholder(s) {sorted(missing)}"
            )

    return errors


def generate_manifest(
    template_id: str,
    pptx_path: Path,
    client: LLMClient | None = None,
) -> TemplateManifest:
    client = client or LLMClient()
    structure = extract_structure(pptx_path)
    base_prompt = _build_prompt(template_id, structure)

    last_errors: list[str] = []
    for attempt in range(MAX_REPAIR_ATTEMPTS + 1):
        prompt = base_prompt
        if attempt > 0:
            prompt += (
                "\n\n<self_repair>\n"
                "Bản JSON trước đó của bạn KHÔNG hợp lệ vì các lỗi sau — hãy sửa lại "
                "TOÀN BỘ JSON cho đúng, chỉ dùng shape_path/slot_shape_names có thật "
                "trong <slide_structure>:\n"
                + "\n".join(f"- {e}" for e in last_errors)
                + "\n</self_repair>"
            )

        raw = client.call_json(system_prompt=_SYSTEM_PROMPT, user_prompt=prompt)
        layouts = raw.get("layouts", raw) if isinstance(raw, dict) else raw
        try:
            manifest = TemplateManifest.model_validate({
                "template_id": template_id,
                "pptx_path": str(pptx_path),
                "layouts": {layout["layout_id"]: layout for layout in layouts},
            })
        except (ValidationError, KeyError, TypeError) as exc:
            last_errors = [str(exc)]
            continue

        errors = validate_manifest(manifest, pptx_path)
        if not errors:
            return manifest
        last_errors = errors

    raise ValueError(
        f"TemplateManifest for '{template_id}' failed validation after "
        f"{MAX_REPAIR_ATTEMPTS + 1} attempt(s):\n" + "\n".join(last_errors)
    )


def save_manifest(manifest: TemplateManifest, path: Path) -> None:
    path.write_text(manifest.model_dump_json(indent=2), encoding="utf-8")


def load_manifest(path: Path) -> TemplateManifest:
    manifest = TemplateManifest.model_validate_json(path.read_text(encoding="utf-8"))
    # The stored pptx_path may be a non-portable string (e.g. a Windows-style,
    # relative path written when the manifest was authored). The .pptx always
    # sits next to its .manifest.json, so resolve it from the manifest's own
    # location — works on any OS and regardless of the current working directory.
    manifest.pptx_path = path.with_name(path.name.replace(".manifest.json", ".pptx"))
    return manifest
