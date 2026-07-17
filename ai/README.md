# EDUONE

An LLM-powered education-material generation platform. Ships with a working
exam generator (DeepSeek V3, multi-step self-verification), a working video
lecture generator (DeepSeek + edge-tts + Manim), and scaffolding for a
written-lecture generation pipeline.

## Project Structure

```
EDUONE-prototype/
├── main.py                    # CLI shim → src.cli.main
├── app.py                     # ASGI shim → src.api.app:app
├── artifacts/                 # Static assets bundled with the service (e.g. background music)
├── src/
│   ├── config.py              # API keys, model config, generation settings
│   ├── core/
│   │   ├── llm_client.py      # DeepSeek API wrapper (stateless, cold-context calls)
│   │   └── json_utils.py      # Shared JSON-array parsing/retry helpers for any pipeline
│   ├── materials/             # One subpackage per material type
│   │   ├── exam/
│   │   │   ├── schemas.py     # GenerateExamRequest / ExamResponse
│   │   │   ├── service.py     # generate_exam() — validates + orchestrates
│   │   │   ├── pipeline.py    # 4-step LLM pipeline (skeleton → questions → explanations → verify)
│   │   │   └── prompts/       # Step prompt templates (*.md)
│   │   ├── video/
│   │   │   ├── schemas.py     # GenerateVideoRequest / VideoResponse
│   │   │   ├── service.py     # generate_video() — validates + orchestrates
│   │   │   ├── pipeline.py    # content clarification → timeline → per-segment TTS+render+mux → concat
│   │   │   ├── tts.py         # edge-tts narration synthesis (free, no API key)
│   │   │   ├── manim_codegen.py  # LLM writes a Manim scene per segment; self-healing render retry
│   │   │   ├── media_utils.py    # ffmpeg probe/pad/mux/concat/background-music helpers
│   │   │   └── prompts/       # Step prompt templates (*.md)
│   │   └── lecture/           # Scaffold only — schemas.py + service.py (raises NotImplementedError)
│   ├── api/
│   │   ├── app.py             # FastAPI() instance, mounts routers + error handlers
│   │   ├── errors.py          # Shared exception handlers (400/422/500/501)
│   │   └── routers/
│   │       ├── exams.py       # POST /exams/generate
│   │       ├── videos.py      # POST /videos/generate
│   │       └── lectures.py    # POST /lectures/generate   (501 until implemented)
│   └── cli/
│       └── main.py            # argparse subcommands: exam / video / lecture
└── scripts/test/             # Ad-hoc dev scripts (not part of the package)
```

Adding a new material type (e.g. `slides`) means adding
`src/materials/slides/{schemas,service,pipeline}.py` +
`src/api/routers/slides.py`, without touching any existing material —
`src/core/` (the DeepSeek client + JSON parsing/retry helpers) is the only
shared infrastructure every pipeline depends on.

## Setup

```bash
pip install -r requirements.txt
```

The video pipeline additionally needs Manim's system dependencies (Cairo/Pango
for text rendering, a LaTeX toolchain for math formulas) and `ffmpeg` on PATH.
See [Dockerfile](Dockerfile) for the exact apt packages, or on Ubuntu/Debian:

```bash
sudo apt-get install build-essential pkg-config libcairo2-dev libpango1.0-dev \
    libglib2.0-dev libffi-dev ffmpeg texlive texlive-latex-extra \
    texlive-fonts-extra texlive-science tipa dvisvgm
```

Create a `.env` file:
```
DEEPSEEK_API_KEY=your_key_here
```

No separate key is needed for narration audio — the video pipeline uses
`edge-tts` (free Microsoft neural voices, no API key). See `TTS_VOICE`,
`VIDEO_SEGMENT_TARGET_SECONDS`, `MANIM_QUALITY`, `MANIM_RENDER_TIMEOUT_SECONDS`,
`MANIM_CODEGEN_TEMPERATURE`, `VIDEO_OUTPUT_DIR`, `VIDEO_REGEN_LIMIT`,
`BACKGROUND_MUSIC_PATH`, `BACKGROUND_MUSIC_VOLUME` in
[src/config.py](src/config.py) for tunables.

## Run with Docker

The service is designed to run as the `examgenerator` container ([Dockerfile](Dockerfile) +
[docker-compose.yml](docker-compose.yml)), listening on port `1234` — this is how `backend`
reaches it (`http://examgenerator:1234`), and how it's meant to be hosted.

Prerequisites:
- A `.env` file with `DEEPSEEK_API_KEY` (same as above) — passed into the container via `env_file`.
- An external Docker network named `proxy` (the same network `backend` joins to reach this service):
  ```bash
  docker network create proxy   # only if it doesn't already exist
  ```

