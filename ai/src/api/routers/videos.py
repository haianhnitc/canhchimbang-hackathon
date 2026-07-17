from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse

from src.materials.video import GenerateVideoRequest, VideoResponse
from src.materials.video.service import generate_video

router = APIRouter(prefix="/videos", tags=["videos"])


@router.post("/generate", response_model=VideoResponse)
async def generate_video_api(request: GenerateVideoRequest) -> JSONResponse:
    segments = generate_video(request)
    response = VideoResponse(status_code=200, message="success", data=segments)
    return JSONResponse(status_code=200, content=response.model_dump())
