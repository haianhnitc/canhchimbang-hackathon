from datetime import datetime, timezone
from typing import Any
from uuid import uuid4

from app.activity_selector import ActivitySelector
from app.popup_builder import PopupBuilder
from app.recommendation_engine import RecommendationEngine
from app.repository import JsonRepository


VALID_RECOMMENDATION_STATUSES = {
    "SHOWN",
    "ACCEPTED",
    "DISMISSED",
    "COMPLETED",
    "FAILED",
}


class RecommendationService:
    def __init__(
        self,
        repository: JsonRepository,
    ) -> None:
        self.repository = repository
        self.engine = RecommendationEngine(repository)
        self.selector = ActivitySelector(repository)
        self.popup_builder = PopupBuilder()

    def recommend(
        self,
        learner_id: str,
        save: bool = True,
    ) -> dict[str, Any]:
        learner = self.repository.find_learner(
            learner_id
        )

        if learner is None:
            raise ValueError(
                f"Không tìm thấy learner_id={learner_id}"
            )

        case_result = self.engine.determine_case(
            learner_id
        )

        activity = self.selector.select_activity(
            learner_id=learner_id,
            case_result=case_result,
        )

        now = datetime.now(
            timezone.utc
        ).isoformat()

        recommendation = {
            "recommendation_id": (
                f"REC_{uuid4().hex[:10]}"
            ),
            "learner_id": learner_id,
            "case_id": case_result["case_id"].value,
            "reason_codes": case_result[
                "reason_codes"
            ],
            "evidence": case_result["evidence"],
            "recommended_activity": {
                "activity_id": activity[
                    "activity_id"
                ],
                "title": activity["title"],
                "activity_type": activity[
                    "activity_type"
                ],
                "lesson_id": activity["lesson_id"],
                "target_competency_ids": activity[
                    "target_competency_ids"
                ],
                "estimated_minutes": activity[
                    "estimated_minutes"
                ],
                "supported_formats": activity[
                    "supported_formats"
                ],
            },
            "model_version": "RULE_ENGINE_V1",
            "status": "SHOWN",
            "created_at": now,
            "updated_at": now,
        }

        recommendation["popup"] = (
            self.popup_builder.build(
                learner=learner,
                recommendation=recommendation,
            )
        )

        if save:
            self._save_recommendation(
                recommendation
            )

        return recommendation

    def update_status(
        self,
        recommendation_id: str,
        status: str,
    ) -> dict[str, Any]:
        normalized_status = status.upper()

        if (
            normalized_status
            not in VALID_RECOMMENDATION_STATUSES
        ):
            raise ValueError(
                f"Status không hợp lệ: {status}. "
                f"Chỉ chấp nhận: "
                f"{sorted(VALID_RECOMMENDATION_STATUSES)}"
            )

        recommendations = (
            self.repository.get_recommendations()
        )

        recommendation = next(
            (
                item
                for item in recommendations
                if item["recommendation_id"]
                == recommendation_id
            ),
            None,
        )

        if recommendation is None:
            raise ValueError(
                "Không tìm thấy recommendation_id="
                f"{recommendation_id}"
            )

        recommendation["status"] = normalized_status
        recommendation["updated_at"] = datetime.now(
            timezone.utc
        ).isoformat()

        self.repository.save(
            "recommendations.json",
            recommendations,
        )

        return recommendation

    def get_recommendation(
        self,
        recommendation_id: str,
    ) -> dict[str, Any] | None:
        return next(
            (
                item
                for item
                in self.repository.get_recommendations()
                if item["recommendation_id"]
                == recommendation_id
            ),
            None,
        )

    def get_learner_recommendations(
        self,
        learner_id: str,
    ) -> list[dict[str, Any]]:
        recommendations = [
            item
            for item
            in self.repository.get_recommendations()
            if item["learner_id"] == learner_id
        ]

        return sorted(
            recommendations,
            key=lambda item: item["created_at"],
            reverse=True,
        )

    def _save_recommendation(
        self,
        recommendation: dict[str, Any],
    ) -> None:
        recommendations = (
            self.repository.get_recommendations()
        )

        recommendations.append(recommendation)

        self.repository.save(
            "recommendations.json",
            recommendations,
        )