"""
json_utils.py
─────────────
Robust JSON-array parsing + retry-with-validation helpers shared by every
material pipeline (exam, video, lecture, ...). Extracted from the original
exam-only pipeline.py so new material types don't have to reimplement LLM
JSON-array recovery.

Robustness guarantees:
  • Strips markdown fences (```json … ```)
  • Unwraps accidentally-nested objects ({"questions": [...]})
  • Validates required fields against a caller-supplied list
  • Retries the LLM call (up to MAX_RETRIES) with a stricter system prompt on failure
"""

from __future__ import annotations

import json
import re

from .llm_client import LLMClient

MAX_RETRIES = 2

JSON_ARRAY_SYSTEM = (
    "Respond ONLY with a valid JSON array. "
    "No preamble, no markdown fences, no extra text. "
    "Start your response with '[' and end with ']'."
)

JSON_ARRAY_RETRY_SYSTEM = (
    "IMPORTANT: Your previous response was not a valid JSON array or was missing required fields. "
    "You MUST respond ONLY with a valid JSON array. "
    "Do NOT include any explanation, markdown fences, or extra text. "
    "Your entire response must start with '[' and end with ']'."
)


def unwrap_to_list(parsed: object, raw: str) -> list[dict]:
    """Convert a parsed JSON value to list[dict], unwrapping object wrappers."""
    if isinstance(parsed, list):
        return parsed
    if isinstance(parsed, dict):
        # e.g. {"questions": [...]} — return the first list value found
        for val in parsed.values():
            if isinstance(val, list):
                return val
        raise ValueError(
            f"LLM returned a JSON object with no list value inside.\n"
            f"Keys found: {list(parsed.keys())}\nRaw: {raw}"
        )
    raise ValueError(
        f"LLM returned {type(parsed).__name__} instead of a JSON array.\nRaw: {raw}"
    )


def extract_array_substring(text: str) -> str | None:
    """
    Scan for the outermost '[' … ']' pair and return that substring.
    If the closing ']' is missing (truncated), returns everything from '[' onward.
    """
    start = text.find("[")
    if start == -1:
        return None
    depth = 0
    for i, ch in enumerate(text[start:], start):
        if ch == "[":
            depth += 1
        elif ch == "]":
            depth -= 1
            if depth == 0:
                return text[start : i + 1]
    # Unclosed — return from '[' to end (truncated)
    return text[start:]


def fix_trailing_commas(text: str) -> str:
    """Remove trailing commas before ']' or '}' (common LLM mistake)."""
    return re.sub(r",\s*([}\]])", r"\1", text)


def recover_truncated_array(text: str) -> list[dict] | None:
    """
    Best-effort recovery when a JSON array has been cut off mid-stream.
    Walks backward, trying to close any open strings/objects/array cleanly.
    Returns the parsed list on success, or None if recovery fails.
    """
    s = text.strip()
    if not s.startswith("["):
        return None

    scan_back = min(len(s), 5000)
    for trim_at in range(len(s), len(s) - scan_back, -1):
        candidate = s[:trim_at].rstrip()
        if not candidate:
            continue

        last_ch = candidate[-1]

        # If we appear to be inside an open string, close it
        if last_ch not in ('"', "}", ",", "]", "["):
            candidate += '"'

        # Remove trailing comma before we start closing
        candidate = candidate.rstrip().rstrip(",")

        # Close any open JSON objects then the array
        open_braces = candidate.count("{") - candidate.count("}")
        candidate += "}" * max(0, open_braces)
        candidate += "]"

        try:
            parsed = json.loads(candidate)
            if isinstance(parsed, list):
                return parsed
        except json.JSONDecodeError:
            continue

    return None


def parse_json_array(text: str) -> list[dict]:
    """
    Robustly parse a JSON array from LLM output using a multi-level recovery
    strategy. Raises ValueError only when all attempts are exhausted.

    Recovery order:
      1. Strip markdown fences, then direct json.loads
      2. Extract the outermost '[…]' substring from the text, then json.loads
      3. Fix trailing commas, then json.loads
      4. Best-effort truncation recovery (close open objects/array)
    """
    # ── Level 1: strip fences + direct parse ─────────────────────────────────
    cleaned = re.sub(r"^```(?:json)?\s*", "", text.strip())
    cleaned = re.sub(r"\s*```$", "", cleaned).strip()

    try:
        return unwrap_to_list(json.loads(cleaned), text)
    except (json.JSONDecodeError, ValueError):
        pass

    # ── Level 2: extract '[…]' substring ─────────────────────────────────────
    substring = extract_array_substring(cleaned)
    if substring and substring != cleaned:
        try:
            return unwrap_to_list(json.loads(substring), text)
        except (json.JSONDecodeError, ValueError):
            pass

    # ── Level 3: fix trailing commas ─────────────────────────────────────────
    fixed = fix_trailing_commas(substring or cleaned)
    try:
        return unwrap_to_list(json.loads(fixed), text)
    except (json.JSONDecodeError, ValueError):
        pass

    # ── Level 4: truncation recovery ─────────────────────────────────────────
    recovered = recover_truncated_array(fixed)
    if recovered is not None:
        return recovered

    raise ValueError(
        f"LLM response could not be parsed as a JSON array after all recovery "
        f"attempts.\nRaw response (first 500 chars):\n{text[:500]}"
    )


def validate_fields(items: list[dict], required: list[str], step_name: str) -> None:
    """
    Validate that every item in the list contains all required fields.
    Raises ValueError describing the first violation found.
    """
    for i, item in enumerate(items):
        if not isinstance(item, dict):
            raise ValueError(
                f"[{step_name}] Item {i} is {type(item).__name__}, expected a JSON object."
            )
        missing = [f for f in required if f not in item]
        if missing:
            raise ValueError(
                f"[{step_name}] Item {i} is missing required field(s): {missing}.\n"
                f"Fields present: {list(item.keys())}"
            )


def call_with_retry(
    client: LLMClient,
    user_prompt: str,
    step_name: str,
    required: list[str],
) -> list[dict]:
    """
    Call the LLM, parse the JSON array, validate required fields.
    Uses a stricter system prompt on each retry attempt.

    Tries MAX_RETRIES + 1 times total before raising.
    """
    last_exc: Exception | None = None

    for attempt in range(MAX_RETRIES + 1):
        system_prompt = JSON_ARRAY_SYSTEM if attempt == 0 else JSON_ARRAY_RETRY_SYSTEM
        try:
            raw = client.call(system_prompt=system_prompt, user_prompt=user_prompt)
            items = parse_json_array(raw)
            validate_fields(items, required, step_name)
            return items
        except ValueError as exc:
            last_exc = exc
            # Continue to next attempt

    raise ValueError(
        f"[{step_name}] Failed after {MAX_RETRIES + 1} attempt(s).\n"
        f"Last error: {last_exc}"
    ) from last_exc
