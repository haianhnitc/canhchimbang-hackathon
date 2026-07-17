import os
from dotenv import load_dotenv

load_dotenv()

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

# ── Pipeline behaviour ────────────────────────────────────────────────────────
# When Answer 1 ≠ Answer 2, what should the pipeline do?
#   "flag"      → mark question as NEEDS_REVIEW and keep both answers
#   "regenerate"→ re-run Steps 2b+3 up to REGEN_LIMIT times, then flag
#   "auto"      → always trust Answer 2 (explanation-backed)
MISMATCH_POLICY: str = "regenerate"
REGEN_LIMIT: int = 2