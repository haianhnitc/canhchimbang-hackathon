"""
template_customizer.py (slide)
─────────────────────────────────
Eases the "design a template for the whole course" step: instead of a
teacher hand-editing a base template's colors/decorations in PowerPoint,
customize_template() takes an existing registered template (structure,
placeholders, decorations all already proven-good) plus a short free-text
brief and produces a NEW registered template — same shapes/layouts, but
recolored to match the brief and (optionally) stripped of decorative shapes
for a lighter look — persisted to TEMPLATES_DIR exactly like manifest_writer
persists a freshly-authored template, so every subsequent lecture for that
course just passes the new template_id and renders fully on-brand.

This is a one-time, per-course authoring step — deliberately separate from
renderer.py, which never varies a deck's colors per individual generation
(a course's visual identity should be fixed once, not drift lecture to
lecture).
"""

from __future__ import annotations

import copy
import json
from pathlib import Path

from pptx import Presentation
from pptx.oxml.ns import qn

from src.core import LLMClient

from .introspect import extract_color_palette
from .manifest import DecorationSpec, LayoutManifest, TemplateManifest
from .manifest_writer import save_manifest, validate_manifest
from .registry import TEMPLATES_DIR
from .renderer import find_shape

PROMPTS_DIR = Path(__file__).parent / "prompts"
_CUSTOMIZER_PROMPT = PROMPTS_DIR / "template_customizer.md"

_SYSTEM_PROMPT = (
    "Bạn là một trợ lý chỉ trả lời bằng JSON hợp lệ, không kèm giải thích hay markdown fences."
)


def _build_prompt(brief: str, palette: list[dict]) -> str:
    template = _CUSTOMIZER_PROMPT.read_text(encoding="utf-8")
    return (
        template
        .replace("{brief}", brief or "(không có yêu cầu đặc biệt)")
        .replace("{color_palette}", json.dumps(palette, ensure_ascii=False, indent=2))
    )


def _swap_colors_in_tree(element, color_map: dict[str, str]) -> None:
    for el in element.iter(qn("a:srgbClr")):
        val = el.get("val")
        if val is None:
            continue
        new_hex = color_map.get(val.upper())
        if new_hex is not None:
            el.set("val", new_hex)


def _apply_recolor(prs: Presentation, color_map: dict[str, str]) -> None:
    if not color_map:
        return
    for slide in prs.slides:
        _swap_colors_in_tree(slide._element, color_map)
    for master in prs.slide_masters:
        _swap_colors_in_tree(master._element, color_map)
        for layout in master.slide_layouts:
            _swap_colors_in_tree(layout._element, color_map)


def _strip_removable_decorations(prs: Presentation, manifest: TemplateManifest) -> TemplateManifest:
    """
    Deletes every `removable` decoration from its source slide (baking a
    lighter course-wide look into the file itself, once, rather than
    per-render) and returns an updated manifest whose `decorations` lists
    only the shapes that are still actually present.
    """
    new_layouts: dict[str, LayoutManifest] = {}
    for layout_id, layout in manifest.layouts.items():
        slide = prs.slides[layout.source_slide_index]
        kept_decorations: list[DecorationSpec] = []
        for deco in layout.decorations:
            if not deco.removable:
                kept_decorations.append(deco)
                continue
            try:
                shape = find_shape(slide.shapes, [deco.shape_name])
            except ValueError:
                continue  # already gone
            shape._element.getparent().remove(shape._element)
        new_layouts[layout_id] = layout.model_copy(update={"decorations": kept_decorations})
    return manifest.model_copy(update={"layouts": new_layouts})


def customize_template(
    base_manifest: TemplateManifest,
    new_template_id: str,
    brief: str,
    decoration_level: str = "full",
    templates_dir: Path | None = None,
    client: LLMClient | None = None,
) -> TemplateManifest:
    """
    Produce and register a new template: `base_manifest`'s structure
    (layouts, placeholders, roles, decorations) unchanged, but recolored to
    match `brief` and — if decoration_level == "minimal" — with every
    removable decoration stripped for a lighter course-wide look.
    """
    if templates_dir is None:
        templates_dir = TEMPLATES_DIR

    client = client or LLMClient()
    palette = extract_color_palette(base_manifest.pptx_path)
    prompt = _build_prompt(brief, palette)
    raw = client.call_json(system_prompt=_SYSTEM_PROMPT, user_prompt=prompt)
    color_map = {
        hex_.lstrip("#").upper(): new_hex.lstrip("#").upper()
        for hex_, new_hex in (raw.get("colors") or {}).items()
    }

    prs = Presentation(str(base_manifest.pptx_path))
    _apply_recolor(prs, color_map)

    new_pptx_path = templates_dir / f"{new_template_id}.pptx"
    manifest = base_manifest.model_copy(deep=True, update={
        "template_id": new_template_id,
        "pptx_path": new_pptx_path,
    })

    if decoration_level == "minimal":
        manifest = _strip_removable_decorations(prs, manifest)

    prs.save(new_pptx_path)

    errors = validate_manifest(manifest, new_pptx_path)
    if errors:
        raise ValueError(
            f"Customized template '{new_template_id}' failed validation:\n" + "\n".join(errors)
        )

    save_manifest(manifest, templates_dir / f"{new_template_id}.manifest.json")
    return manifest