Build and run:

```bash
docker compose up --build
```

This bakes in Manim's system deps (Cairo/Pango/ffmpeg/LaTeX toolchain — see Dockerfile) so no
local `apt-get install` is needed, and joins the `proxy` network automatically.

Note: [docker-compose.yml](docker-compose.yml) as checked in bind-mounts the repo (`.:/app`,
plus an anonymous volume over `.venv`) and sets `WATCHFILES_FORCE_POLLING=true` — that's a
local-dev convenience (live code changes without rebuilding), not a deployable artifact. For
hosting on actual cloud infra, build the image standalone instead and run it without those
bind mounts:

```bash
docker build -t exam-generator:latest .
docker run -p 1234:1234 --env-file .env exam-generator:latest
```

## Usage

```bash
# Generate a full exam
python main.py exam

# With custom config
python main.py exam --topic "Linear Algebra" --num-questions 5 --output exam.json

# Generate a narrated, Manim-animated lecture video
python main.py video --topic "Đạo hàm" --lecture-content "Đạo hàm của một hàm số tại một điểm là..." --duration-minutes 5
python main.py video --topic "Đạo hàm" --lecture-content-file lecture.txt --duration-minutes 8 --output manifest.json

# Lecture (written notes) generation — not implemented yet
python main.py lecture --topic "Linear Algebra"

# Run the API
uvicorn app:app --reload
```

## API

`POST /exams/generate`

Request body:

```json
{
  "topic": "Linear Algebra",
  "num_questions": 5,
  "easy": 1,
  "medium": 3,
  "hard": 1,
  "figure": 1,
  "table": 0,
  "requirement": "..."
}
```

Successful response:

```json
{
  "status_code": 200,
  "message": "success",
  "data": []
}
```

`POST /videos/generate`

Request body:

```json
{
  "topic": "Đạo hàm",
  "lecture_content": "Đạo hàm của một hàm số tại một điểm là...",
  "duration_minutes": 5,
  "requirement": "...",
  "voice": "vi-VN-HoaiMyNeural"
}
```

Successful response:

```json
{
  "status_code": 200,
  "message": "success",
  "data": [ { "index": 1, "title": "...", "narration_script": "...", "visual_notes": "...",
              "planned_duration_seconds": 12.0, "audio_duration_seconds": 12.3,
              "video_duration_seconds": 12.3, "start_time_seconds": 0.0, "end_time_seconds": 12.3,
              "render_attempts": 1, "manim_scene_path": "...", "clip_path": "..." } ],
  "job_id": "a1b2c3d4e5",
  "title": "Đạo hàm",
  "output_path": "/app/output/videos/a1b2c3d4e5/final.mp4",
  "total_duration_seconds": 312.4
}
```

`POST /lectures/generate` accepts a similar `{"topic": ...}` body but
currently responds with HTTP 501 (written-lecture pipeline not implemented yet).

## Exam pipeline flow

```
Step 1 →  Skeleton generation (JSON: topic, difficulty, question types per question)
Step 2 →  Question generation (question body + a first answer, cold context)
Step 3 →  Explanation generation → derives a second, independent answer
Step 4 →  Verification: compare answer 1 vs answer 2
           ├── Match    → accept question
           └── Mismatch → flag for review / regenerate (see MISMATCH_POLICY in src/config.py)
```

## Video lecture pipeline flow

```
Step 1 →  Content clarification (JSON object): expand lecture_content into a full,
          detailed lecture — title, learning objectives, key concepts, body text.
Step 2 →  Timeline planning (JSON array): split the clarified content into ordered
          segments, each with a narration_script + visual_notes.
Step 3 →  Per segment:
            a. edge-tts synthesizes narration_script → real audio duration (authoritative;
               the LLM's planned_duration_seconds is only a rough planning estimate).
            b. DeepSeek writes a Manim Scene targeting that duration; rendered via the
               real `manim` CLI in a subprocess.
               ├── Render fails → error fed back to DeepSeek, retried up to
               │                  VIDEO_REGEN_LIMIT times (config.py), then the job fails
               └── Render succeeds → silent video clip for the segment
            c. Video is padded (frozen last frame) to at least the audio's length — the
               video never cuts narration short — then muxed with the narration into one clip.
Step 4 →  All segment clips are concatenated (ffmpeg concat, re-encoded — see
          media_utils.concat_clips) into a single narrated video, then quiet
          looping background music (BACKGROUND_MUSIC_PATH, config.py) is mixed
          in under the narration (BACKGROUND_MUSIC_VOLUME controls its level)
          to produce the final lecture video, with per-segment start/end
          timestamps in the response.
```
