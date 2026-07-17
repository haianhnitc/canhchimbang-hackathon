"""
app.py
──────
Thin ASGI shim so `uvicorn app:app` keeps working from the repo root.
See src/api/app.py for the actual FastAPI app, routers, and error handlers.
"""

from src.api.app import app

__all__ = ["app"]
