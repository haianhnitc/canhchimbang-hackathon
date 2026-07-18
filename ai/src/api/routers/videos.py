from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse
from starlette.concurrency import run_in_threadpool

from src.materials.video import (
    GenerateVideoContentRequest,
    GenerateVideoFromSegmentsRequest,
    GenerateVideoRequest,
    VideoContentResponse,
    VideoResponse,
)
from src.materials.video.service import generate_video, generate_video_content, render_video

router = APIRouter(prefix="/videos", tags=["videos"])


@router.post("/content", response_model=VideoContentResponse)
async def generate_video_content_api(request: GenerateVideoContentRequest) -> JSONResponse:
    """Steps 1-2 only: clarify the content and build a timeline. Returns an
    editable segment list — review/edit it, then POST it to /videos/render."""
    result = await run_in_threadpool(generate_video_content, request)
    response = VideoContentResponse(
        status_code=200,
        message="success",
        title=result["title"],
        learning_objectives=result["learning_objectives"],
        key_concepts=result["key_concepts"],
        clarified_content=result["clarified_content"],
        segments=result["segments"],
    )
    return JSONResponse(status_code=200, content=response.model_dump())


@router.post("/render", response_model=VideoResponse)
async def render_video_api(request: GenerateVideoFromSegmentsRequest) -> JSONResponse:
    """Steps 3-4 only: render the given (possibly human-edited) segments —
    from /videos/content — into the final narrated, animated video."""
    result = await run_in_threadpool(render_video, request)
    response = VideoResponse(
        status_code=200,
        message="success",
        job_id=result["job_id"],
        asset=result["asset"],
        metadata={
            "title": result["title"],
            "segments": result["segments"],
            "total_duration_seconds": result["total_duration_seconds"],
        },
    )
    return JSONResponse(status_code=200, content=response.model_dump())


@router.post("/generate", response_model=VideoResponse)
async def generate_video_api(request: GenerateVideoRequest) -> JSONResponse:
    """One-shot convenience: runs /content then /render back-to-back, with
    no review step in between. Prefer /content + /render when a human needs
    to review/edit the timeline first."""
    # generate_video() is a long-running, blocking pipeline (LLM calls, TTS,
    # Manim subprocess renders, ffmpeg, and the final Cloudinary upload). Running
    # it off the event loop thread avoids freezing the server for the duration of
    # a render, and avoids tts.py's asyncio.run() colliding with this route's
    # already-running loop.
    result = await run_in_threadpool(generate_video, request)
    response = VideoResponse(
        status_code=200,
        message="success",
        job_id=result["job_id"],
        asset=result["asset"],
        metadata={
            "title": result["title"],
            "learning_objectives": result["learning_objectives"],
            "segments": result["segments"],
            "total_duration_seconds": result["total_duration_seconds"],
        },
    )
    return JSONResponse(status_code=200, content=response.model_dump())
