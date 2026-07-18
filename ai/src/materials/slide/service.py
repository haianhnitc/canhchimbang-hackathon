"""
service.py (slide)
────────────────────
Thin orchestration layer, split to match the two API endpoints:

  plan_slide_deck()   — steps 1-4: Request → Template Resolver → LLM Planner
                         → Validator (with self-repair). Returns a SlidePlan
                         (JSON-serialisable, carries its own template_id).
  render_slide_plan() — steps 5-6: Renderer → the finished deck is written
                         to ARTIFACTS_DIR and returned as bytes.
"""

from __future__ import annotations

import re
import uuid
from pathlib import Path

from src.core import LLMClient

from .pipeline import plan_slides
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


def render_slide_plan(plan: SlidePlan) -> tuple[bytes, Path]:
    manifest = resolve_template(plan.template_id)
    deck_bytes = render_deck(plan, manifest)

    ARTIFACTS_DIR.mkdir(parents=True, exist_ok=True)
    filename = f"{_slugify(plan.template_id)}_{uuid.uuid4().hex[:8]}.pptx"
    output_path = ARTIFACTS_DIR / filename
    output_path.write_bytes(deck_bytes)

    return deck_bytes, output_path
