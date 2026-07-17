"""
materials
─────────
Each subpackage is one education-material type (exam, video, lecture, ...).
By convention every material package exposes:

  schemas.py   Generate<Type>Request / <Type>Response pydantic models
  service.py   generate_<type>(request) -> list[dict]   (validates + orchestrates)
  pipeline.py  run_pipeline(...)                         (LLM steps, uses src.core)
  prompts/     *.md prompt templates used by pipeline.py

Routers in src/api/routers/ and CLI subcommands in src/cli/main.py each
import a single material package's service.generate_<type> function directly —
there is no shared base class to implement, just the file/function convention
above, so a new material type can be added without touching existing ones.
"""
