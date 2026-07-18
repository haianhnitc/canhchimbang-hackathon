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

from src.core import LLMClient

from .introspect import extract_structure
from .manifest import TemplateManifest
from .renderer import find_shape

PROMPTS_DIR = Path(__file__).parent / "prompts"
_MANIFEST_PROMPT = PROMPTS_DIR / "manifest_writer.md"

MAX_REPAIR_ATTEMPTS = 1

_SYSTEM_PROMPT = (
    "Bạn là một trợ lý chỉ trả lời bằng JSON hợp lệ, không kèm giải thích hay markdown fences."
)


def _build_prompt(template_id: str, structure: list[dict]) -> str:
    template = _MANIFEST_PROMPT.read_text(encoding="utf-8")
    return (
        template
        .replace("{template_id}", template_id)
        .replace("{slide_structure}", json.dumps(structure, ensure_ascii=False, indent=2))
    )


def validate_manifest(manifest: TemplateManifest, pptx_path: Path) -> list[str]:
    """Checks every layout's source_slide_index/shape_path/repeat_slots actually resolve."""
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
                find_shape(shapes, ph.shape_path)
            except ValueError as exc:
                errors.append(f"Layout '{layout_id}', placeholder '{ph.key}': {exc}")

            if ph.repeat_slots:
                for slot_name in ph.repeat_slots.slot_shape_names:
                    try:
                        find_shape(shapes, [slot_name])
                    except ValueError as exc:
                        errors.append(
                            f"Layout '{layout_id}', placeholder '{ph.key}' repeat_slots: {exc}"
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
