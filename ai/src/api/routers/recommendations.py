from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse

from src.materials.recommendation import GenerateRecommendationRequest, RecommendationResponse
from src.materials.recommendation.service import generate_recommendation

router = APIRouter(prefix="/recommendations", tags=["recommendations"])


@router.post("/generate", response_model=RecommendationResponse)
async def generate_recommendation_api(request: GenerateRecommendationRequest) -> JSONResponse:
    data = generate_recommendation(request)
    response = RecommendationResponse(status_code=200, message="success", data=data)
    return JSONResponse(status_code=200, content=response.model_dump())
