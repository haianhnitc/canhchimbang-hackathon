"""
renderer.py (slide)
─────────────────────
Step 5 — Renderer. Turns a validated SlidePlan into raw .pptx bytes.

Pure python-pptx/XML manipulation — no LLM calls, no knowledge of how the
plan was produced. For each planned slide it clones the matching template
slide (by `source_slide_index`), locates each placeholder's target shape by
name (recursing into groups), and overwrites its text while preserving the
original run formatting. Placeholder content that needs more/fewer lines
than the template shape currently has (bullets, quiz choices) is handled by
cloning/deleting `<a:p>` paragraph elements; placeholders with a
`repeat_slots` spec (numbered step badges) additionally clone/delete whole
sibling shapes to match.
"""

from __future__ import annotations

import copy
import logging
import math
from io import BytesIO
from typing import Iterable, Optional

_log = logging.getLogger(__name__)

from pptx import Presentation
from pptx.oxml.ns import qn
from pptx.shapes.base import BaseShape
from pptx.slide import Slide
from pptx.text.text import _Paragraph
from pptx.util import Emu

from .manifest import LayoutManifest, RepeatSlotSpec, TemplateManifest
from .schemas import SlideItem, SlidePlan

_R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

# ── Autofit sizing model ────────────────────────────────────────────────────
# Used to pre-compute an explicit normAutofit fontScale instead of leaving the
# shrink-to-fit calculation for whatever app opens the file — see
# _bake_autofit_scale for why that matters.
_MIN_FONT_SCALE = 0.4
_CHAR_WIDTH_FACTOR = 0.5
_LINE_HEIGHT_FACTOR = 1.2


# ── Shape lookup ───────────────────────────────────────────────────────────────

def find_shape(shapes: Iterable[BaseShape], path: list[str]) -> BaseShape:
    """Resolve a shape by its name path, recursing into GROUP shapes."""
    if not path:
        raise ValueError("Empty shape_path")
    head, rest = path[0], path[1:]
    for shape in shapes:
        if shape.name == head:
            if not rest:
                return shape
            if not shape.shape_type == 6:  # MSO_SHAPE_TYPE.GROUP
                raise ValueError(f"Shape '{head}' is not a group; cannot descend into {rest}")
            return find_shape(shape.shapes, rest)
    raise ValueError(f"Shape '{head}' not found among: {[s.name for s in shapes]}")


# ── Paragraph sync (text + repeatable list placeholders) ─────────────────────

def _clone_paragraph(paragraph: _Paragraph) -> _Paragraph:
    new_p = copy.deepcopy(paragraph._p)
    paragraph._p.addnext(new_p)
    return _Paragraph(new_p, paragraph._parent)


def _new_formatted_run(paragraph: _Paragraph):
    """
    Add a run to a paragraph that currently has none. A run-less template
    paragraph (used purely as a visual spacer) only carries an
    <a:endParaRPr> describing the font/size/color that typed text should
    use — python-pptx's add_run() does not consult it, so without this the
    new run falls back to the theme's default font, causing a visible font
    mismatch against the rest of the text block.
    """
    run = paragraph.add_run()
    end_para_rpr = paragraph._p.find(qn("a:endParaRPr"))
    if end_para_rpr is not None:
        rPr = copy.deepcopy(end_para_rpr)
        rPr.tag = qn("a:rPr")
        run._r.insert(0, rPr)
    return run


def _ensure_norm_autofit(shape: BaseShape, role: Optional[str] = None) -> None:
    """
    Template placeholders ship with <a:spAutoFit/>, which only resizes the
    shape when a human edits it inside PowerPoint — python-pptx never
    recomputes box size, so LLM content longer/shorter than the template's
    sample text overflows (or under-fills) the fixed box. Switching to
    <a:normAutofit/> is the mechanism PowerPoint/LibreOffice use to shrink
    text to fit a box; _bake_autofit_scale below fills in its fontScale
    explicitly rather than trusting the viewer to compute it live.

    A single-line box (a role="title" headline, or any box physically too
    short for more than one line — see _is_single_line_box) additionally turns
    word-wrap off: combined with the shrink below, its text shrinks until it
    fits on one line instead of wrapping and spilling past the box's edge.
    """
    body_pr = shape.text_frame._txBody.find(qn("a:bodyPr"))
    if body_pr is None:
        return
    for tag in ("a:spAutoFit", "a:noAutofit", "a:normAutofit"):
        el = body_pr.find(qn(tag))
        if el is not None:
            body_pr.remove(el)
    body_pr.append(body_pr.makeelement(qn("a:normAutofit"), {}))
    if role == "title" or _is_single_line_box(shape):
        body_pr.set("wrap", "none")


