"""
main.py (cli)
──────────────
CLI entry point. Run with:

    python main.py exam --topic "Calculus.Algebra" --num-questions 4
    python main.py exam --topic "Physics.Mechanics" --easy 1 --medium 2 --hard 1 --figure 1
    python main.py video --topic "Calculus"     # not implemented yet
"""

from __future__ import annotations

import argparse
import shutil
import sys
from pathlib import Path

from src.materials.exam.schemas import GenerateExamRequest
from src.materials.exam.service import generate_exam
from src.materials.slide.manifest_writer import generate_manifest, save_manifest
from src.materials.slide.registry import TEMPLATES_DIR, resolve_template
from src.materials.slide.renderer import render_deck
from src.materials.slide.schemas import GenerateSlideRequest, LessonInput
from src.materials.slide.service import plan_slide_deck
from src.materials.slide.template_customizer import customize_template
from src.materials.video.schemas import GenerateVideoRequest
from src.materials.video.service import generate_video


# ── CLI ───────────────────────────────────────────────────────────────────────

def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Generate education material using an LLM-backed pipeline."
    )
    subparsers = parser.add_subparsers(dest="material", required=True)

    exam_parser = subparsers.add_parser("exam", help="Generate a self-verified exam using DeepSeek V3.")
    exam_parser.add_argument(
        "--topic", "-t",
        default="High School Mathematics",
        help="Exam topic(s), separated by '.' (e.g. 'Algebra.Geometry')",
    )
    exam_parser.add_argument(
        "--num-questions", "-n",
        type=int, default=4,
        help="Total number of questions (default: 4)",
    )
    exam_parser.add_argument("--easy",   type=int, default=None, help="Number of easy questions")
    exam_parser.add_argument("--medium", type=int, default=None, help="Number of medium questions")
    exam_parser.add_argument("--hard",   type=int, default=None, help="Number of hard questions")
    exam_parser.add_argument(
        "--figure", type=int, default=None,
        help="Number of questions with a figure (image description)"
    )
    exam_parser.add_argument(
        "--table", type=int, default=None,
        help="Number of questions with a markdown table"
    )
    exam_parser.add_argument(
        "--requirement", "-r",
        default=None,
        help="Additional requirements injected into Step 2 and Step 3 prompts",
    )
    exam_parser.add_argument(
        "--output", "-o",
        default=None,
        help="Optional path to write the exam JSON output",
    )

    video_parser = subparsers.add_parser("video", help="Generate a video script (not implemented yet).")
    video_parser.add_argument("--topic", "-t", default="High School Mathematics")
    video_parser.add_argument("--duration-minutes", type=int, default=5)
    video_parser.add_argument("--requirement", "-r", default=None)

    slide_parser = subparsers.add_parser("slide", help="Generate a .pptx slide deck for a lesson.")
    slide_parser.add_argument("--title", required=True, help="Lesson title (also used as the topic)")
    slide_parser.add_argument("--summary", required=True, help="Lesson summary")
    slide_parser.add_argument("--num-slides", "-n", type=int, default=6, help="Exact number of slides to generate")
    slide_parser.add_argument("--style", default=None, help="Presentation-style guidance for the planner")
    slide_parser.add_argument("--template-id", default="lesson_default")
    slide_parser.add_argument("--output", "-o", default="slides.pptx", help="Path to write the .pptx file")

    template_parser = subparsers.add_parser(
        "template", help="Auto-generate a TemplateManifest for a new .pptx and register it."
    )
    template_parser.add_argument("--pptx", required=True, help="Path to the source .pptx file")
    template_parser.add_argument("--template-id", required=True, help="Registry key for the new template")

    customize_parser = subparsers.add_parser(
        "customize-template",
        help="Recolor a registered template for a specific course and register the result as a new template.",
    )
    customize_parser.add_argument("--from-template", required=True, help="template_id of the base template")
    customize_parser.add_argument("--template-id", required=True, help="Registry key for the new, customized template")
    customize_parser.add_argument(
        "--brief", required=True,
        help="Short description of the course/mood to steer the recolor (e.g. 'Sinh học lớp 10, tươi sáng, xanh lá')",
    )
    customize_parser.add_argument(
        "--decoration-level", choices=["full", "minimal"], default="full",
        help="'minimal' strips every removable decoration from the new template for a lighter look",
    )

    regen_parser = subparsers.add_parser(
        "regenerate-manifest",
        help="Rebuild the manifest of an already-registered template in place (after editing its .pptx).",
    )
    regen_parser.add_argument("--template-id", required=True, help="Registry key of the template to rebuild")

    return parser


