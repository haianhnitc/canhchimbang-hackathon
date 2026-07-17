from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse

from src.materials.lecture import GenerateLectureRequest, LectureResponse
from src.materials.lecture.service import generate_lecture

router = APIRouter(prefix="/lectures", tags=["lectures"])


@router.post("/generate", response_model=LectureResponse)
async def generate_lecture_api(request: GenerateLectureRequest) -> JSONResponse:
    sections = generate_lecture(request)
    response = LectureResponse(status_code=200, message="success", data=sections)
    return JSONResponse(status_code=200, content=response.model_dump())
