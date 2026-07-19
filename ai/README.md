# EDUONE (ai)

An LLM-powered education-material generation platform, built on the DeepSeek
V3 API. Ships with a working exam generator (multi-step, self-verifying
pipeline), a working slide-deck generator (LLM planner + validator +
python-pptx renderer), and a working video-lecture generator (DeepSeek +
edge-tts + Manim, final asset uploaded to Cloudinary).

## Project Structure

```
ai/
├── main.py                    # CLI shim → src.cli.main
├── app.py                     # ASGI shim → src.api.app:app
├── src/
│   ├── config.py              # API keys, model config, generation defaults, mismatch policy
│   ├── core/
│   │   ├── llm_client.py      # DeepSeek API wrapper (stateless, cold-context calls)
│   │   ├── json_utils.py      # Shared JSON-array parsing/retry helpers for any pipeline
│   │   └── storage.py         # Shared Cloudinary uploader (video/slide/image pipelines)
│   ├── materials/             # One subpackage per material type
│   │   ├── exam/
│   │   │   ├── schemas.py     # GenerateExamRequest / ExamResponse
│   │   │   ├── service.py     # generate_exam() — validates + resolves defaults + orchestrates
│   │   │   ├── pipeline.py    # 4-step LLM pipeline (skeleton → questions → explanations → verify)
│   │   │   └── prompts/       # Step prompt templates (*.md)
│   │   ├── slide/
│   │   │   ├── schemas.py     # LessonInput / GenerateSlideRequest / SlidePlan / SlideResponse
│   │   │   ├── service.py     # plan_slide_deck() + render_slide_plan() — one function per endpoint
│   │   │   ├── pipeline.py    # LLM Planner + Validator (with 1 self-repair retry)
│   │   │   ├── manifest.py    # Manifest schema: TemplateManifest / LayoutManifest / PlaceholderSpec
│   │   │   ├── registry.py    # Template Resolver: loads TEMPLATE_REGISTRY from templates/*.manifest.json
│   │   │   ├── introspect.py  # Extracts a .pptx's raw shape/text inventory (no judgment calls)
│   │   │   ├── manifest_writer.py  # LLM auto-authors a TemplateManifest from that inventory + validates it
│   │   │   ├── renderer.py    # python-pptx/XML renderer (clone slides, fill placeholders)
│   │   │   ├── prompts/       # Planner + manifest-writer prompt templates (*.md)
│   │   │   └── templates/     # <id>.pptx + generated <id>.manifest.json pairs
│   │   ├── video/
│   │   │   ├── schemas.py     # GenerateVideoContentRequest/Response, GenerateVideoFromSegmentsRequest,
│   │   │   │                  # TimelineSegment, GenerateVideoRequest / VideoResponse
│   │   │   ├── service.py     # generate_video_content() / render_video() / generate_video()
│   │   │   ├── pipeline.py    # generate_content_and_timeline() + render_video_from_segments()
│   │   │   │                  # (run_pipeline() composes both for one-shot use)
│   │   │   ├── tts.py         # edge-tts narration synthesis (free, no API key), own retry
│   │   │   ├── manim_codegen.py  # LLM writes a Manim scene per segment; self-healing render retry
│   │   │   ├── media_utils.py    # ffmpeg probe/pad/mux/concat/background-music helpers
│   │   │   └── prompts/       # Step prompt templates (*.md)
│   │   └── recommendation/
│   │       ├── schemas.py     # GenerateRecommendationRequest / RecommendationData / RecommendationResponse
│   │       ├── service.py     # generate_recommendation() — one function per endpoint
│   │       ├── pipeline.py    # single LLM call + self-repair retry against the schema
│   │       └── prompts/       # recommendation.md
│   ├── api/
│   │   ├── app.py             # FastAPI() instance, mounts routers + error handlers
│   │   ├── errors.py          # Shared exception handlers (400/422/500/501)
│   │   └── routers/
│   │       ├── exams.py       # POST /exams/generate
│   │       ├── slides.py      # POST /slides/plan (JSON plan) + POST /slides/generate (plan → .pptx)
│   │       ├── videos.py      # POST /videos/content, /videos/render, /videos/generate
│   │       └── recommendations.py  # POST /recommendations/generate
│   └── cli/
│       └── main.py            # argparse subcommands: exam / slide / template / video
└── scripts/test/               # Ad-hoc dev scripts (not part of the package)
```