def _run_exam(args: argparse.Namespace) -> None:
    try:
        request = GenerateExamRequest(
            topic=args.topic,
            num_questions=args.num_questions,
            easy=args.easy,
            medium=args.medium,
            hard=args.hard,
            figure=args.figure,
            table=args.table,
            requirement=args.requirement,
        )
        exam_text = generate_exam(request)
    except ValueError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)

    print(exam_text)

    if args.output:
        with open(args.output, "w", encoding="utf-8") as f:
            f.write(exam_text)
        print(f"\nExam saved to: {args.output}", file=sys.stderr)


def _run_video(args: argparse.Namespace) -> None:
    request = GenerateVideoRequest(
        topic=args.topic,
        duration_minutes=args.duration_minutes,
        requirement=args.requirement,
    )
    try:
        generate_video(request)
    except NotImplementedError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)


def _run_slide(args: argparse.Namespace) -> None:
    request = GenerateSlideRequest(
        lesson=LessonInput(title=args.title, summary=args.summary),
        num_slides=args.num_slides,
        style_prompt=args.style,
        template_id=args.template_id,
    )
    try:
        plan = plan_slide_deck(request)
        # CLI renders locally only — the /slides/generate API path additionally
        # uploads to Cloudinary (render_slide_plan), which this offline tool skips.
        deck_bytes = render_deck(plan, resolve_template(plan.template_id))
    except (ValueError, KeyError) as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)

    with open(args.output, "wb") as f:
        f.write(deck_bytes)
    print(f"Slides saved to: {args.output}", file=sys.stderr)


def _run_template(args: argparse.Namespace) -> None:
    TEMPLATES_DIR.mkdir(parents=True, exist_ok=True)
    dest_pptx = TEMPLATES_DIR / f"{args.template_id}.pptx"

    source_pptx = Path(args.pptx)
    if source_pptx.resolve() != dest_pptx.resolve():
        shutil.copyfile(source_pptx, dest_pptx)

    try:
        manifest = generate_manifest(args.template_id, dest_pptx)
    except ValueError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)

    manifest_path = TEMPLATES_DIR / f"{args.template_id}.manifest.json"
    save_manifest(manifest, manifest_path)
    print(f"Registered template '{args.template_id}' with {len(manifest.layouts)} layout(s).", file=sys.stderr)
    print(f"Manifest saved to: {manifest_path}", file=sys.stderr)


def _run_customize_template(args: argparse.Namespace) -> None:
    try:
        base_manifest = resolve_template(args.from_template)
        manifest = customize_template(
            base_manifest,
            new_template_id=args.template_id,
            brief=args.brief,
            decoration_level=args.decoration_level,
        )
    except ValueError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)

    print(
        f"Registered template '{args.template_id}' (customized from '{args.from_template}') "
        f"with {len(manifest.layouts)} layout(s).",
        file=sys.stderr,
    )
    print(f"Manifest saved to: {TEMPLATES_DIR / f'{args.template_id}.manifest.json'}", file=sys.stderr)


def _run_regenerate_manifest(args: argparse.Namespace) -> None:
    pptx_path = TEMPLATES_DIR / f"{args.template_id}.pptx"
    if not pptx_path.exists():
        print(f"Error: no registered template .pptx at {pptx_path}", file=sys.stderr)
        sys.exit(1)

    try:
        manifest = generate_manifest(args.template_id, pptx_path)
    except ValueError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)

    manifest_path = TEMPLATES_DIR / f"{args.template_id}.manifest.json"
    save_manifest(manifest, manifest_path)
    print(f"Regenerated manifest for '{args.template_id}' with {len(manifest.layouts)} layout(s).", file=sys.stderr)
    print(f"Manifest saved to: {manifest_path}", file=sys.stderr)


_HANDLERS = {
    "exam": _run_exam,
    "video": _run_video,
    "slide": _run_slide,
    "template": _run_template,
    "customize-template": _run_customize_template,
    "regenerate-manifest": _run_regenerate_manifest,
}


# ── Main ──────────────────────────────────────────────────────────────────────

def main() -> None:
    args = build_parser().parse_args()
    _HANDLERS[args.material](args)


if __name__ == "__main__":
    main()
