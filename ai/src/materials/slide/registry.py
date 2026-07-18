"""
registry.py (slide)
─────────────────────
Step 2 — Template Resolver.

The actual registry of known `template_id`s, each mapped to a
`TemplateManifest` (schema defined in manifest.py). Adding a new template
means adding a new entry here — no other file needs to change.
"""

from __future__ import annotations

from pathlib import Path

from .manifest import LayoutManifest, PlaceholderSpec, RepeatSlotSpec, TemplateManifest

TEMPLATES_DIR = Path(__file__).parent / "templates"

# Slide indices/shape names below were extracted by inspecting
# templates/lesson_default.pptx directly (python-pptx shell).

_LESSON_DEFAULT = TemplateManifest(
    template_id="lesson_default",
    pptx_path=TEMPLATES_DIR / "lesson_default.pptx",
    layouts={
        "cover": LayoutManifest(
            layout_id="cover",
            description="Opening slide: big title, subtitle/course name, presenter line.",
            source_slide_index=1,
            placeholders=[
                PlaceholderSpec(key="title", shape_path=["TextBox 8"], max_chars=60),
                PlaceholderSpec(key="subtitle", shape_path=["TextBox 9"], max_chars=100),
                PlaceholderSpec(key="presenter", shape_path=["TextBox 10"], max_chars=60),
            ],
        ),
        "section_header": LayoutManifest(
            layout_id="section_header",
            description="Section divider: big section number + section title.",
            source_slide_index=5,
            placeholders=[
                PlaceholderSpec(key="section_number", shape_path=["TextBox 13"], max_chars=3),
                PlaceholderSpec(key="section_title", shape_path=["Group 8", "TextBox 10"], max_chars=60),
            ],
        ),
        "content_two_col": LayoutManifest(
            layout_id="content_two_col",
            description="Title + two body text blocks side by side.",
            source_slide_index=8,
            placeholders=[
                PlaceholderSpec(key="title", shape_path=["TextBox 15"], max_chars=40),
                PlaceholderSpec(key="body_left", shape_path=["TextBox 16"], max_chars=400),
                PlaceholderSpec(key="body_right", shape_path=["TextBox 17"], max_chars=400),
            ],
        ),
        "bullet_steps": LayoutManifest(
            layout_id="bullet_steps",
            description=(
                "Numbered-step content slide: title, intro line, label, and up to 3 "
                "numbered steps (each step badge is a template slot — more than 3 "
                "steps clones extra badges, fewer deletes unused ones)."
            ),
            source_slide_index=7,
            placeholders=[
                PlaceholderSpec(key="title", shape_path=["TextBox 28"], max_chars=60),
                PlaceholderSpec(key="intro", shape_path=["TextBox 9"], max_chars=150),
                PlaceholderSpec(key="label", shape_path=["TextBox 10"], max_chars=60),
                PlaceholderSpec(
                    key="steps",
                    shape_path=["TextBox 29"],
                    max_chars=600,
                    repeat_slots=RepeatSlotSpec(
                        slot_shape_names=["Group 15", "Group 20", "Group 25"],
                    ),
                ),
            ],
        ),
        "quiz_mcq": LayoutManifest(
            layout_id="quiz_mcq",
            description=(
                "Quiz slide: a `counter` label (e.g. 'Câu hỏi số 3') and "
                "`content_lines` — first line is the question, remaining lines "
                "are the answer choices, one per line."
            ),
            source_slide_index=24,
            placeholders=[
                PlaceholderSpec(key="counter", shape_path=["TextBox 14"], max_chars=20),
                PlaceholderSpec(key="content_lines", shape_path=["TextBox 9"], max_chars=400),
            ],
        ),
        "closing": LayoutManifest(
            layout_id="closing",
            description="Closing/thank-you slide with a single short message.",
            source_slide_index=67,
            placeholders=[
                PlaceholderSpec(key="message", shape_path=["Group 4", "TextBox 6"], max_chars=30),
            ],
        ),
    },
)

TEMPLATE_REGISTRY: dict[str, TemplateManifest] = {
    _LESSON_DEFAULT.template_id: _LESSON_DEFAULT,
}


def resolve_template(template_id: str) -> TemplateManifest:
    """Step 2 — Template Resolver. Raises ValueError (→ HTTP 400) if unknown."""
    manifest = TEMPLATE_REGISTRY.get(template_id)
    if manifest is None:
        raise ValueError(
            f"Unknown template_id '{template_id}'. "
            f"Available: {sorted(TEMPLATE_REGISTRY.keys())}"
        )
    return manifest
