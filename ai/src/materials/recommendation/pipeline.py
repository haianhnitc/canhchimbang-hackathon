"""
pipeline.py (recommendation)
─────────────────────────────
Single-step LLM call: analyze the raw pre-course survey text and produce a
structured RecommendationData object. Unlike the exam pipeline (fact-checkable
answers, worth cross-verifying), a study-plan recommendation is a judgment
call, not a fact — so there's no second-opinion/verification step, only a
self-repair retry loop if the model's JSON doesn't validate against the
response schema (mirrors the slide pipeline's validator-retry pattern).

Data flow:
  Prompt (survey_text + course_name) → LLM JSON → validated against
  RecommendationData → return, or retry once with the validation error fed
  back to the model.
"""

from __future__ import annotations

from pathlib import Path

from pydantic import ValidationError

from src import config
from src.core import LLMClient

from .schemas import RecommendationData

PROMPTS_DIR = Path(__file__).parent / "prompts"
_RECOMMENDATION_PROMPT = PROMPTS_DIR / "recommendation.md"

_RETRY_SYSTEM_SUFFIX = (
    "\n\nIMPORTANT: Your previous response did not match the required JSON "
    "schema. Error: {error}\n"
    "Respond again with ONLY a single valid JSON object matching the schema "
    "described above — no markdown fences, no extra text."
)


def _read_prompt(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def run_pipeline(
    survey_text: str,
    course_name: str,
    client: LLMClient | None = None,
) -> RecommendationData:
    """
    Analyze the raw survey text and return a validated RecommendationData.

    Raises:
        ValueError: If the model fails to produce a schema-valid JSON object
            after config.RECOMMENDATION_REGEN_LIMIT + 1 attempts.
    """
    client = client or LLMClient()

    system_prompt = (
        "Bạn là một trợ lý phân tích khảo sát học tập, luôn trả lời bằng JSON hợp lệ."
    )
    user_prompt = (
        _read_prompt(_RECOMMENDATION_PROMPT)
        .replace("{course_name}", course_name)
        .replace("{survey_text}", survey_text)
    )

    last_exc: Exception | None = None
    for attempt in range(config.RECOMMENDATION_REGEN_LIMIT + 1):
        prompt_for_attempt = (
            user_prompt
            if last_exc is None
            else user_prompt + _RETRY_SYSTEM_SUFFIX.format(error=last_exc)
        )
        try:
            raw = client.call_json(
                system_prompt=system_prompt,
                user_prompt=prompt_for_attempt,
                temperature=config.RECOMMENDATION_TEMPERATURE,
                max_tokens=config.RECOMMENDATION_MAX_TOKENS,
            )
            return RecommendationData(**raw)
        except (ValidationError, ValueError, TypeError) as exc:
            last_exc = exc

    raise ValueError(
        f"Recommendation pipeline failed after "
        f"{config.RECOMMENDATION_REGEN_LIMIT + 1} attempt(s).\nLast error: {last_exc}"
    )