def _shape_font_size_pt(shape: BaseShape) -> Optional[float]:
    for paragraph in shape.text_frame.paragraphs:
        for run in paragraph.runs:
            if run.font.size is not None:
                return run.font.size.pt
    return None


def _is_single_line_box(shape: BaseShape) -> bool:
    """
    A box only tall enough for ~one line at the template's own font size is a
    label/heading, not a paragraph — no matter what the manifest 'role' says.
    Such a box should shrink its text to fit on ONE line (wrap off) instead of
    wrapping to 2-3 lines and squeezing the font tiny to cram them into the
    short box (which reads as an unreadable clump). This catches the common
    case of a short label the manifest-writer didn't happen to tag as a title.
    """
    base_pt = _shape_font_size_pt(shape)
    if base_pt is None or shape.height is None:
        return False
    max_lines = Emu(shape.height).inches * 72 / (_LINE_HEIGHT_FACTOR * base_pt)
    return max_lines < 1.5


def _fits_at(
    line_lengths: list[int], width_in: float, height_in: float, font_pt: float, single_line: bool
) -> bool:
    """
    Would `line_lengths` (one entry per paragraph — each paragraph is a forced
    line break regardless of how short it is) fit in a width_in x height_in box
    at font_pt? A paragraph longer than one line's worth of width still wraps
    and consumes extra lines, so this is not just a total-character check —
    5 short paragraphs need at least 5 lines no matter how wide the box is,
    which a naive total-chars-vs-area estimate would miss.
    """
    if font_pt <= 0:
        return False
    chars_per_line = max(1.0, width_in * 72 / (_CHAR_WIDTH_FACTOR * font_pt))
    if single_line:
        return sum(line_lengths) <= chars_per_line
    lines_needed = sum(max(1, math.ceil(length / chars_per_line)) for length in line_lengths)
    max_lines = height_in * 72 / (_LINE_HEIGHT_FACTOR * font_pt)
    return lines_needed <= max_lines


def _occupied_extent(
    line_lengths: list[int], width_in: float, height_in: float, font_pt: float, single_line: bool
) -> tuple[float, float]:
    """
    The actual (width_in, height_in) the text would occupy at font_pt — as
    opposed to the shape's nominal box size. When the content still doesn't
    fit even at the smallest allowed font, this deliberately reports an
    extent bigger than the nominal box (e.g. more lines than the box is tall)
    so callers can tell a real overflow from a comfortable fit, instead of
    the overflow silently vanishing once it's clamped into the box's shape.
    """
    chars_per_line = max(1.0, width_in * 72 / (_CHAR_WIDTH_FACTOR * font_pt))
    if single_line:
        occupied_w = sum(line_lengths) * _CHAR_WIDTH_FACTOR * font_pt / 72
        return occupied_w, height_in
    lines_needed = sum(max(1, math.ceil(length / chars_per_line)) for length in line_lengths)
    occupied_h = lines_needed * _LINE_HEIGHT_FACTOR * font_pt / 72
    return width_in, occupied_h


def _bake_autofit_scale(
    shape: BaseShape, items: list[str], role: Optional[str]
) -> Optional[tuple[float, float]]:
    """
    Binary-search the largest fontScale (down to _MIN_FONT_SCALE) at which the
    text just written still fits the shape's box, and write it explicitly into
    <a:normAutofit/> instead of leaving fontScale unset for the rendering app
    to compute live on open. Returns the (width_in, height_in) the text
    actually occupies at the chosen scale — even past the box's own edge, if
    the content still doesn't fit at the minimum scale — so a caller can
    check that extent against nearby decorations instead of just trusting
    the shape's nominal, unchanged box size.

    This exists because that live computation is not reliable for
    machine-authored files in practice — the exact failure this fixes is
    LLM-length content overflowing a box sized for the template's short
    sample text and visually overlapping whatever decoration sits below it.
    The sizing model (avg glyph width ≈ half the font's point size, line
    height ≈ 1.2x point size) is a coarse estimate, same order of precision
    PowerPoint's own autofit uses — good enough to keep content inside its
    box, not meant to be typographically exact.
    """
    line_lengths = [len(item) for item in items]
    if not any(line_lengths):
        return None
    base_pt = _shape_font_size_pt(shape)
    if base_pt is None or shape.width is None or shape.height is None:
        return None  # no reliable baseline — leave it to the viewer's live autofit

    width_in = Emu(shape.width).inches
    height_in = Emu(shape.height).inches
    single_line = role == "title" or _is_single_line_box(shape)

    if _fits_at(line_lengths, width_in, height_in, base_pt, single_line):
        return _occupied_extent(line_lengths, width_in, height_in, base_pt, single_line)

    lo, hi = _MIN_FONT_SCALE, 1.0
    for _ in range(12):
        mid = (lo + hi) / 2
        if _fits_at(line_lengths, width_in, height_in, base_pt * mid, single_line):
            lo = mid
        else:
            hi = mid
    scale = lo

    body_pr = shape.text_frame._txBody.find(qn("a:bodyPr"))
    norm_autofit = body_pr.find(qn("a:normAutofit")) if body_pr is not None else None
    if norm_autofit is not None:
        norm_autofit.set("fontScale", str(int(scale * 100000)))
        norm_autofit.set("lnSpcReduction", str(int(min(0.2, (1 - scale) * 0.4) * 100000)))
    return _occupied_extent(line_lengths, width_in, height_in, base_pt * scale, single_line)


