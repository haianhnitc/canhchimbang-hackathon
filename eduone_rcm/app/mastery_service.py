from datetime import datetime, timezone
from typing import Any

from app.repository import JsonRepository


class MasteryService:
    def __init__(
        self,
        repository: JsonRepository,
    ) -> None:
        self.repository = repository

    def update_from_event(
        self,
        event: dict[str, Any],
    ) -> dict[str, Any]:
        learner_id = event["learner_id"]
        competency_id = event["competency_id"]

        states = self.repository.get_competency_states()

        state = next(
            (
                item
                for item in states
                if (
                    item["learner_id"] == learner_id
                    and item["competency_id"]
                    == competency_id
                )
            ),
            None,
        )

        if state is None:
            state = {
                "learner_id": learner_id,
                "competency_id": competency_id,
                "mastery": 0.50,
                "confidence": 0.20,
                "attempt_count": 0,
                "last_misconception_code": None,
                "updated_at": datetime.now(
                    timezone.utc
                ).isoformat(),
            }

            states.append(state)

        old_mastery = float(
            state.get("mastery", 0.50)
        )

        old_confidence = float(
            state.get("confidence", 0.20)
        )

        score = self._resolve_score(event)

        learning_rate = self._get_learning_rate(
            event=event,
            confidence=old_confidence,
        )

        new_mastery = (
            old_mastery
            + learning_rate
            * (score - old_mastery)
        )

        new_confidence = min(
            1.0,
            old_confidence + 0.08,
        )

        state["mastery"] = round(
            max(0.0, min(1.0, new_mastery)),
            4,
        )

        state["confidence"] = round(
            new_confidence,
            4,
        )

        state["attempt_count"] = (
            int(state.get("attempt_count", 0))
            + 1
        )

        if event.get("is_correct") is True:
            state["last_misconception_code"] = None
        else:
            state["last_misconception_code"] = (
                event.get("misconception_code")
            )

        state["updated_at"] = datetime.now(
            timezone.utc
        ).isoformat()

        self.repository.save(
            "learner_competency_states.json",
            states,
        )

        return {
            "learner_id": learner_id,
            "competency_id": competency_id,
            "old_mastery": old_mastery,
            "new_mastery": state["mastery"],
            "old_confidence": old_confidence,
            "new_confidence": state["confidence"],
            "attempt_count": state["attempt_count"],
        }

    @staticmethod
    def _resolve_score(
        event: dict[str, Any],
    ) -> float:
        score = event.get("score")

        if score is not None:
            return max(
                0.0,
                min(1.0, float(score)),
            )

        if event.get("is_correct") is True:
            return 1.0

        if event.get("is_correct") is False:
            return 0.0

        return 0.5

    @staticmethod
    def _get_learning_rate(
        event: dict[str, Any],
        confidence: float,
    ) -> float:
        event_type = event.get("event_type")

        base_rate_by_event = {
            "QUIZ_SUBMITTED": 0.20,
            "CODE_SUBMITTED": 0.30,
            "ACTIVITY_COMPLETED": 0.20,
            "MASTERY_CHECK_COMPLETED": 0.40,
            "LESSON_COMPLETED": 0.25,
        }

        base_rate = base_rate_by_event.get(
            event_type,
            0.15,
        )

        # Confidence thấp thì cho phép bằng chứng mới
        # tác động mạnh hơn.
        confidence_modifier = (
            1.20 if confidence < 0.40 else 1.0
        )

        # Dùng gợi ý thì giảm nhẹ sức nặng bằng chứng.
        hint_modifier = (
            0.85
            if event.get("hint_used") is True
            else 1.0
        )

        return min(
            0.50,
            base_rate
            * confidence_modifier
            * hint_modifier,
        )