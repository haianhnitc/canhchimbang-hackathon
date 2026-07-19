import os
from pathlib import Path
from dotenv import load_dotenv

load_dotenv()

# Project root (the `ai/` dir). Bundled asset paths are resolved against it so
# they work regardless of the process's current working directory (a bare
# relative path would otherwise be resolved against ffmpeg's inherited CWD).
_PROJECT_ROOT: Path = Path(__file__).resolve().parents[1]


def _resolve_asset(value: str) -> Path:
    """Resolve a possibly-relative bundled-asset path against the project root."""
    path = Path(value)
    return path if path.is_absolute() else (_PROJECT_ROOT / path)

# ── DeepSeek API ──────────────────────────────────────────────────────────────
DEEPSEEK_API_KEY: str = os.getenv("DEEPSEEK_API_KEY", "")
DEEPSEEK_BASE_URL: str = "https://api.deepseek.com"
DEEPSEEK_MODEL: str = "deepseek-chat"  # DeepSeek V3

# ── Generation defaults ───────────────────────────────────────────────────────
DEFAULT_TEMPERATURE: float = 0.7
SKELETON_TEMPERATURE: float = 0.5   # More deterministic for structure
ANSWER_TEMPERATURE: float = 0.3     # Low temp for answer accuracy
EXPLANATION_TEMPERATURE: float = 0.4

MAX_TOKENS: int = 4096
EXPLANATION_MAX_TOKENS: int = 1024   # Hard cap for explanation step
EXPLANATION_MAX_COT_CHARS: int = 800  # Prompt-level instruction limit for chain_of_thought

# ── Onboarding recommendation pipeline (materials/recommendation) ────────────
RECOMMENDATION_TEMPERATURE: float = 0.6  # some creativity in phrasing/plan, still grounded
RECOMMENDATION_MAX_TOKENS: int = 2048
RECOMMENDATION_REGEN_LIMIT: int = 2  # retries on invalid/incomplete JSON before giving up

# ── Pipeline behaviour ────────────────────────────────────────────────────────
# When Answer 1 ≠ Answer 2, what should the pipeline do?
#   "flag"      → mark question as NEEDS_REVIEW and keep both answers
#   "regenerate"→ re-run Steps 2b+3 up to REGEN_LIMIT times, then flag
#   "auto"      → always trust Answer 2 (explanation-backed)
MISMATCH_POLICY: str = "regenerate"
REGEN_LIMIT: int = 2

# ── Video lecture pipeline (materials/video) ─────────────────────────────────
CONTENT_TEMPERATURE: float = 0.5  # content clarification step (phase 1)

# Target seconds of narration per timeline segment (phase 2). Kept short so
# each segment maps to one focused idea for its Manim scene — long segments
# packed with multiple sub-topics make it hard for a single scene to pace
# its animations across the whole narration without finishing early and
# freezing on a static frame for the remainder, and give the LLM more chances
# to leave stale/overlapping objects on screen. Target is under the 15s user
# ceiling with some buffer, since actual TTS duration (not this) is authoritative.
VIDEO_SEGMENT_TARGET_SECONDS: int = int(os.getenv("VIDEO_SEGMENT_TARGET_SECONDS", "12"))

# Text-to-speech: edge-tts (free, no API key — Microsoft neural voices)
TTS_VOICE: str = os.getenv("TTS_VOICE", "vi-VN-HoaiMyNeural")

# Manim rendering
MANIM_QUALITY: str = os.getenv("MANIM_QUALITY", "l")  # l=480p15, m=720p30, h=1080p60, k=4k
MANIM_RENDER_TIMEOUT_SECONDS: int = int(os.getenv("MANIM_RENDER_TIMEOUT_SECONDS", "180"))
MANIM_CODEGEN_TEMPERATURE: float = 0.3  # lower temp → more syntactically reliable code
MANIM_MAX_TOKENS: int = 4096

# Where rendered videos/audio/scene artifacts get written (one subdir per job)
VIDEO_OUTPUT_DIR: Path = Path(os.getenv("VIDEO_OUTPUT_DIR", "output/videos"))

# Self-healing retries: how many times to ask DeepSeek to fix a Manim scene
# that failed to render before giving up on that segment.
VIDEO_REGEN_LIMIT: int = int(os.getenv("VIDEO_REGEN_LIMIT", "2"))

# Background music mixed under the narration in the final concatenated video.
# Looped/trimmed to match video length and kept quiet so it never competes
# with the narration.
BACKGROUND_MUSIC_PATH: Path = _resolve_asset(
    os.getenv("BACKGROUND_MUSIC_PATH", "artifacts/soundsurfer-podcast-297666.mp3")
)
BACKGROUND_MUSIC_VOLUME: float = float(os.getenv("BACKGROUND_MUSIC_VOLUME", "0.12"))

# ── Cloudinary storage (shared by video/slide/image material pipelines) ──────
# The AI service uploads finished assets straight to Cloudinary and hands the
# backend only the resulting URL + metadata, so the backend never streams or
# buffers the file bytes itself.
CLOUDINARY_CLOUD_NAME: str = os.getenv("CLOUDINARY_CLOUD_NAME", "")
CLOUDINARY_API_KEY: str = os.getenv("CLOUDINARY_API_KEY", "")
CLOUDINARY_API_SECRET: str = os.getenv("CLOUDINARY_API_SECRET", "")
# Base folder; per-type subfolders (videos/slides/images) are appended by callers.
CLOUDINARY_BASE_FOLDER: str = os.getenv("CLOUDINARY_BASE_FOLDER", "eduone")