def sync_paragraphs(
    shape: BaseShape, items: list[str], role: Optional[str] = None
) -> Optional[tuple[float, float]]:
    """
    Make the text frame have exactly len(items) paragraphs, each holding one
    string, reusing the last paragraph's run formatting as the template for
    any paragraphs that need to be cloned. Returns the (width_in, height_in)
    the filled text actually occupies (see _bake_autofit_scale), or None if
    it couldn't be estimated.
    """
    _ensure_norm_autofit(shape, role)

    tf = shape.text_frame
    paragraphs = list(tf.paragraphs)
    if not paragraphs:
        return None
    if not items:
        items = [""]

    while len(paragraphs) < len(items):
        paragraphs.append(_clone_paragraph(paragraphs[-1]))

    for extra in paragraphs[len(items):]:
        extra._p.getparent().remove(extra._p)
    paragraphs = paragraphs[: len(items)]

    for paragraph, text in zip(paragraphs, items):
        runs = list(paragraph.runs)
        if not runs:
            run = _new_formatted_run(paragraph)
        else:
            run = runs[0]
            for extra_run in runs[1:]:
                extra_run._r.getparent().remove(extra_run._r)
        run.text = text

    return _bake_autofit_scale(shape, items, role)


# ── Repeat slots (whole-shape duplication, e.g. numbered badges) ─────────────

def _find_first_text_shape(shapes: Iterable[BaseShape]) -> BaseShape | None:
    """
    DFS for the first descendant shape that already displays non-blank text.
    Decorative shapes (e.g. freeform icons) may carry an empty text frame,
    so an empty frame is not considered a match.
    """
    for shape in shapes:
        if shape.shape_type == 6:  # GROUP
            found = _find_first_text_shape(shape.shapes)
            if found is not None:
                return found
        elif shape.has_text_frame and shape.text_frame.text.strip():
            return shape
    return None


def _set_numeral(slot_shape: BaseShape, renumber: bool, value: str) -> None:
    if not renumber:
        return
    target = _find_first_text_shape(slot_shape.shapes)
    if target is None:
        return
    sync_paragraphs(target, [value])


def sync_repeat_slots(slide: Slide, spec: RepeatSlotSpec, count: int) -> None:
    slots = [find_shape(slide.shapes, [name]) for name in spec.slot_shape_names]
    count = max(count, 0)

    if count <= len(slots):
        for slot in slots[count:]:
            slot._element.getparent().remove(slot._element)
        for i, slot in enumerate(slots[:count]):
            _set_numeral(slot, spec.renumber, str(i + 1))
        return

    # Need more slots than the template provides: clone the last slot,
    # offsetting each new copy by the delta between the last two slots.
    dx = slots[-1].left - slots[-2].left if len(slots) >= 2 else 0
    dy = slots[-1].top - slots[-2].top if len(slots) >= 2 else 0

    for i, slot in enumerate(slots):
        _set_numeral(slot, spec.renumber, str(i + 1))

    last = slots[-1]
    insert_after = last._element
    for i in range(len(slots), count):
        new_el = copy.deepcopy(last._element)
        insert_after.addnext(new_el)
        insert_after = new_el
        new_shape = next(s for s in slide.shapes if s._element is new_el)
        new_shape.left = last.left + dx * (i - len(slots) + 1)
        new_shape.top = last.top + dy * (i - len(slots) + 1)
        _set_numeral(new_shape, spec.renumber, str(i + 1))