Adding a new material type (e.g. `worksheet`) means adding
`src/materials/worksheet/{schemas,service,pipeline}.py` +
`src/api/routers/worksheet.py`, without touching any existing material —
`src/core/` (the DeepSeek client, JSON parsing/retry helpers, and Cloudinary
uploader) is the only shared infrastructure every pipeline depends on.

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

# Required for the video pipeline's final upload step (src/core/storage.py) —
# without these, /videos/render and /videos/generate fail at the upload step
# even though rendering itself succeeds.
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_key
CLOUDINARY_API_SECRET=your_secret
```

No separate key is needed for narration audio — the video pipeline uses
`edge-tts` (free Microsoft neural voices, no API key). See `TTS_VOICE`,
`VIDEO_SEGMENT_TARGET_SECONDS`, `MANIM_QUALITY`, `MANIM_RENDER_TIMEOUT_SECONDS`,
`MANIM_CODEGEN_TEMPERATURE`, `VIDEO_OUTPUT_DIR`, `VIDEO_REGEN_LIMIT`,
`BACKGROUND_MUSIC_PATH`, `BACKGROUND_MUSIC_VOLUME`, and the `CLOUDINARY_*`
settings in [src/config.py](src/config.py) for tunables.

## Run with Docker

The service is designed to run as the `examgenerator` container ([Dockerfile](Dockerfile) +
[docker-compose.yml](docker-compose.yml)), listening on port `1234` — this is how `backend`
reaches it (`http://examgenerator:1234`), and how it's meant to be hosted.

Prerequisites:
- A `.env` file with `DEEPSEEK_API_KEY` + the `CLOUDINARY_*` vars above — passed into the
  container via `env_file`.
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

# Generate a slide deck for a lesson (writes slides.pptx by default)
python main.py slide --title "Biến trong Python" --summary "Giới thiệu biến, gán giá trị, kiểu dữ liệu" --num-slides 6

# Register a new slide template: auto-extract its shape structure, have the
# LLM author a TemplateManifest for it, validate, and save templates/<id>.manifest.json
python main.py template --pptx "path/to/new_template.pptx" --template-id my_template

# Generate a narrated, Manim-animated lecture video (uploads to Cloudinary; needs CLOUDINARY_* set)
python main.py video --topic "Đạo hàm" --lecture-content "Đạo hàm của một hàm số tại một điểm là..." --duration-minutes 5

