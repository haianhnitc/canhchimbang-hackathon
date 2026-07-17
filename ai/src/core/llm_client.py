"""
llm_client.py
─────────────
Thin wrapper around the DeepSeek API (OpenAI-compatible).
Each call() is intentionally STATELESS — no shared message history —
so that answer generation steps get a truly cold context.
"""

from __future__ import annotations

import json
import re
from typing import Any

from openai import OpenAI

from src import config


# Field names DeepSeek sometimes uses instead of our canonical names
_FIELD_ALIASES: dict[str, str] = {
    "final_explanation": "chain_of_thought",
    "explanation":       "chain_of_thought",
    "reasoning":         "chain_of_thought",
    "solution":          "chain_of_thought",
    "correct_answer":    "answer",
    "final_answer":      "answer",
}


class LLMClient:
    """Stateless DeepSeek V3 client."""

    def __init__(self) -> None:
        if not config.DEEPSEEK_API_KEY:
            raise ValueError(
                "DEEPSEEK_API_KEY is not set. "
                "Add it to your .env file or environment."
            )
        self._client = OpenAI(
            api_key=config.DEEPSEEK_API_KEY,
            base_url=config.DEEPSEEK_BASE_URL,
        )

    # ── Core call ─────────────────────────────────────────────────────────────

    def call(
        self,
        system_prompt: str,
        user_prompt: str,
        temperature: float = config.DEFAULT_TEMPERATURE,
        max_tokens: int = config.MAX_TOKENS,
    ) -> str:
        """Single-turn, cold-context call. Returns the raw assistant text."""
        response = self._client.chat.completions.create(
            model=config.DEEPSEEK_MODEL,
            temperature=temperature,
            max_tokens=max_tokens,
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user",   "content": user_prompt},
            ],
        )
        return response.choices[0].message.content.strip()

    # ── JSON helper ───────────────────────────────────────────────────────────

    def call_json(
        self,
        system_prompt: str,
        user_prompt: str,
        temperature: float = config.DEFAULT_TEMPERATURE,
        max_tokens: int = config.MAX_TOKENS,
    ) -> dict[str, Any]:
        """Call the model and return a parsed JSON dict."""
        raw = self.call(
            system_prompt=(
                system_prompt
                + "\n\nRespond ONLY with valid JSON. No preamble, no markdown fences."
            ),
            user_prompt=user_prompt,
            temperature=temperature,
            max_tokens=max_tokens,
        )
        return self._parse_json(raw)

    # ── Private ───────────────────────────────────────────────────────────────

    @staticmethod
    def _normalise_keys(d: dict[str, Any]) -> dict[str, Any]:
        """Rename any aliased keys to their canonical names."""
        for alias, canonical in _FIELD_ALIASES.items():
            if alias in d and canonical not in d:
                d[canonical] = d.pop(alias)
        return d

    @staticmethod
    def _parse_json(text: str) -> dict[str, Any]:
        # Strip ```json ... ``` fences if present
        cleaned = re.sub(r"^```(?:json)?\s*", "", text.strip())
        cleaned = re.sub(r"\s*```$", "", cleaned)

        # ── Attempt 1: clean parse ────────────────────────────────────────────
        try:
            return LLMClient._normalise_keys(json.loads(cleaned))
        except json.JSONDecodeError:
            pass

        # ── Attempt 2: truncation recovery ───────────────────────────────────
        # DeepSeek sometimes cuts off mid-string inside chain_of_thought when
        # the explanation is very long and hits the token limit.
        # Walk backwards until we can close the JSON object cleanly.
        recovered = LLMClient._recover_truncated_json(cleaned)
        if recovered is not None:
            return LLMClient._normalise_keys(recovered)

        # ── Give up ───────────────────────────────────────────────────────────
        raise ValueError(
            f"LLM did not return valid JSON.\nRaw response:\n{text}"
        )

    @staticmethod
    def _recover_truncated_json(text: str) -> dict[str, Any] | None:
        """
        Best-effort recovery for a JSON object truncated mid-string.
        Tries successively shorter prefixes until the object closes cleanly.
        """
        s = text.strip()
        if not s.startswith("{"):
            return None

        search_back = min(len(s), 3000)  # only scan last 3000 chars

        for trim_at in range(len(s), len(s) - search_back, -1):
            candidate = s[:trim_at].rstrip()
            if not candidate:
                continue

            last_char = candidate[-1]

            # If we appear to be inside an open string, close it
            if last_char not in ('"', '}', ',', ']'):
                candidate += '"'

            # Remove trailing comma before closing brace
            candidate = candidate.rstrip().rstrip(',')

            # Close the object
            candidate += "}"

            try:
                parsed = json.loads(candidate)
                # Tag truncated chain_of_thought so reviewers know it's partial
                if isinstance(parsed, dict):
                    cot = parsed.get("chain_of_thought", "")
                    if cot and not cot.rstrip().endswith((".", "。", "!", "?")):
                        parsed["chain_of_thought"] = cot.rstrip() + " [truncated]"
                return parsed
            except json.JSONDecodeError:
                continue

        return None