# ── Slide cloning ──────────────────────────────────────────────────────────────

def _remap_relationship_ids(source_part, dest_part, element) -> None:
    """Rewrite every r:id/r:embed/... attr in `element` to a new relationship
    on `dest_part`, pointing at the same target as the source relationship."""
    cache: dict[str, str] = {}
    for el in element.iter():
        for attr, old_rid in list(el.attrib.items()):
            if not attr.startswith(f"{{{_R_NS}}}"):
                continue
            if old_rid not in cache:
                rel = source_part.rels[old_rid]
                if rel.is_external:
                    cache[old_rid] = dest_part.relate_to(rel.target_ref, rel.reltype, is_external=True)
                else:
                    cache[old_rid] = dest_part.relate_to(rel.target_part, rel.reltype)
            el.set(attr, cache[old_rid])


def clone_slide(prs: Presentation, source_index: int) -> Slide:
    """Append a new slide that is a deep copy of prs.slides[source_index]."""
    source = prs.slides[source_index]
    dest = prs.slides.add_slide(source.slide_layout)

    # add_slide() seeds placeholder shapes from the layout; drop them, we
    # are about to copy the source slide's actual shapes wholesale.
    for shape in list(dest.shapes):
        shape._element.getparent().remove(shape._element)

    for shape in source.shapes:
        new_el = copy.deepcopy(shape._element)
        _remap_relationship_ids(source.part, dest.part, new_el)
        dest.shapes._spTree.append(new_el)

    bg = source._element.find(qn("p:cSld") + "/" + qn("p:bg"))
    if bg is not None:
        new_bg = copy.deepcopy(bg)
        _remap_relationship_ids(source.part, dest.part, new_bg)
        c_sld = dest._element.find(qn("p:cSld"))
        c_sld.insert(0, new_bg)

    return dest


def _delete_slide(prs: Presentation, index: int) -> None:
    sld_id_lst = prs.slides._sldIdLst
    sld_id_element = list(sld_id_lst)[index]
    rId = sld_id_element.get(qn("r:id"))
    prs.part.drop_rel(rId)
    sld_id_lst.remove(sld_id_element)


# ── Decorations (DeckStyle.decoration_level) ──────────────────────────────────

def _rects_overlap(a: tuple[float, float, float, float], b: tuple[float, float, float, float]) -> bool:
    return a[0] < b[2] and a[2] > b[0] and a[1] < b[3] and a[3] > b[1]


def _shape_rect(shape: BaseShape) -> Optional[tuple[float, float, float, float]]:
    if shape.left is None or shape.top is None or shape.width is None or shape.height is None:
        return None
    left, top = Emu(shape.left).inches, Emu(shape.top).inches
    return (left, top, left + Emu(shape.width).inches, top + Emu(shape.height).inches)


def _placeholder_nominal_rects(slide: Slide, layout: LayoutManifest) -> list[tuple[float, float, float, float]]:
    """
    The original (pre-fill) box of every placeholder on the slide. A decoration
    overlapping one of these is that text's backdrop/frame — the object the
    template designed the text's color to contrast against (a dark circle under
    a white number, a panel under a title). Removing it would drop the text onto
    a mismatched background and break the contrast the template guaranteed, so
    such decorations must survive every removal path.
    """
    rects: list[tuple[float, float, float, float]] = []
    for spec in layout.placeholders:
        try:
            shape = find_shape(slide.shapes, spec.shape_path)
        except ValueError:
            continue
        rect = _shape_rect(shape)
        if rect is not None:
            rects.append(rect)
    return rects


def _apply_decoration_level(slide: Slide, layout: LayoutManifest, decoration_level: str) -> None:
    """
    Strip free-floating removable decorations for a 'minimal' look — but keep any
    decoration that backs a placeholder (its contrast frame/panel); a lighter
    look must not make text unreadable.
    """
    if decoration_level != "minimal":
        return
    nominal_rects = _placeholder_nominal_rects(slide, layout)
    for deco in layout.decorations:
        if not deco.removable:
            continue
        try:
            shape = find_shape(slide.shapes, [deco.shape_name])
        except ValueError:
            continue
        deco_rect = _shape_rect(shape)
        if deco_rect is not None and any(_rects_overlap(r, deco_rect) for r in nominal_rects):
            continue  # backdrop that guarantees a placeholder's contrast — keep it
        shape._element.getparent().remove(shape._element)