# Run the API
uvicorn app:app --reload
```

## API

### `POST /exams/generate`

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

### `POST /slides/plan`

Steps 1–4 (Request → Template Resolver → LLM Planner → Validator). Request body:

```json
{
  "lesson": {
    "title": "Biến trong Python",
    "summary": "Giới thiệu biến, gán giá trị, và các kiểu dữ liệu cơ bản"
  },
  "num_slides": 6,
  "style_prompt": "Giọng văn thân thiện, dùng ví dụ đời thường",
  "template_id": "lesson_default"
}
```

`lesson.title` doubles as the topic — there's no separate `topic` field.
`num_slides` is enforced: the Validator rejects (and triggers one
self-repair retry against) a plan with the wrong slide count.

Response: a `SlidePlan` JSON body — self-describing (carries its own
`template_id`), so it's a complete, storable/editable input for
`/slides/generate` below.

### `POST /slides/generate`

Steps 5–6 (Renderer → Response). Request body is exactly the `SlidePlan`
JSON returned by `/slides/plan` (optionally hand-edited first).

Response: a `SlideResponse` JSON body. The deck is uploaded to Cloudinary
(`resource_type="raw"`, subfolder `slides`) from a temporary local file
that's removed immediately after the upload completes — the response
carries only `{job_id, asset, metadata}` (Cloudinary URL + metadata), never
local file bytes or a local path.

### Video endpoints

The video pipeline is exposed as three endpoints. Use **`/content` + `/render`** when a human
(or frontend) needs to review/edit the generated timeline before the expensive render step;
use **`/generate`** for one-shot, no-review generation (also what the CLI uses internally).
`/render` and `/generate` both finish by uploading the final `.mp4` to Cloudinary
(`src/core/storage.py`) and deleting the local scratch directory — the response carries only
the resulting `asset` (URL + Cloudinary metadata), never a local file path.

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
mux, then concat + background music + Cloudinary upload). Takes the (possibly edited)
`segments` from `/content`.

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
  "job_id": "a1b2c3d4e5",
  "asset": {
    "provider": "cloudinary", "url": "https://res.cloudinary.com/.../a1b2c3d4e5.mp4",
    "public_id": "eduone/videos/a1b2c3d4e5", "resource_type": "video",
    "bytes": 4823110, "format": "mp4", "duration_seconds": 312.4,
    "width": 854, "height": 480
  },
  "metadata": {
    "title": "Đạo hàm",
    "segments": [ { "index": 1, "title": "...", "narration_script": "...", "visual_notes": "...",
                    "planned_duration_seconds": 12.0, "audio_duration_seconds": 12.3,
                    "video_duration_seconds": 12.3, "start_time_seconds": 0.0, "end_time_seconds": 12.3,
                    "render_attempts": 1, "manim_scene_path": "...", "clip_path": "..." } ],
    "total_duration_seconds": 312.4
  }
}
```

`POST /videos/generate` — one-shot convenience: runs `/content` then `/render` back-to-back,
no review step. Same request body as `/content` above, plus an optional `voice`:

```json
{
  "topic": "Đạo hàm",
  "lecture_content": "Đạo hàm của một hàm số tại một điểm là...",
  "duration_minutes": 5,
  "requirement": "...",
  "voice": "vi-VN-HoaiMyNeural"
}
```

Response shape is identical to `/videos/render`'s above, plus a `learning_objectives` field
inside `metadata`.

### `POST /recommendations/generate`

Analyzes a student's onboarding survey answers — taken once at signup, before the
student has picked any course — and returns a personalized learner profile + study
plan. Request body:

```json
{
  "survey_text": "Q01|Em thuộc nhóm tuổi nào?||15–16\nQ02|Em đang học lớp nào?||Lớp 10\n..."
}
```

`survey_text` is the raw onboarding survey, one answered question per line —
`Q<id>|<question>|<code snippet or empty>|<answer>`, multi-choice answers
`;`-separated (this is the format the frontend's `PreCourseSurvey` component's
`Q01`–`Q20` answers serialize to). There's no `course_name`/course identifier in
the request — this recommendation is a general programming-learning-path
suggestion, not tied to any specific course's name or content.

Successful response:

```json
{
  "status_code": 200,
  "message": "success",
  "data": {
    "learner_profile": "Em là một học sinh lớp 10 đã có nền tảng Python...",
    "weekly_study_hours": 3.5,
    "estimated_completion_weeks": 10,
    "study_plan": [
      { "stage": "Tuần 1-2: Ôn tập và nâng cao kiến thức nền tảng", "duration_weeks": 2,
        "topics": ["Biến, kiểu dữ liệu, nhập/xuất", "..."],
        "goal": "Củng cố kiến thức cơ bản..." }
    ],
    "recommended_projects": ["Trò chơi 'Đoán số' có giao diện Tkinter...", "..."],
    "focus_topics": ["Game", "Công nghệ", "Khoa học"]
  }
}
```

### Error handling

All routers share the handlers in `src/api/errors.py`, each returning
`{"status_code", "message", "data": null}`:

| Exception               | Status |
|-------------------------|--------|
| `RequestValidationError`| 422    |
| `ValueError`             | 400    |
| `NotImplementedError`    | 501    |
| any other `Exception`   | 500    |

### Real run example: `/content` → edit → `/render`

Actual request/response pairs from a real run against a live container (topic: "Vòng lặp for
trong Python"), showing the review/edit step in between. Captured before the Cloudinary-upload
step existed, so the per-segment timing data below is real Manim/TTS output; the `asset` block
in step 3's response is illustrative (shown in the shape it has now, not from that run).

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
rest succeeded first try). Per-segment timing (`metadata.segments`) is real; `asset` is shown
in today's shape (Cloudinary wasn't wired in at capture time):

```json
{
  "status_code": 200,
  "message": "success",
  "job_id": "98beb7b29c",
  "asset": { "provider": "cloudinary", "url": "https://res.cloudinary.com/.../98beb7b29c.mp4", "...": "..." },
  "metadata": {
    "title": "Vòng lặp for trong Python",
    "total_duration_seconds": 41.66,
    "segments": [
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
    ]
  }
}
```

(each `metadata.segments` entry also has `narration_script`, `visual_notes`,
`planned_duration_seconds`, `manim_scene_path`, `clip_path` — omitted here for brevity.) The
edit to segment 1 was confirmed to actually show up in the rendered output (pulled a frame at
its timestamp and saw the edited title/arrow visual, not the original one).

## Exam pipeline flow

The only fully implemented pipeline (`src/materials/exam/pipeline.py`). Each
step calls the LLM once for all questions at once, using a prompt template
from `prompts/*.md`; output is parsed/validated as a JSON array with retry
logic from `src/core/json_utils.py`.

```
Step 1 →  Skeleton generation (JSON: topic, difficulty, question type per question)
Step 2 →  Question generation (question body + a first answer, cold context)
Step 3 →  Explanation generation → derives a second, independent answer
Step 4 →  Verification: compare answer 1 vs answer 2
           ├── Match    → accept question
           └── Mismatch → flag for review / regenerate (see MISMATCH_POLICY in src/config.py)
```

Final output is a flat list of question dicts with freshly assigned 7-digit
IDs (`src/materials/exam/pipeline.py: _assemble_final`).

## Slide pipeline flow

Also fully implemented (`src/materials/slide/`). Split across two endpoints
— `/slides/plan` (steps 1–4, `service.plan_slide_deck()`) and
`/slides/generate` (steps 5–6, `service.render_slide_plan()`) — connected
only by the `SlidePlan` JSON, so a plan can be inspected, cached, or
hand-edited before rendering:

```
(1) Request        FastAPI parses GenerateSlideRequest: LessonInput (title doubles as topic),
                      num_slides, style_prompt, template_id
(2) Template        registry.resolve_template(template_id) → TemplateManifest: every layout's
    Resolver         placeholder keys + max_chars, read from the source .pptx — the "contract"
                      between the LLM and the renderer (schema in manifest.py, data in registry.py)
(3) LLM Planner     pipeline.plan_slides() — sends the lesson + num_slides + style_prompt + the
                      manifest's layout/placeholder catalog to the LLM (structured JSON output
                      only) → SlidePlan: each slide mapped to a layout_id + placeholder content.
                      The LLM never touches the .pptx file; template_id is stamped onto the
                      plan afterwards, not produced by the LLM.
(4) Validator       pipeline.validate_plan() — checks the slide count matches num_slides, every
                      slide's layout_id/placeholder keys exist in the manifest, and no
                      placeholder exceeds max_chars. On failure, the errors are fed back to the
                      LLM for one self-repair retry.
  ── /slides/plan returns the SlidePlan JSON here ──
(5) Renderer        renderer.render_deck() — python-pptx/XML: clones each planned slide from
                      its template source slide (via plan.template_id), finds each placeholder's
                      shape by name (descending into groups), overwrites its text run-by-run to
                      preserve formatting, and grows/shrinks repeatable content (bullets, quiz
                      choices, numbered-step badges) by cloning/deleting paragraphs or sibling shapes.
(6) Response        The finished deck is packed to bytes, uploaded to Cloudinary from a
                      temporary local file (removed immediately after), and {job_id, asset,
                      metadata} is returned as JSON. New templates/layouts can be added in
                      registry.py without touching the LLM planner or renderer.
```

