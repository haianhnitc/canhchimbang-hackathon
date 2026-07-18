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
│   │       ├── videos.py      # POST /videos/content, /videos/render, /videos/generate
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

The video pipeline is exposed as three endpoints. Use **`/content` + `/render`** when a human
(or frontend) needs to review/edit the generated timeline before the expensive render step;
use **`/generate`** for one-shot, no-review generation (also what the CLI uses internally).

`POST /videos/content` — pipeline Steps 1-2 only (content clarification + timeline planning)

Request body:

```json
{
  "topic": "Đạo hàm",
  "lecture_content": "Đạo hàm của một hàm số tại một điểm là...",
  "duration_minutes": 5,
  "requirement": "..."
}
```

Successful response — `segments` is the editable timeline; tweak `title`/`narration_script`/
`visual_notes` on any entry (or add/remove/reorder entries) before posting it to `/render`:

```json
{
  "status_code": 200,
  "message": "success",
  "title": "Đạo hàm",
  "learning_objectives": ["..."],
  "key_concepts": [{"term": "...", "definition": "..."}],
  "clarified_content": "...",
  "segments": [
    { "index": 1, "title": "...", "narration_script": "...", "visual_notes": "...",
      "planned_duration_seconds": 10.0 }
  ]
}
```

`POST /videos/render` — pipeline Steps 3-4 only (per-segment TTS + self-healing Manim render +
mux, then concat + background music). Takes the (possibly edited) `segments` from `/content`.

Request body:

```json
{
  "title": "Đạo hàm",
  "segments": [
    { "index": 1, "title": "...", "narration_script": "...", "visual_notes": "..." }
  ],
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

`POST /videos/generate` — one-shot convenience: runs `/content` then `/render` back-to-back,
no review step. Same request/response shape as the original combined endpoint:

```json
{
  "topic": "Đạo hàm",
  "lecture_content": "Đạo hàm của một hàm số tại một điểm là...",
  "duration_minutes": 5,
  "requirement": "...",
  "voice": "vi-VN-HoaiMyNeural"
}
```

Response shape is identical to `/videos/render`'s above, plus a `learning_objectives` field.

`POST /lectures/generate` accepts a similar `{"topic": ...}` body but
currently responds with HTTP 501 (written-lecture pipeline not implemented yet).

### Real run example: `/content` → edit → `/render`

Actual request/response pairs from a real run against a live container (topic: "Vòng lặp for
trong Python"), showing the review/edit step in between.

**1. `POST /videos/content`**

```json
{
  "topic": "Vòng lặp for trong Python",
  "lecture_content": "Vòng lặp for dùng để lặp qua các phần tử trong một dãy (list, chuỗi, range). Cú pháp: for i in range(5): print(i). Vòng lặp sẽ chạy 5 lần, mỗi lần biến i nhận giá trị từ 0 đến 4.",
  "duration_minutes": 1,
  "requirement": "Ngắn gọn, dễ hiểu cho người mới bắt đầu."
}
```

Response (17.6s wall time) — `clarified_content` trimmed to its first paragraph here for
readability, `segments` shown in full:

```json
{
  "status_code": 200,
  "message": "success",
  "title": "Vòng lặp for trong Python",
  "learning_objectives": [
    "Hiểu được mục đích và cách hoạt động của vòng lặp for trong Python.",
    "Biết cú pháp cơ bản của vòng lặp for với các dãy như list, chuỗi và range.",
    "Áp dụng vòng lặp for để duyệt qua các phần tử và thực hiện các thao tác lặp lại."
  ],
  "key_concepts": [
    { "term": "Vòng lặp for", "definition": "Một cấu trúc điều khiển dùng để lặp lại một khối lệnh cho mỗi phần tử trong một dãy (sequence)." },
    { "term": "Dãy (sequence)", "definition": "Một tập hợp các phần tử có thứ tự, ví dụ: list, chuỗi (string), hoặc đối tượng range." },
    { "term": "range()", "definition": "Một hàm tích hợp trong Python, tạo ra một dãy số nguyên liên tiếp, thường dùng để điều khiển số lần lặp." },
    { "term": "Biến lặp", "definition": "Biến tạm thời nhận giá trị của từng phần tử trong dãy trong mỗi lần lặp." }
  ],
  "clarified_content": "Vòng lặp for là một công cụ quan trọng trong Python, giúp bạn thực hiện một hành động lặp đi lặp lại nhiều lần một cách tự động. Thay vì phải viết đi viết lại cùng một dòng lệnh, bạn chỉ cần viết một vòng lặp for và nó sẽ tự động chạy qua từng phần tử trong một dãy (sequence) như list, chuỗi ký tự, hoặc một dãy số được tạo bởi hàm range(). [...]",
  "segments": [
    { "index": 1, "title": "Giới thiệu vòng lặp for",
      "narration_script": "Vòng lặp for trong Python giúp bạn tự động lặp lại một hành động cho mỗi phần tử trong một dãy.",
      "visual_notes": "Tiêu đề 'Vòng lặp for' xuất hiện, sau đó một mũi tên xoay vòng minh họa khái niệm lặp.",
      "planned_duration_seconds": 6.0 },
    { "index": 2, "title": "Cú pháp cơ bản",
      "narration_script": "Cú pháp gồm từ khóa 'for', biến lặp, từ khóa 'in', tên dãy, dấu hai chấm và khối lệnh thụt lề.",
      "visual_notes": "Hiển thị dòng code mẫu: 'for i in range(5):' với khối lệnh bên dưới được thụt lề, làm nổi bật từng phần.",
      "planned_duration_seconds": 8.0 },
    { "index": 3, "title": "Ví dụ với range()",
      "narration_script": "Hàm range(5) tạo dãy số từ 0 đến 4, và vòng lặp in ra từng số một.",
      "visual_notes": "Hiển thị range(5) và các số 0,1,2,3,4 lần lượt xuất hiện khi vòng lặp chạy, kèm biến i thay đổi.",
      "planned_duration_seconds": 7.0 },
    { "index": 4, "title": "Duyệt chuỗi và list",
      "narration_script": "Bạn cũng có thể duyệt từng ký tự trong chuỗi hoặc từng phần tử trong list một cách dễ dàng.",
      "visual_notes": "Hiển thị chuỗi 'Python' và các chữ cái P,y,t,h,o,n hiện ra lần lượt; sau đó list [10,20,30] và các số hiện ra.",
      "planned_duration_seconds": 8.0 },
    { "index": 5, "title": "Tổng kết vòng lặp for",
      "narration_script": "Tóm lại, vòng lặp for xử lý tuần tự từng phần tử trong dãy, và nhớ thụt lề chính xác khối lệnh bên trong.",
      "visual_notes": "Tổng kết các ý chính: vòng lặp for, dãy, range, biến lặp, và nhấn mạnh thụt lề.",
      "planned_duration_seconds": 7.0 }
  ]
}
```

**2. Human/frontend edits segment 1** before rendering — e.g. tweaking its narration and visual:

```diff
- "narration_script": "Vòng lặp for trong Python giúp bạn tự động lặp lại một hành động cho mỗi phần tử trong một dãy.",
- "visual_notes": "Tiêu đề 'Vòng lặp for' xuất hiện, sau đó một mũi tên xoay vòng minh họa khái niệm lặp.",
+ "narration_script": "Vòng lặp for là công cụ lặp quan trọng nhất trong Python — hãy cùng tìm hiểu ngay nhé.",
+ "visual_notes": "Hiển thị tiêu đề lớn và một mũi tên cong quay vòng đơn giản bên dưới.",
```

**3. `POST /videos/render`** with the edited `segments` (`title` and the other 4 segments unchanged):

```json
{
  "title": "Vòng lặp for trong Python",
  "segments": [ /* segments 1-5 above, with segment 1 edited as shown */ ],
  "voice": "vi-VN-HoaiMyNeural"
}
```

Response (1m37s wall time — 5 real Manim renders; segment 1 needed 2 self-heal retries, the
rest succeeded first try):

```json
{
  "status_code": 200,
  "message": "success",
  "data": [
    { "index": 1, "title": "Giới thiệu vòng lặp for", "render_attempts": 3,
      "audio_duration_seconds": 5.4, "video_duration_seconds": 5.4,
      "start_time_seconds": 0.0, "end_time_seconds": 5.4 },
    { "index": 2, "title": "Cú pháp cơ bản", "render_attempts": 1,
      "audio_duration_seconds": 7.06, "video_duration_seconds": 9.27,
      "start_time_seconds": 5.4, "end_time_seconds": 14.67 },
    { "index": 3, "title": "Ví dụ với range()", "render_attempts": 1,
      "audio_duration_seconds": 5.93, "video_duration_seconds": 5.93,
      "start_time_seconds": 14.67, "end_time_seconds": 20.59 },
    { "index": 4, "title": "Duyệt chuỗi và list", "render_attempts": 1,
      "audio_duration_seconds": 5.28, "video_duration_seconds": 6.2,
      "start_time_seconds": 20.59, "end_time_seconds": 26.79 },
    { "index": 5, "title": "Tổng kết vòng lặp for", "render_attempts": 1,
      "audio_duration_seconds": 6.72, "video_duration_seconds": 14.87,
      "start_time_seconds": 26.79, "end_time_seconds": 41.66 }
  ],
  "job_id": "98beb7b29c",
  "title": "Vòng lặp for trong Python",
  "output_path": "/app/output/videos/98beb7b29c/final.mp4",
  "total_duration_seconds": 41.66
}
```

(each `data` entry also has the fields shown in the schematic example above —
`narration_script`, `visual_notes`, `planned_duration_seconds`, `manim_scene_path`, `clip_path`
— omitted here for brevity.) The edit to segment 1 is reflected in the final video: pulling a
frame at its timestamp shows the edited title/arrow visual, not the original one.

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

Steps 1-2 and Steps 3-4 are independently callable (`generate_content_and_timeline()` /
`render_video_from_segments()` in [pipeline.py](src/materials/video/pipeline.py)) so a human can
review/edit the timeline in between — see the `/videos/content` + `/videos/render` API split
above. `run_pipeline()` composes both for one-shot use.

```
Step 1 →  Content clarification (JSON object): expand lecture_content into a full,
          detailed lecture — title, learning objectives, key concepts, body text.
Step 2 →  Timeline planning (JSON array): split the clarified content into ordered
          segments, each with a narration_script + visual_notes.
          ── (optional review/edit point: /videos/content returns here) ──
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
