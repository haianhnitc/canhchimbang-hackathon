import json

from app.recommendation_service import (
    RecommendationService,
)
from app.repository import JsonRepository


def main() -> None:
    repository = JsonRepository()
    service = RecommendationService(repository)

    print("=== CREATE RECOMMENDATION ===")

    recommendation = service.recommend(
        learner_id="S006",
        save=False,
    )

    recommendation_id = recommendation[
        "recommendation_id"
    ]

    print(
        json.dumps(
            recommendation,
            ensure_ascii=False,
            indent=2,
        )
    )

    print("\n=== UPDATE STATUS: ACCEPTED ===")

    accepted = service.update_status(
        recommendation_id=recommendation_id,
        status="ACCEPTED",
    )

    print(
        json.dumps(
            accepted,
            ensure_ascii=False,
            indent=2,
        )
    )

    print("\n=== UPDATE STATUS: COMPLETED ===")

    completed = service.update_status(
        recommendation_id=recommendation_id,
        status="COMPLETED",
    )

    print(
        json.dumps(
            completed,
            ensure_ascii=False,
            indent=2,
        )
    )

    print("\n=== LEARNER HISTORY ===")

    history = service.get_learner_recommendations(
        learner_id="S006"
    )

    print(
        json.dumps(
            history,
            ensure_ascii=False,
            indent=2,
        )
    )


if __name__ == "__main__":
    main()