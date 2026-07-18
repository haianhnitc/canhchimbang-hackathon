import json
from pathlib import Path
from typing import Any

from app.config import SAMPLE_DATA_DIR


class JsonRepository:
    def __init__(self, data_dir: Path = SAMPLE_DATA_DIR) -> None:
        self.data_dir = data_dir

    def load(self, filename: str) -> Any:
        path = self.data_dir / filename

        if not path.exists():
            raise FileNotFoundError(
                f"Không tìm thấy file dữ liệu: {path}"
            )

        try:
            with path.open("r", encoding="utf-8") as file:
                return json.load(file)
        except json.JSONDecodeError as exc:
            raise ValueError(
                f"File JSON không hợp lệ: {path}. "
                f"Dòng {exc.lineno}, cột {exc.colno}"
            ) from exc

    def save(self, filename: str, data: Any) -> None:
        path = self.data_dir / filename

        with path.open("w", encoding="utf-8") as file:
            json.dump(
                data,
                file,
                ensure_ascii=False,
                indent=2,
            )

    def get_learners(self) -> list[dict[str, Any]]:
        return self.load("learners.json")

    def get_learner_profiles(self) -> list[dict[str, Any]]:
        return self.load("learner_profiles.json")

    def get_onboarding_responses(self) -> list[dict[str, Any]]:
        return self.load("onboarding_responses.json")

    def get_competencies(self) -> list[dict[str, Any]]:
        return self.load("competencies.json")

    def get_activities(self) -> list[dict[str, Any]]:
        return self.load("activities.json")

    def get_learning_events(self) -> list[dict[str, Any]]:
        return self.load("learning_events.json")

    def get_competency_states(self) -> list[dict[str, Any]]:
        return self.load("learner_competency_states.json")

    def get_recommendations(self) -> list[dict[str, Any]]:
        return self.load("recommendations.json")

    def find_learner(
        self,
        learner_id: str,
    ) -> dict[str, Any] | None:
        return next(
            (
                learner
                for learner in self.get_learners()
                if learner["learner_id"] == learner_id
            ),
            None,
        )

    def find_learner_profile(
        self,
        learner_id: str,
    ) -> dict[str, Any] | None:
        return next(
            (
                profile
                for profile in self.get_learner_profiles()
                if profile["learner_id"] == learner_id
            ),
            None,
        )

    def get_events_by_learner(
        self,
        learner_id: str,
    ) -> list[dict[str, Any]]:
        events = [
            event
            for event in self.get_learning_events()
            if event["learner_id"] == learner_id
        ]

        return sorted(
            events,
            key=lambda event: event["timestamp"],
        )

    def get_states_by_learner(
        self,
        learner_id: str,
    ) -> list[dict[str, Any]]:
        return [
            state
            for state in self.get_competency_states()
            if state["learner_id"] == learner_id
        ]

    def find_competency_state(
        self,
        learner_id: str,
        competency_id: str,
    ) -> dict[str, Any] | None:
        return next(
            (
                state
                for state in self.get_competency_states()
                if (
                    state["learner_id"] == learner_id
                    and state["competency_id"] == competency_id
                )
            ),
            None,
        )
    
    def get_course_catalog(self) -> list[dict[str, Any]]:
        return self.load("course_catalog.json")

    def find_competency(
        self,
        competency_id: str,
    ) -> dict[str, Any] | None:
        return next(
            (
                competency
                for competency in self.get_competencies()
                if competency["competency_id"] == competency_id
            ),
            None,
        )

    def find_lesson(
        self,
        lesson_id: str,
    ) -> dict[str, Any] | None:
        return next(
            (
                lesson
                for lesson in self.get_course_catalog()
                if lesson["lesson_id"] == lesson_id
            ),
            None,
        )
    
    def get_course_catalog(self) -> list[dict[str, Any]]:
        return self.load("course_catalog.json")
    
    def append_learning_event(
        self,
        event: dict[str, Any],
    ) -> dict[str, Any]:
        events = self.get_learning_events()
        events.append(event)

        self.save(
            "learning_events.json",
            events,
        )

        return event