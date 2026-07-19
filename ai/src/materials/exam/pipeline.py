"""
pipeline.py (exam)
───────────────────
4-step batch pipeline using prompt files directly.
Each step calls the LLM exactly once for all questions simultaneously.

Data flow:
  Step 1 → JSON array (skeleton)        validated → serialised as clean JSON for Step 2
  Step 2 → JSON array (full questions)  validated → filtered for Step 3
  Step 3 → JSON array (explanations)    validated → merged with Step 2 for Step 4
  Step 4 → JSON array (final answers)   validated → assembled into final response
  Final  → flat list with reassigned 7-digit IDs

JSON-array parsing/retry robustness lives in src.core.json_utils (shared
across material types); this module only holds exam-specific step wiring.
"""

from __future__ import annotations

import json
import random
import re
from pathlib import Path

from src.core import LLMClient
from src.core.json_utils import call_with_retry

PROMPTS_DIR = Path(__file__).parent / "prompts"

_PHASE_0 = PROMPTS_DIR / "phase_0_domain.md"
_PHASE_1 = PROMPTS_DIR / "phase_1_skeleton.md"
_PHASE_2 = PROMPTS_DIR / "phase_2_question.md"
_PHASE_3 = PROMPTS_DIR / "phase_3_explanation.md"
_PHASE_4 = PROMPTS_DIR / "phase_4_verification.md"

# How many times to re-generate Step 2 when the dangling-code guard trips.
_CODE_GUARD_RETRIES = 1

# Required fields that must be present in every item for each step
_REQUIRED_FIELDS: dict[str, list[str]] = {
    "Step 1": ["id", "topic", "additional_content", "type", "difficulty"],
    "Step 2": ["id", "topic", "question_text", "correct_answer", "additional_content", "difficulty", "type"],
    "Step 3": ["id", "correct_answer"],
    "Step 4": ["id", "final_answer"],
}


# ── Helpers ───────────────────────────────────────────────────────────────────

