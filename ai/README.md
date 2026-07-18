# EDUONE (ai)

An LLM-powered education-material generation platform, built on the DeepSeek
V3 API. Ships with a working exam generator (multi-step, self-verifying
pipeline), a working slide-deck generator (LLM planner + validator +
python-pptx renderer), plus scaffolding for a video generation pipeline.

## Project Structure

```
ai/
├── main.py                    # CLI shim → src.cli.main
├── app.py                     # ASGI shim → src.api.app:app
├── src/
│   ├── config.py              # API keys, model config, generation defaults, mismatch policy
│   ├── core/
│   │   ├── llm_client.py      # DeepSeek API wrapper (stateless, cold-context calls)
│   │   └── json_utils.py      # Shared JSON-array parsing/retry helpers for any pipeline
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
│   │   └── video/             # Scaffold only — schemas.py + service.py (raises NotImplementedError)
│   ├── api/
│   │   ├── app.py             # FastAPI() instance, mounts routers + error handlers
│   │   ├── errors.py          # Shared exception handlers (400/422/500/501)
│   │   └── routers/
│   │       ├── exams.py       # POST /exams/generate
│   │       ├── slides.py      # POST /slides/plan (JSON plan) + POST /slides/generate (plan → .pptx)
│   │       └── videos.py      # POST /videos/generate    (501 until implemented)
│   └── cli/
│       └── main.py            # argparse subcommands: exam / slide / template / video
└── scripts/test/               # Ad-hoc dev scripts (not part of the package)
```

Adding a new material type (e.g. `worksheet`) means adding
`src/materials/worksheet/{schemas,service,pipeline}.py` +
`src/api/routers/worksheet.py`, without touching any existing material —
`src/core/` (the DeepSeek client + JSON parsing/retry helpers) is the only
shared infrastructure every pipeline depends on.

## Setup

```bash
pip install -r requirements.txt
```

Create a `.env` file:
```
DEEPSEEK_API_KEY=your_key_here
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

# Video generation (not implemented yet — exits with an error)
python main.py video --topic "Linear Algebra"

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

Response: a `StreamingResponse` with
`Content-Type: application/vnd.openxmlformats-officedocument.presentationml.presentation`
— the raw `.pptx` bytes, not JSON. A copy of the generated deck is also
written to `ai/artifacts/<template_id>_<8-char-id>.pptx` for server-side
retention (gitignored — not tracked in version control).

### `POST /videos/generate`

Accepts a `{"topic": ...}` body but currently responds with **HTTP 501**
(`NotImplementedError`, "pipeline not implemented yet") — the pipeline logic
does not exist yet, only the request/response schemas and stub service
function.

### Error handling

All routers share the handlers in `src/api/errors.py`, each returning
`{"status_code", "message", "data": null}`:

| Exception               | Status |
|-------------------------|--------|
| `RequestValidationError`| 422    |
| `ValueError`             | 400    |
| `NotImplementedError`    | 501    |
| any other `Exception`   | 500    |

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
(6) Response        The finished deck is packed to bytes, saved to ai/artifacts/, and streamed
                      back via StreamingResponse. New templates/layouts can be added in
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

## Video pipeline (planned)

Not implemented yet — `service.py` simply raises `NotImplementedError`. The
intended shape, per the module docstring, mirrors the exam pipeline's step
structure: script → storyboard → narration → verification.
