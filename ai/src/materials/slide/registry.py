"""
registry.py (slide)
─────────────────────
Step 2 — Template Resolver.

TEMPLATE_REGISTRY is loaded dynamically at import time from every
`*.manifest.json` file in TEMPLATES_DIR (see manifest_writer.py for how
those are authored). Registering a new template means dropping its .pptx
and generated .manifest.json into TEMPLATES_DIR — this module never needs
to change.
"""

from __future__ import annotations

from pathlib import Path

from .manifest import TemplateManifest
from .manifest_writer import load_manifest

TEMPLATES_DIR = Path(__file__).parent / "templates"


def _load_registry() -> dict[str, TemplateManifest]:
    registry: dict[str, TemplateManifest] = {}
    for manifest_path in sorted(TEMPLATES_DIR.glob("*.manifest.json")):
        manifest = load_manifest(manifest_path)
        registry[manifest.template_id] = manifest
    return registry


TEMPLATE_REGISTRY: dict[str, TemplateManifest] = _load_registry()


def resolve_template(template_id: str) -> TemplateManifest:
    """Step 2 — Template Resolver. Raises ValueError (→ HTTP 400) if unknown."""
    manifest = TEMPLATE_REGISTRY.get(template_id)
    if manifest is None:
        raise ValueError(
            f"Unknown template_id '{template_id}'. "
            f"Available: {sorted(TEMPLATE_REGISTRY.keys())}"
        )
    return manifest
