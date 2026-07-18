"""
service.py (recommendation)
────────────────────────────
Thin orchestration layer: delegates to run_pipeline().
"""

from __future__ import annotations

from src.core import LLMClient

from .pipeline import run_pipeline
from .schemas import GenerateRecommendationRequest, RecommendationData


def generate_recommendation(request: GenerateRecommendationRequest) -> RecommendationData:
    """
    Analyze the onboarding survey answers and return a personalized
    learner profile + study plan.
    """
    client = LLMClient()
    return run_pipeline(
        survey_text=request.survey_text,
        client=client,
    )
