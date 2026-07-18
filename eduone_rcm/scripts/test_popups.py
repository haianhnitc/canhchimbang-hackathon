import json

from app.recommendation_service import (
    RecommendationService,
)
from app.repository import JsonRepository


def main() -> None:
    repository = JsonRepository()
    service = RecommendationService(repository)

    learner_ids = [
        "S001",
        "S002",
        "S003",
        "S004",
        "S005",
        "S006",
    ]

    print("=== FE POPUP CONTRACT TEST ===")

    for learner_id in learner_ids:
        result = service.recommend(
            learner_id=learner_id,
            save=False,
        )

        output = {
            "learner_id": result[
                "learner_id"
            ],
            "case_id": result[
                "case_id"
            ],
            "popup": result[
                "popup"
            ],
        }

        print()
        print(
            json.dumps(
                output,
                ensure_ascii=False,
                indent=2,
            )
        )


if __name__ == "__main__":
    main()