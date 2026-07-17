"""
tts.py
──────
Narration synthesis via edge-tts (free Microsoft Edge neural voices, no API
key required). Kept as a thin, swappable wrapper — if a paid engine (OpenAI
TTS, ElevenLabs, ...) is ever needed instead, only this module changes.
"""

from __future__ import annotations

import asyncio
import time
from pathlib import Path

import edge_tts

from src import config

# edge-tts talks to an unofficial Microsoft endpoint over a websocket; it
# occasionally drops the connection with NoAudioReceived for no reason tied
# to the input (confirmed by immediately retrying the exact same call), so a
# transient failure here needs its own retry, same as the JSON/Manim retries
# used elsewhere in this pipeline.
_MAX_ATTEMPTS = 3
_RETRY_BACKOFF_SECONDS = 1.5


def synthesize(text: str, out_path: Path, voice: str | None = None) -> None:
    """Synthesize `text` to an mp3 file at `out_path` using the given voice."""
    out_path.parent.mkdir(parents=True, exist_ok=True)

    async def _run() -> None:
        communicate = edge_tts.Communicate(text, voice or config.TTS_VOICE)
        await communicate.save(str(out_path))

    last_exc: Exception | None = None
    for attempt in range(1, _MAX_ATTEMPTS + 1):
        try:
            asyncio.run(_run())
            return
        except Exception as exc:
            last_exc = exc
            if attempt < _MAX_ATTEMPTS:
                time.sleep(_RETRY_BACKOFF_SECONDS * attempt)

    raise RuntimeError(
        f"edge-tts synthesis failed after {_MAX_ATTEMPTS} attempt(s). Last error: {last_exc}"
    ) from last_exc