def _read_prompt(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def _random_7_digit_id() -> int:
    """Generate a random 7-digit integer (1_000_000 – 9_999_999)."""
    return random.randint(1_000_000, 9_999_999)


def _topics_to_bullets(topics_str: str) -> str:
    """
    Split topic string by '.' and format each part as a bullet-list item.
    Example: "Đại số.Hình học" → "- Đại số\\n- Hình học"
    """
    parts = [t.strip() for t in topics_str.split(".") if t.strip()]
    return "\n".join(f"- {p}" for p in parts)


# ── Phase 0: domain resolver (topic → subject-specific formatting guidance) ────

def _resolve_domain_guidance(client: LLMClient, topic_bullets: str) -> str:
    """
    Turn the request's topics into a short subject-specific formatting note that
    gets injected into the Step 1/Step 2 prompts (`{domain_guidance}`). Keeps the
    phase prompts as generic format frameworks while adapting *how* questions are
    presented per domain — e.g. for programming topics it prescribes embedding
    short code inline in a narrative instead of a dangling "Xét đoạn ... sau:".
    Best-effort: if the call fails, generation proceeds with no extra guidance.
    """
    prompt = _read_prompt(_PHASE_0).replace("{topics}", topic_bullets)
    try:
        return client.call(
            system_prompt="Bạn chỉ trả về một đoạn hướng dẫn ngắn bằng tiếng Việt, không kèm gì khác.",
            user_prompt=prompt,
            max_tokens=512,
        ).strip()
    except Exception:
        return ""


# ── Step 2 dangling-code guard (2C) ───────────────────────────────────────────

# A question that points at a code block sitting at the very end with nothing
# after it (the exact "Xét đoạn chương trình sau:            " failure).
_CODE_REF_TRAILING = re.compile(
    r"(đoạn\s+(chương\s+trình|mã|code|lệnh)|chương\s+trình|đoạn\s+code)"
    r"[^.\n]*?(sau|dưới\s+đây)\s*[:：]?\s*$",
    re.IGNORECASE,
)
# A question that mentions a code block anywhere...
_CODE_MENTION = re.compile(
    r"đoạn\s+(chương\s+trình|mã|code|lệnh)|chương\s+trình\s+(sau|dưới\s+đây)",
    re.IGNORECASE,
)
# ...but contains no code-like token at all (so the code is genuinely absent).
_CODE_TOKEN = re.compile(
    r"[=(){}\[\];`]|\b(print|input|for|while|if|else|def|return|import|range|len|int|str|float|bool|True|False)\b"
)


def _has_dangling_code_reference(text: str) -> bool:
    t = (text or "").strip()
    if not t:
        return False
    if _CODE_REF_TRAILING.search(t):
        return True
    return bool(_CODE_MENTION.search(t) and not _CODE_TOKEN.search(t))


def _dangling_code_ids(questions: list[dict]) -> list:
    return [q.get("id") for q in questions if _has_dangling_code_reference(q.get("question_text", ""))]


def _generate_step2(client: LLMClient, prompt2: str) -> list[dict]:
    """
    Step 2 with a semantic safety net: if any generated question references a
    code block that isn't actually present, re-generate with a targeted
    correction (up to _CODE_GUARD_RETRIES). Never hard-fails — a soft content
    issue shouldn't 500 the whole exam, so the last attempt is returned as-is.
    """
    step2 = call_with_retry(client, prompt2, "Step 2", _REQUIRED_FIELDS["Step 2"])
    for _ in range(_CODE_GUARD_RETRIES):
        bad = _dangling_code_ids(step2)
        if not bad:
            break
        correction = (
            "\n\n<correction>\n"
            f"Các câu hỏi id {bad} đang tham chiếu tới một đoạn code/chương trình nhưng KHÔNG có "
            "code kèm theo (ví dụ kết thúc bằng 'Xét đoạn chương trình sau:' rồi bỏ trống). "
            "SINH LẠI TOÀN BỘ danh sách: với câu hỏi lập trình, nhúng đoạn code NGẮN (một câu lệnh) "
            "TRỰC TIẾP vào lời kể tình huống (ví dụ: 'Bạn An dùng câu lệnh: name = input(\"Nhập tên: \") "
            "...'), TUYỆT ĐỐI KHÔNG dùng khối 'Xét đoạn ... sau:' để trống.\n"
            "</correction>"
        )
        step2 = call_with_retry(client, prompt2 + correction, "Step 2", _REQUIRED_FIELDS["Step 2"])
    return step2


# ── Step data-transform helpers ───────────────────────────────────────────────

def _filter_for_step3(questions: list[dict]) -> list[dict]:
    """
    Filter Step 2 output to only the fields required by Step 3:
      - id
      - question_text
      - type
      - choices          (only if type == "multiple_choice")
      - figure_content   (only if additional_content == "figure")
      - table_content    (only if additional_content == "table")
    """
    result: list[dict] = []
    for q in questions:
        item: dict = {
            "id": q["id"],
            "question_text": q["question_text"],
            "type": q["type"],
        }
        if q.get("type") == "multiple_choice" and q.get("choices"):
            item["choices"] = q["choices"]
        if q.get("additional_content") == "figure" and q.get("figure_content"):
            item["figure_content"] = q["figure_content"]
        if q.get("additional_content") == "table" and q.get("table_content"):
            item["table_content"] = q["table_content"]
        result.append(item)
    return result


def _filter_for_step4(step2: list[dict], step3: list[dict]) -> list[dict]:
    """
    Merge Step 2 and Step 3 outputs into Step 4 input format:
      - id
      - type
      - choices    (only if type == "multiple_choice")
      - answer_1   = correct_answer from Step 2
      - answer_2   = correct_answer from Step 3
    """
    s3_map = {q["id"]: q for q in step3}
    result: list[dict] = []
    for q in step2:
        qid = q["id"]
        s3 = s3_map.get(qid, {})
        item: dict = {
            "id": qid,
            "type": q["type"],
            "answer_1": q.get("correct_answer", ""),
            "answer_2": s3.get("correct_answer", ""),
        }
        if q.get("type") == "multiple_choice" and q.get("choices"):
            item["choices"] = q["choices"]
        result.append(item)
    return result


def _assemble_final(
    step2: list[dict],
    step4: list[dict],
) -> list[dict]:
    """
    Merge Step 2 (full question data) and Step 4 (final_answer) into the
    API response format. Reassigns every question id with a fresh 7-digit
    random integer.
    """
    s4_map = {q["id"]: q for q in step4}
    final: list[dict] = []

    for q in step2:
        qid = q["id"]
        s4 = s4_map.get(qid, {})

        item: dict = {
            "id": _random_7_digit_id(),
            "topic": q.get("topic", ""),
            "question_text": q.get("question_text", ""),
            "answer": q.get("answer", ""),
            "correct_answer": s4.get("final_answer", ""),
            "additional_content": q.get("additional_content", None),
            "difficulty": q.get("difficulty", ""),
            "type": q.get("type", ""),
        }

        if q.get("type") == "multiple_choice" and q.get("choices"):
            item["choices"] = q["choices"]

        if q.get("additional_content") == "figure":
            item["figure_content"] = q.get("figure_content", "")

        if q.get("additional_content") == "table":
            item["table_content"] = q.get("table_content", "")

        final.append(item)

    return final


def _format_option_line(choices: list[dict]) -> str:
    return " / ".join(f"{c['label']}. {c['text']}" for c in choices)


def _format_question(q: dict) -> str:
    lines = [f"#Question: {q.get('question_text', '')}"]
    choices = q.get("choices")
    if choices:
        lines.append(f"#Option: {_format_option_line(choices)}")
    lines.append(f"#Answer: {q.get('correct_answer', '')}")
    return "\n".join(lines)


def format_exam_text(questions: list[dict]) -> str:
    return "\n".join(_format_question(q) for q in questions)


# ── Main pipeline ─────────────────────────────────────────────────────────────

def run_pipeline(
    num_questions: int,
    topics: str,
    easy: int,
    medium: int,
    hard: int,
    figure: int,
    table: int,
    additional_requirements: str = "",
    client: LLMClient | None = None,
) -> str:
    """
    Execute the full 4-step batch pipeline and return the formatted exam text.

    Args:
        num_questions:           Total number of questions to generate.
        topics:                  Topic string (split by '.' into bullet list).
        easy/medium/hard:        Difficulty distribution counts.
        figure/table:            Count of questions needing figure/table content.
        additional_requirements: Injected into Step 2 and Step 3 prompts.
        client:                  Shared LLMClient (created if not provided).

    Returns:
        Plain text with one "#Question: ... / #Option: ... / #Answer: ..."
        block per question.

    Raises:
        ValueError: If any step fails to produce valid JSON after MAX_RETRIES attempts.
    """
    client = client or LLMClient()
    topic_bullets = _topics_to_bullets(topics)

    # ── Phase 0: derive subject-specific formatting guidance from the topics ───
    domain_guidance = _resolve_domain_guidance(client, topic_bullets)

    # ── Step 1: Skeleton generation ───────────────────────────────────────────
    prompt1 = (
        _read_prompt(_PHASE_1)
        .replace("{total_questions}", str(num_questions))
        .replace("{topics}",  topic_bullets)
        .replace("{domain_guidance}", domain_guidance)
        .replace("{easy}",    str(easy))
        .replace("{medium}",  str(medium))
        .replace("{hard}",    str(hard))
        .replace("{figure}",  str(figure))
        .replace("{table}",   str(table))
    )
    step1 = call_with_retry(client, prompt1, "Step 1", _REQUIRED_FIELDS["Step 1"])

    # Serialise Step 1 output as clean JSON (no fences) for the {matrix} placeholder
    skeleton_clean = json.dumps(step1, ensure_ascii=False, indent=2)

    # ── Step 2: Question generation (with dangling-code guard) ────────────────
    prompt2 = (
        _read_prompt(_PHASE_2)
        .replace("{matrix}", skeleton_clean)
        .replace("{additional_requirements}", additional_requirements)
        .replace("{domain_guidance}", domain_guidance)
    )
    step2 = _generate_step2(client, prompt2)

    # ── Step 3: Explanation generation ────────────────────────────────────────
    step3_input = _filter_for_step3(step2)
    prompt3 = (
        _read_prompt(_PHASE_3)
        .replace("{questions}", json.dumps(step3_input, ensure_ascii=False, indent=2))
        .replace("{additional_requirements}", additional_requirements)
    )
    step3 = call_with_retry(client, prompt3, "Step 3", _REQUIRED_FIELDS["Step 3"])

    # ── Step 4: Verification ──────────────────────────────────────────────────
    step4_input = _filter_for_step4(step2, step3)
    prompt4 = (
        _read_prompt(_PHASE_4)
        .replace("{questions}", json.dumps(step4_input, ensure_ascii=False, indent=2))
    )
    step4 = call_with_retry(client, prompt4, "Step 4", _REQUIRED_FIELDS["Step 4"])

    # ── Assemble & return ─────────────────────────────────────────────────────
    return format_exam_text(_assemble_final(step2, step4))
