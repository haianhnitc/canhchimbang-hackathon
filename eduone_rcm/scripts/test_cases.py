from app.recommendation_engine import (
    RecommendationEngine,
)
from app.repository import JsonRepository


def main() -> None:
    repository = JsonRepository()
    engine = RecommendationEngine(repository)

    learner_ids = [
        "S001",
        "S002",
        "S003",
        "S004",
        "S005",
        "S006",
    ]

    print("=== RECOMMENDATION CASE TEST ===")

    for learner_id in learner_ids:
        result = engine.determine_case(learner_id)

        print(
            f"{learner_id}: "
            f"{result['case_id'].value}"
        )

        print(
            f"  reasons={result['reason_codes']}"
        )

        print(
            f"  evidence={result['evidence']}"
        )


if __name__ == "__main__":
    main()