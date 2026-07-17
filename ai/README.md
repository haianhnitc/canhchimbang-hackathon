# EDUONE

An LLM-powered education-material generation platform. Ships with a working
exam generator (DeepSeek V3, multi-step self-verification) and scaffolding for
video and lecture generation pipelines.

## Project Structure

```
EDUONE-prototype/
├── main.py                    # CLI shim → eduone.cli.main
├── app.py                     # ASGI shim → eduone.api.app:app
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
│   │   ├── video/             # Scaffold only — schemas.py + service.py (raises NotImplementedError)
│   │   └── lecture/           # Scaffold only — schemas.py + service.py (raises NotImplementedError)
│   ├── api/
│   │   ├── app.py             # FastAPI() instance, mounts routers + error handlers
│   │   ├── errors.py          # Shared exception handlers (400/422/500/501)
│   │   └── routers/
│   │       ├── exams.py       # POST /exams/generate
│   │       ├── videos.py      # POST /videos/generate    (501 until implemented)
│   │       └── lectures.py    # POST /lectures/generate   (501 until implemented)
│   └── cli/
│       └── main.py            # argparse subcommands: exam / video / lecture
└── scripts/test/             # Ad-hoc dev scripts (not part of the package)
```

Adding a new material type (e.g. `slides`) means adding
`eduone/materials/slides/{schemas,service,pipeline}.py` +
`eduone/api/routers/slides.py`, without touching any existing material —
`eduone/core/` (the DeepSeek client + JSON parsing/retry helpers) is the only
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

# Video / lecture generation (not implemented yet)
python main.py video --topic "Linear Algebra"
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

`POST /videos/generate` and `POST /lectures/generate` accept a similar
`{"topic": ...}` body but currently respond with HTTP 501 (pipeline not
implemented yet).

## Exam pipeline flow

```
Step 1 →  Skeleton generation (JSON: topic, difficulty, question types per question)
Step 2 →  Question generation (question body + a first answer, cold context)
Step 3 →  Explanation generation → derives a second, independent answer
Step 4 →  Verification: compare answer 1 vs answer 2
           ├── Match    → accept question
           └── Mismatch → flag for review / regenerate (see MISMATCH_POLICY in eduone/config.py)
```
