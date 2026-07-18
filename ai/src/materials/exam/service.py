"""
service.py (exam)
──────────────────
Thin orchestration layer: validates request, resolves defaults,
then delegates to run_pipeline().
"""

from __future__ import annotations

from src.core import LLMClient

from .pipeline import run_pipeline
from .schemas import GenerateExamRequest


def _resolve_difficulty(
    easy: int | None,
    medium: int | None,
    hard: int | None,
    num_questions: int,
) -> tuple[int, int, int]:
    """
    Return (easy, medium, hard) counts.
    If all three are None, distribute evenly across the total.
    Otherwise validate that they sum to num_questions.
    """
    if all(v is None for v in (easy, medium, hard)):
        base = num_questions // 3
        return base, base, num_questions - 2 * base

    easy_val   = easy   or 0
    medium_val = medium or 0
    hard_val   = hard   or 0

    total = easy_val + medium_val + hard_val
    if total != num_questions:
        raise ValueError(
            f"easy ({easy_val}) + medium ({medium_val}) + hard ({hard_val}) "
            f"must equal num_questions ({num_questions})"
        )
    return easy_val, medium_val, hard_val


def generate_exam(request: GenerateExamRequest) -> str:
    """
    Validate the request, resolve defaults, then run the 4-step pipeline.

    Returns:
        Plain text with one "#Question: ... / #Option: ... / #Answer: ..."
        block per question.
    """
    num_questions = request.num_questions
    figure = request.figure or 0
    table  = request.table  or 0

    easy, medium, hard = _resolve_difficulty(
        request.easy, request.medium, request.hard, num_questions
    )

    client = LLMClient()
    return run_pipeline(
        num_questions=num_questions,
        topics=request.topic,
        easy=easy,
        medium=medium,
        hard=hard,
        figure=figure,
        table=table,
        additional_requirements=request.requirement or "",
        client=client,
    )
