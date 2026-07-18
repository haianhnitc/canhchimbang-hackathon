"""
introspect.py (slide)
───────────────────────
Structure extraction, used by two callers:

- manifest_writer.py: extract_structure() walks a source .pptx and lists
  every text-bearing shape on every slide as a (slide_index, shape_path,
  current_text, box) entry, plus every purely-decorative (text-free)
  top-level shape. Purely mechanical — no judgment about what any shape
  *means*; that's left to the LLM in manifest_writer.py.

  `box` (left/top/width/height in inches) lets the manifest-writer LLM (and
  manifest_writer.validate_manifest's capacity check) reason about whether a
  shape is actually big enough for the content it's being assigned, instead
  of guessing max_chars from sample-text length alone.

- template_customizer.py: extract_color_palette() lists the distinct solid
  colors a template actually uses, so an LLM can be asked to recolor
  specific hex values instead of guessing what a template's palette is.
"""

from __future__ import annotations

import re
from collections import Counter
from pathlib import Path
from typing import Iterable

from pptx import Presentation
from pptx.shapes.base import BaseShape
from pptx.util import Emu

_COLOR_RE = re.compile(r'srgbClr val="([0-9A-Fa-f]{6})"')


def _box(shape: BaseShape) -> dict | None:
    try:
        if shape.left is None or shape.width is None:
            return None
        return {
            "left": round(Emu(shape.left).inches, 3),
            "top": round(Emu(shape.top).inches, 3),
            "width": round(Emu(shape.width).inches, 3),
            "height": round(Emu(shape.height).inches, 3),
        }
    except (TypeError, ValueError):
        return None


def _has_text(shape: BaseShape) -> bool:
    if shape.shape_type == 6:  # GROUP
        return any(_has_text(s) for s in shape.shapes)
    return shape.has_text_frame and bool(shape.text_frame.text.strip())


def _walk(shapes: Iterable[BaseShape], prefix: list[str]) -> list[dict]:
    entries: list[dict] = []
    for shape in shapes:
        path = prefix + [shape.name]
        if shape.shape_type == 6:  # GROUP
            entries.extend(_walk(shape.shapes, path))
        elif shape.has_text_frame and shape.text_frame.text.strip():
            entries.append({"path": path, "text": shape.text_frame.text.strip(), "box": _box(shape)})
    return entries


def _walk_decorations(shapes: Iterable[BaseShape]) -> list[dict]:
    """Top-level shapes with no text anywhere in their subtree — candidates for the
    manifest's per-layout `decorations` list (mascots, background blobs, icons)."""
    return [
        {"name": shape.name, "box": _box(shape)}
        for shape in shapes
        if not _has_text(shape)
    ]


def extract_structure(pptx_path: Path) -> list[dict]:
    """
    Returns one entry per slide:
      {"slide_index": int,
       "shapes": [{"path": [...], "text": "...", "box": {...}}, ...],
       "decorations": [{"name": "...", "box": {...}}, ...]}
    """
    prs = Presentation(str(pptx_path))
    return [
        {
            "slide_index": i,
            "shapes": _walk(slide.shapes, []),
            "decorations": _walk_decorations(slide.shapes),
        }
        for i, slide in enumerate(prs.slides)
    ]


def extract_color_palette(pptx_path: Path) -> list[dict]:
    """
    Distinct solid RGB colors (`<a:srgbClr val="RRGGBB"/>`) used across every
    slide, master, and layout, most-used first — the set of colors an LLM can
    be asked to remap when customizing a template's palette.
    """
    prs = Presentation(str(pptx_path))
    counts: Counter[str] = Counter()
    for slide in prs.slides:
        counts.update(m.upper() for m in _COLOR_RE.findall(slide._element.xml))
    for master in prs.slide_masters:
        counts.update(m.upper() for m in _COLOR_RE.findall(master._element.xml))
        for layout in master.slide_layouts:
            counts.update(m.upper() for m in _COLOR_RE.findall(layout._element.xml))
    return [{"hex": f"#{hex_}", "count": n} for hex_, n in counts.most_common()]