def _resolve_overlaps(
    slide: Slide,
    layout: LayoutManifest,
    occupied: dict[tuple[str, ...], tuple[float, float]],
) -> None:
    """
    Only removes a decoration a placeholder's text OVERFLOWED into — never a
    decoration the text was designed to sit inside. The distinction is purely
    geometric: a decoration that already overlaps a placeholder's NOMINAL box
    is that text's intended frame/backdrop (the circle behind a number badge,
    the panel around a title) and is always kept; a decoration reached only by
    the text's grown EXTENT (which can exceed the nominal box when content
    doesn't fit even at the minimum font), and that the nominal box does NOT
    touch, is something the overgrown text ran into and is removed if
    removable. So most slides keep every decoration; only a decoration a long
    answer genuinely spilled onto disappears.

    A collision against a *non-removable* decoration (background frame,
    structural furniture) can't be auto-fixed by deleting it — that's a
    template/manifest defect, not something safe to patch at render time, so
    it's only logged.
    """
    if not layout.decorations:
        return

    nominal_rects: list[tuple[float, float, float, float]] = []
    extent_rects: list[tuple[float, float, float, float]] = []
    for spec in layout.placeholders:
        extent = occupied.get(tuple(spec.shape_path))
        if extent is None:
            continue
        try:
            shape = find_shape(slide.shapes, spec.shape_path)
        except ValueError:
            continue
        if shape.left is None or shape.top is None:
            continue
        left, top = Emu(shape.left).inches, Emu(shape.top).inches
        nominal_rects.append(
            (left, top, left + Emu(shape.width).inches, top + Emu(shape.height).inches)
        )
        width_in, height_in = extent
        extent_rects.append((left, top, left + width_in, top + height_in))

    if not extent_rects:
        return

    for deco in layout.decorations:
        try:
            deco_shape = find_shape(slide.shapes, [deco.shape_name])
        except ValueError:
            continue
        if deco_shape.left is None or deco_shape.top is None:
            continue
        d_left, d_top = Emu(deco_shape.left).inches, Emu(deco_shape.top).inches
        d_rect = (
            d_left, d_top,
            d_left + Emu(deco_shape.width).inches, d_top + Emu(deco_shape.height).inches,
        )
        # A decoration the text was designed to sit inside (already overlaps the
        # nominal box) is that text's frame/backdrop — never remove it.
        if any(_rects_overlap(r, d_rect) for r in nominal_rects):
            continue
        colliding = any(_rects_overlap(r, d_rect) for r in extent_rects)
        if not colliding:
            continue
        if deco.removable:
            deco_shape._element.getparent().remove(deco_shape._element)
        else:
            _log.warning(
                "layout '%s': content overlaps non-removable decoration '%s' — "
                "this needs a manifest/template fix, not something the renderer can patch",
                layout.layout_id, deco.shape_name,
            )


# ── Public entry point ────────────────────────────────────────────────────────

def render_deck(plan: SlidePlan, manifest: TemplateManifest) -> bytes:
    prs = Presentation(str(manifest.pptx_path))
    original_slide_count = len(prs.slides)
    decoration_level = plan.style.decoration_level if plan.style else "full"

    for slide_item in plan.slides:
        layout: LayoutManifest = manifest.layouts[slide_item.layout_id]
        slide = clone_slide(prs, layout.source_slide_index)
        occupied = _fill_slide(slide, layout, slide_item)
        _apply_decoration_level(slide, layout, decoration_level)
        _resolve_overlaps(slide, layout, occupied)

    for index in range(original_slide_count - 1, -1, -1):
        _delete_slide(prs, index)

    buffer = BytesIO()
    prs.save(buffer)
    return buffer.getvalue()


def _fill_slide(
    slide: Slide, layout: LayoutManifest, slide_item: SlideItem
) -> dict[tuple[str, ...], tuple[float, float]]:
    occupied: dict[tuple[str, ...], tuple[float, float]] = {}
    for spec in layout.placeholders:
        value = slide_item.get(spec.key)
        content = value.content if value else [""]
        shape = find_shape(slide.shapes, spec.shape_path)
        extent = sync_paragraphs(shape, content, role=spec.role)
        if extent is not None:
            occupied[tuple(spec.shape_path)] = extent
        if spec.repeat_slots:
            sync_repeat_slots(slide, spec.repeat_slots, len(content))
    return occupied