Template manifests are data, not code: `registry.py` loads every
`templates/*.manifest.json` at import time into `TEMPLATE_REGISTRY` — no
Python edit needed to add a template. The `lesson_default` template
(`templates/lesson_default.pptx` + `.manifest.json`) currently defines 6
layouts: `cover`, `section_header`, `content_two_col`, `bullet_steps`,
`quiz_mcq`, `closing`.

## Registering a new template (auto-authored manifest)

`python main.py template --pptx <file> --template-id <id>` runs a 3-step
pipeline to turn an arbitrary `.pptx` into a usable `template_id`, without
anyone hand-inspecting shape names:

```
(1) Introspect   introspect.extract_structure() — walks every slide and lists every
                   text-bearing shape as {slide_index, shape_path, current_text}.
                   Purely mechanical: no judgment about what any shape means.
(2) LLM writes   manifest_writer.generate_manifest() — sends that inventory to the LLM
    the manifest   (prompts/manifest_writer.md), asking it to pick which slides are good
                   layout exemplars, name placeholder keys semantically, size max_chars,
                   and spot repeat-slot groups (e.g. sibling shapes holding "0"/"1"/"2").
(3) Validate     manifest_writer.validate_manifest() — every shape_path/slot name in the
                   LLM's answer is resolved against the real .pptx (reusing
                   renderer.find_shape); on failure the errors go back to the LLM for one
                   self-repair retry, mirroring the SlidePlan validator's pattern.
```

The resulting `TemplateManifest` is saved as
`templates/<template_id>.manifest.json`; `registry.py` picks it up as soon
as the process restarts (or reloads).

## Video lecture pipeline flow

Steps 1-2 and Steps 3-4 are independently callable (`generate_content_and_timeline()` /
`render_video_from_segments()` in [pipeline.py](src/materials/video/pipeline.py)) so a human can
review/edit the timeline in between — see the video endpoints section above. `run_pipeline()`
composes both for one-shot use.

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
          in under the narration (BACKGROUND_MUSIC_VOLUME controls its level).
          The finished mp4 is uploaded to Cloudinary (src/core/storage.py) and the
          local scratch directory (scenes/audio/padded clips/final.mp4) is deleted —
          the response carries only the resulting asset URL + per-segment timestamps.
```

## Recommendation pipeline flow

Unlike exam generation, a study-plan recommendation is a judgment call, not a
verifiable fact — there's nothing to cross-check a second answer against, so
this is a single LLM call (`run_pipeline()` in
[pipeline.py](src/materials/recommendation/pipeline.py)), not a multi-step chain.

```
Step 1 →  The raw survey_text (Q01-Q20 pipe-delimited answers) is injected into
          prompts/recommendation.md, which instructs the model to:
            - read every answer (profile, experience, availability, goals, interests,
              learning style, stated risks, confidence score)
            - independently judge the Q17-Q20 code-diagnostic answers as right/wrong
              rather than trusting self-reported experience alone
            - derive weekly_study_hours from the student's stated time-availability bucket
            - produce a JSON object: learner_profile, weekly_study_hours,
              estimated_completion_weeks, study_plan (ordered stages with
              topics + goal), recommended_projects, focus_topics
Step 2 →  The JSON is validated against RecommendationData (schemas.py). On a
          schema mismatch, the validation error is fed back to the model for one
          self-repair retry (RECOMMENDATION_REGEN_LIMIT in config.py), mirroring
          the slide pipeline's validator-retry pattern — no second opinion/verification
          step, since there's no second ground truth to compare against.
```
