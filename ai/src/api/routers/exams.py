from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse

from src.materials.exam import ExamResponse, GenerateExamRequest
from src.materials.exam.service import generate_exam

router = APIRouter(prefix="/exams", tags=["exams"])


@router.post("/generate", response_model=ExamResponse)
async def generate_exam_api(request: GenerateExamRequest) -> JSONResponse:
    questions = generate_exam(request)
    response = ExamResponse(status_code=200, message="success", data=questions)
    return JSONResponse(status_code=200, content=response.model_dump())
