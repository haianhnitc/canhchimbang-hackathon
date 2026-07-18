from datetime import datetime, timezone
from uuid import uuid4

from fastapi import FastAPI, HTTPException, Query

from app.recommendation_service import RecommendationService
from app.repository import JsonRepository
from app.schemas import (
    LearningEventRequest,
    StatusUpdateRequest,
)
from app.mastery_service import MasteryService


app = FastAPI(
    title="EduOne Recommendation API",
    description=(
        "Rule-based recommendation API cho khóa học CS101."
    ),
    version="1.0.0",
)

repository = JsonRepository()
recommendation_service = RecommendationService(
    repository
)
mastery_service = MasteryService(repository)

@app.get("/")
def root() -> dict[str, str]:
    return {
        "service": "EduOne Recommendation API",
        "status": "running",
        "docs": "/docs",
    }


@app.get("/health")
def health_check() -> dict[str, str]:
    return {
        "status": "healthy",
    }


@app.get("/learners")
def get_learners() -> list[dict]:
    return repository.get_learners()


@app.get("/learners/{learner_id}")
def get_learner(
    learner_id: str,
) -> dict:
    learner = repository.find_learner(
        learner_id
    )

    if learner is None:
        raise HTTPException(
            status_code=404,
            detail=(
                f"Không tìm thấy learner_id={learner_id}"
            ),
        )

    profile = repository.find_learner_profile(
        learner_id
    )

    states = repository.get_states_by_learner(
        learner_id
    )

    return {
        "learner": learner,
        "profile": profile,
        "competency_states": states,
    }


@app.get(
    "/learners/{learner_id}/recommendation"
)
def get_recommendation(
    learner_id: str,
    save: bool = Query(
        default=True,
        description=(
            "Có lưu recommendation vào lịch sử hay không"
        ),
    ),
) -> dict:
    try:
        return recommendation_service.recommend(
            learner_id=learner_id,
            save=save,
        )
    except ValueError as exc:
        raise HTTPException(
            status_code=404,
            detail=str(exc),
        ) from exc


@app.get(
    "/learners/{learner_id}/recommendations"
)
def get_recommendation_history(
    learner_id: str,
) -> list[dict]:
    learner = repository.find_learner(
        learner_id
    )

    if learner is None:
        raise HTTPException(
            status_code=404,
            detail=(
                f"Không tìm thấy learner_id={learner_id}"
            ),
        )

    return (
        recommendation_service
        .get_learner_recommendations(
            learner_id
        )
    )


@app.patch(
    "/recommendations/{recommendation_id}/status"
)
def update_recommendation_status(
    recommendation_id: str,
    request: StatusUpdateRequest,
) -> dict:
    try:
        return recommendation_service.update_status(
            recommendation_id=recommendation_id,
            status=request.status,
        )
    except ValueError as exc:
        raise HTTPException(
            status_code=404,
            detail=str(exc),
        ) from exc


@app.post(
    "/events",
    status_code=201,
)
def create_learning_event(
    request: LearningEventRequest,
) -> dict:
    learner = repository.find_learner(
        request.learner_id
    )

    if learner is None:
        raise HTTPException(
            status_code=404,
            detail=(
                "Không tìm thấy learner_id="
                f"{request.learner_id}"
            ),
        )

    event = {
        "event_id": (
            f"EVT_{uuid4().hex[:12]}"
        ),
        "learner_id": request.learner_id,
        "event_type": request.event_type,
        "activity_id": request.activity_id,
        "competency_id": request.competency_id,
        "is_correct": request.is_correct,
        "score": request.score,
        "attempt_number": (
            request.attempt_number
        ),
        "hint_used": request.hint_used,
        "error_code": request.error_code,
        "misconception_code": (
            request.misconception_code
        ),
        "timestamp": datetime.now(
            timezone.utc
        ).isoformat(),
    }

    repository.append_learning_event(event)

    mastery_update = (
        mastery_service.update_from_event(event)
    )

    return {
        "event": event,
        "mastery_update": mastery_update,
    }