"""
service.py (slide)
────────────────────
Thin orchestration layer, split to match the two API endpoints:

  plan_slide_deck()   — steps 1-4: Request → Template Resolver → LLM Planner
                         → Validator (with self-repair). Returns a SlidePlan
                         (JSON-serialisable, carries its own template_id).
  render_slide_plan() — steps 5-6: Renderer → Cloudinary upload. Returns the
                         normalized {job_id, asset, metadata} dict for the
                         backend to persist (mirrors the video pipeline — the
                         backend never touches the .pptx bytes).
"""

from __future__ import annotations

import re
import uuid
from pathlib import Path

from src.core import LLMClient
from src.core.storage import upload_asset

from .pipeline import plan_slides, validate_plan
from .renderer import render_deck
from .registry import resolve_template
from .schemas import GenerateSlideRequest, SlidePlan

ARTIFACTS_DIR = Path(__file__).resolve().parents[3] / "artifacts"


def _slugify(text: str) -> str:
    slug = re.sub(r"[^a-zA-Z0-9]+", "_", text).strip("_").lower()
    return slug or "slides"


def plan_slide_deck(request: GenerateSlideRequest, client: LLMClient | None = None) -> SlidePlan:
    manifest = resolve_template(request.template_id)
    client = client or LLMClient()
    return plan_slides(request, manifest, client=client)


def render_slide_plan(plan: SlidePlan) -> dict:
    """
    Render the (possibly FE-edited) plan to a .pptx, upload it to Cloudinary,
    and return {job_id, asset, metadata} for the backend to persist. The local
    file is scratch space — deleted once uploaded so decks don't pile up on disk.
    """
    manifest = resolve_template(plan.template_id)

    # The plan may have been edited by the frontend after step 1 — re-validate it
    # against the manifest (skip the exact-count check, since editing can add or
    # remove slides) so a corrupted plan fails clearly instead of crashing the
    # renderer mid-deck. Chapter structure (num_slide_sections) is still enforced.
    errors = validate_plan(plan, manifest, num_slides=None, num_slide_sections=plan.num_slide_sections)
    if errors:
        raise ValueError("Invalid SlidePlan:\n" + "\n".join(errors))

    deck_bytes = render_deck(plan, manifest)

    ARTIFACTS_DIR.mkdir(parents=True, exist_ok=True)
    job_id = uuid.uuid4().hex
    filename = f"{_slugify(plan.template_id)}_{job_id[:8]}.pptx"
    output_path = ARTIFACTS_DIR / filename
    output_path.write_bytes(deck_bytes)

    try:
        # resource_type="raw": Cloudinary stores .pptx as an opaque file (not
        # transcoded like video/image). Keep the .pptx suffix in the public_id so
        # the delivery URL ends in .pptx and downloads open in PowerPoint.
        asset = upload_asset(
            output_path,
            public_id=f"{job_id}.pptx",
            subfolder="slides",
            resource_type="raw",
        )
    finally:
        output_path.unlink(missing_ok=True)

    return {
        "job_id": job_id,
        "asset": asset,
        "metadata": {
            "template_id": plan.template_id,
            "slide_count": len(plan.slides),
        },
    }
