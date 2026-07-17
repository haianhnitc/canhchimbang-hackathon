"""
main.py (cli)
──────────────
CLI entry point. Run with:

    python main.py exam --topic "Calculus.Algebra" --num-questions 4
    python main.py exam --topic "Physics.Mechanics" --easy 1 --medium 2 --hard 1 --figure 1
    python main.py video --topic "Calculus"     # not implemented yet
    python main.py lecture --topic "Calculus"   # not implemented yet
"""

from __future__ import annotations

import argparse
import json
import sys

from src.materials.exam.schemas import GenerateExamRequest
from src.materials.exam.service import generate_exam
from src.materials.lecture.schemas import GenerateLectureRequest
from src.materials.lecture.service import generate_lecture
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

    lecture_parser = subparsers.add_parser("lecture", help="Generate a lecture (not implemented yet).")
    lecture_parser.add_argument("--topic", "-t", default="High School Mathematics")
    lecture_parser.add_argument("--num-sections", type=int, default=3)
    lecture_parser.add_argument("--requirement", "-r", default=None)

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
        questions = generate_exam(request)
    except ValueError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)

    output_json = json.dumps(questions, ensure_ascii=False, indent=2)
    print(output_json)

    if args.output:
        with open(args.output, "w", encoding="utf-8") as f:
            f.write(output_json)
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


def _run_lecture(args: argparse.Namespace) -> None:
    request = GenerateLectureRequest(
        topic=args.topic,
        num_sections=args.num_sections,
        requirement=args.requirement,
    )
    try:
        generate_lecture(request)
    except NotImplementedError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        sys.exit(1)


_HANDLERS = {
    "exam": _run_exam,
    "video": _run_video,
    "lecture": _run_lecture,
}


# ── Main ──────────────────────────────────────────────────────────────────────

def main() -> None:
    args = build_parser().parse_args()
    _HANDLERS[args.material](args)


if __name__ == "__main__":
    main()
