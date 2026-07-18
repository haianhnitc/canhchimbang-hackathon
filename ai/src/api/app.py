from __future__ import annotations

from fastapi import FastAPI

from .errors import register_error_handlers
from .routers import exams, recommendations, slides, videos

app = FastAPI(title="EDUONE Material Generator API", version="1.0.0")

register_error_handlers(app)

app.include_router(exams.router)
app.include_router(videos.router)
app.include_router(slides.router)
app.include_router(recommendations.router)
