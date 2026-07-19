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

from pydantic import BaseModel, Field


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
    role: Optional[str] = Field(
        default=None,
        description=(
            "'title' marks the slide's single headline shape: the renderer forces "
            "no-wrap + shrink-to-fit so it stays on one line instead of wrapping and "
            "overflowing into whatever sits below it. None/'body' get normal wrap."
        ),
    )
    repeat_slots: Optional[RepeatSlotSpec] = None


class DecorationSpec(BaseModel):
    """
    A purely-ornamental top-level shape on the layout's source slide (mascot,
    background blob, icon cluster) that carries no placeholder text. `removable`
    marks whether the renderer may delete it outright for a 'minimal' DeckStyle
    without leaving a structural gap (background frames/borders should be
    `removable=False`; floating illustrations should be `True`).
    """
    shape_name: str
    removable: bool = True


class LayoutManifest(BaseModel):
    layout_id: str
    description: str
    slide_type: Optional[str] = Field(
        default=None,
        description=(
            "Semantic category of the slide (e.g. 'cover', 'section_header', 'definition', "
            "'comparison', 'process', 'list', 'qa', 'closing'), authored at manifest time so the "
            "planner can match content to layouts on an explicit signal, not just prose."
        ),
    )
    best_for: Optional[str] = Field(
        default=None,
        description="One short phrase on what kind of lesson content this layout suits best.",
    )
    source_slide_index: int
    placeholders: list[PlaceholderSpec]
    decorations: list[DecorationSpec] = Field(default_factory=list)

    def placeholder_keys(self) -> set[str]:
        return {p.key for p in self.placeholders}

    def get_placeholder(self, key: str) -> Optional[PlaceholderSpec]:
        return next((p for p in self.placeholders if p.key == key), None)


class TemplateManifest(BaseModel):
    template_id: str
    pptx_path: Path
    layouts: dict[str, LayoutManifest]
