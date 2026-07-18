"""
manim_codegen.py
─────────────────
Turns one timeline segment (title + narration_script + visual_notes) into a
rendered Manim video clip.

DeepSeek writes the actual Manim Scene code; we render it with the real
`manim` CLI in a subprocess and, on failure, feed the error back to DeepSeek
and retry (up to config.VIDEO_REGEN_LIMIT extra attempts) — the same
self-healing shape as the exam pipeline's call_with_retry, just for Python
code instead of JSON.
"""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

from src import config
from src.core import LLMClient

PROMPTS_DIR = Path(__file__).parent / "prompts"
_PHASE_3 = PROMPTS_DIR / "phase_3_manim_scene.md"

_CODEGEN_SYSTEM_PROMPT = (
    "Bạn CHỈ được trả lời bằng một khối code Python DUY NHẤT, bọc trong "
    "```python ... ```. Không thêm bất kỳ văn bản, giải thích, hay tiêu đề nào khác."
)

_CODE_FENCE_RE = re.compile(r"```(?:python)?\s*(.*?)```", re.DOTALL)


class ManimRenderError(RuntimeError):
    """Raised when `manim render` exits non-zero or produces no output file."""


def _read_prompt() -> str:
    return _PHASE_3.read_text(encoding="utf-8")


def _build_prompt(segment: dict, target_duration: float, scene_class: str) -> str:
    return (
        _read_prompt()
        .replace("{segment_title}", segment["title"])
        .replace("{narration_script}", segment["narration_script"])
        .replace("{visual_notes}", segment.get("visual_notes", ""))
        .replace("{target_duration}", f"{target_duration:.1f}")
        .replace("{scene_class}", scene_class)
    )


def _build_repair_prompt(base_prompt: str, previous_code: str, error_message: str) -> str:
    return (
        base_prompt
        + "\n\n<previous_attempt_error>\n"
        + "Đoạn code bạn viết trước đó khi render bằng Manim đã gặp lỗi sau. Hãy sửa lại "
        + "code để lỗi này không còn xảy ra nữa, đồng thời vẫn tuân thủ toàn bộ constraints "
        + "ở trên.\n\nCode trước đó:\n```python\n"
        + previous_code
        + "\n```\n\nLỗi khi render:\n```\n"
        + error_message[-3000:]
        + "\n```\n</previous_attempt_error>"
    )


def _extract_code(raw: str) -> str:
    match = _CODE_FENCE_RE.search(raw)
    code = match.group(1) if match else raw
    return code.strip()


def render_scene(code: str, scene_class: str, job_dir: Path, index: int, quality: str, timeout: int) -> Path:
    """Write `code` to disk and render it with the real `manim` CLI.

    Raises ManimRenderError (with the captured stderr) on failure so the
    caller can feed it back to the LLM for a repair attempt.
    """
    scene_file = job_dir / "scenes" / f"segment_{index}.py"
    scene_file.parent.mkdir(parents=True, exist_ok=True)
    scene_file.write_text(code, encoding="utf-8")

    media_dir = job_dir / "media"
    output_name = f"segment_{index}.mp4"

    cmd = [
        sys.executable, "-m", "manim", "render",
        "-q", quality,
        "--media_dir", str(media_dir),
        "-o", output_name,
        "--disable_caching",
        str(scene_file), scene_class,
    ]
    try:
        result = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout, cwd=str(job_dir))
    except subprocess.TimeoutExpired as exc:
        raise ManimRenderError(f"Render timed out after {timeout}s") from exc

    if result.returncode != 0:
        raise ManimRenderError((result.stderr or result.stdout)[-4000:])

    matches = list(media_dir.rglob(output_name))
    if not matches:
        raise ManimRenderError(
            f"manim exited 0 but no output file named '{output_name}' was found under {media_dir}"
        )
    return matches[0]


def generate_and_render_scene(
    client: LLMClient,
    segment: dict,
    target_duration: float,
    job_dir: Path,
    index: int,
    quality: str = config.MANIM_QUALITY,
    max_attempts: int = config.VIDEO_REGEN_LIMIT + 1,
    timeout: int = config.MANIM_RENDER_TIMEOUT_SECONDS,
) -> tuple[Path, str, int]:
    """Generate Manim code for `segment` and render it, retrying with the
    render error fed back to the LLM on failure.

    Returns (rendered_video_path, final_code, attempts_used).
    Raises ValueError if every attempt fails.
    """
    scene_class = f"Segment{index}Scene"
    base_prompt = _build_prompt(segment, target_duration, scene_class)

    code: str | None = None
    last_error: str | None = None

    for attempt in range(1, max_attempts + 1):
        user_prompt = (
            base_prompt if last_error is None
            else _build_repair_prompt(base_prompt, code, last_error)
        )
        raw = client.call(
            system_prompt=_CODEGEN_SYSTEM_PROMPT,
            user_prompt=user_prompt,
            temperature=config.MANIM_CODEGEN_TEMPERATURE,
            max_tokens=config.MANIM_MAX_TOKENS,
        )
        code = _extract_code(raw)
        try:
            video_path = render_scene(code, scene_class, job_dir, index, quality, timeout)
            return video_path, code, attempt
        except ManimRenderError as exc:
            last_error = str(exc)

    raise ValueError(
        f"Segment {index} ('{segment.get('title', '')}'): Manim render failed after "
        f"{max_attempts} attempt(s).\nLast error:\n{last_error}"
    )
