from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse
from starlette.concurrency import run_in_threadpool

from src.materials.video import GenerateVideoRequest, VideoResponse
from src.materials.video.service import generate_video

router = APIRouter(prefix="/videos", tags=["videos"])


@router.post("/generate", response_model=VideoResponse)
async def generate_video_api(request: GenerateVideoRequest) -> JSONResponse:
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
