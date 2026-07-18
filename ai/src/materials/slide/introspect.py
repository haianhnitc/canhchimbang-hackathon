"""
introspect.py (slide)
───────────────────────
Structure extraction for manifest_writer.py: walks a source .pptx and lists
every text-bearing shape on every slide as a (slide_index, shape_path,
current_text) triple. Purely mechanical — no judgment about what any shape
*means*; that's left to the LLM in manifest_writer.py.

Empty-text shapes (decorative freeforms, icons) are skipped: they're never
useful placeholder targets and only add noise to the LLM's input.
"""

from __future__ import annotations

from pathlib import Path
from typing import Iterable

from pptx import Presentation
from pptx.shapes.base import BaseShape


def _walk(shapes: Iterable[BaseShape], prefix: list[str]) -> list[dict]:
    entries: list[dict] = []
    for shape in shapes:
        path = prefix + [shape.name]
        if shape.shape_type == 6:  # GROUP
            entries.extend(_walk(shape.shapes, path))
        elif shape.has_text_frame and shape.text_frame.text.strip():
            entries.append({"path": path, "text": shape.text_frame.text.strip()})
    return entries


def extract_structure(pptx_path: Path) -> list[dict]:
    """
    Returns one entry per slide:
      {"slide_index": int, "shapes": [{"path": [...], "text": "..."}, ...]}
    """
    prs = Presentation(str(pptx_path))
    return [
        {"slide_index": i, "shapes": _walk(slide.shapes, [])}
        for i, slide in enumerate(prs.slides)
    ]
