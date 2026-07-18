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
from io import BytesIO
from typing import Iterable

from pptx import Presentation
from pptx.oxml.ns import qn
from pptx.shapes.base import BaseShape
from pptx.slide import Slide
from pptx.text.text import _Paragraph

from .manifest import LayoutManifest, RepeatSlotSpec, TemplateManifest
from .schemas import SlideItem, SlidePlan

_R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"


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


def _ensure_norm_autofit(shape: BaseShape) -> None:
    """
    Template placeholders ship with <a:spAutoFit/>, which only resizes the
    shape when a human edits it inside PowerPoint — python-pptx never
    recomputes box size, so LLM content longer/shorter than the template's
    sample text overflows (or under-fills) the fixed box. Switching to
    <a:normAutofit/> makes PowerPoint/LibreOffice/Google Slides shrink the
    font live at open-time to fit the existing box instead.
    """
    body_pr = shape.text_frame._txBody.find(qn("a:bodyPr"))
    if body_pr is None:
        return
    for tag in ("a:spAutoFit", "a:noAutofit", "a:normAutofit"):
        el = body_pr.find(qn(tag))
        if el is not None:
            body_pr.remove(el)
    body_pr.append(body_pr.makeelement(qn("a:normAutofit"), {}))


def sync_paragraphs(shape: BaseShape, items: list[str]) -> None:
    """
    Make the text frame have exactly len(items) paragraphs, each holding one
    string, reusing the last paragraph's run formatting as the template for
    any paragraphs that need to be cloned.
    """
    _ensure_norm_autofit(shape)

    tf = shape.text_frame
    paragraphs = list(tf.paragraphs)
    if not paragraphs:
        return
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


# ── Public entry point ────────────────────────────────────────────────────────

def render_deck(plan: SlidePlan, manifest: TemplateManifest) -> bytes:
    prs = Presentation(str(manifest.pptx_path))
    original_slide_count = len(prs.slides)

    for slide_item in plan.slides:
        layout: LayoutManifest = manifest.layouts[slide_item.layout_id]
        slide = clone_slide(prs, layout.source_slide_index)
        _fill_slide(slide, layout, slide_item)

    for index in range(original_slide_count - 1, -1, -1):
        _delete_slide(prs, index)

    buffer = BytesIO()
    prs.save(buffer)
    return buffer.getvalue()


def _fill_slide(slide: Slide, layout: LayoutManifest, slide_item: SlideItem) -> None:
    for spec in layout.placeholders:
        value = slide_item.get(spec.key)
        content = value.content if value else [""]
        shape = find_shape(slide.shapes, spec.shape_path)
        sync_paragraphs(shape, content)
        if spec.repeat_slots:
            sync_repeat_slots(slide, spec.repeat_slots, len(content))
