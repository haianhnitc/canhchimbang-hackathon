"""
manifest.py (slide)
─────────────────────
Schema for the "contract" between the LLM Planner and the Renderer: what a
template looks like once it's been broken down into layouts and
placeholders. Holds no actual registered templates — see registry.py for
the registry of `template_id -> TemplateManifest`.

Layouts are cloned from real slides inside a source .pptx —
`source_slide_index` is that slide's 0-based position in the template deck.
`shape_path` is the chain of shape `.name`s from the slide root down through
any groups to the target text shape (see renderer.find_shape).
"""

from __future__ import annotations

from pathlib import Path
from typing import Optional

from pydantic import BaseModel


class RepeatSlotSpec(BaseModel):
    """
    Describes a set of pre-existing "slot" shapes on the source slide that
    must be duplicated/deleted to match the number of items in the sibling
    list placeholder (e.g. the numbered step badges next to a bullet list).

    `slot_shape_names` are top-level shape names on the slide, in visual
    order. Each slot's own child shape names differ (they're unique shape
    IDs, not roles), so the renderer auto-detects the first text-bearing
    descendant inside each slot and overwrites it with the slot's 1-based
    index when `renumber` is True.
    """
    slot_shape_names: list[str]
    renumber: bool = True


class PlaceholderSpec(BaseModel):
    key: str
    shape_path: list[str]
    max_chars: int
    repeat_slots: Optional[RepeatSlotSpec] = None


class LayoutManifest(BaseModel):
    layout_id: str
    description: str
    source_slide_index: int
    placeholders: list[PlaceholderSpec]

    def placeholder_keys(self) -> set[str]:
        return {p.key for p in self.placeholders}

    def get_placeholder(self, key: str) -> Optional[PlaceholderSpec]:
        return next((p for p in self.placeholders if p.key == key), None)


class TemplateManifest(BaseModel):
    template_id: str
    pptx_path: Path
    layouts: dict[str, LayoutManifest]
