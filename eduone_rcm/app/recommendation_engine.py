from collections import Counter
from typing import Any

from app.cases import RecommendationCase
from app.repository import JsonRepository


MASTERY_THRESHOLD = 0.70
LOW_MASTERY_THRESHOLD = 0.50
REPEATED_ERROR_THRESHOLD = 2


class RecommendationEngine:
    def __init__(
        self,
        repository: JsonRepository,
    ) -> None:
        self.repository = repository

    def determine_case(
        self,
        learner_id: str,
    ) -> dict[str, Any]:
        """
        Xác định recommendation case phù hợp nhất cho học viên.

        Thứ tự ưu tiên:
        1. LP_ONBOARDING_START
        2. PR_POST_REMEDIATION_CHECK
        3. LP_NEXT_CORE_LESSON
        4. PR_PREREQUISITE_GAP
        5. PR_REPEATED_MISCONCEPTION
        6. PR_CURRENT_FIRST_ERROR
        """
        learner = self.repository.find_learner(learner_id)

        if learner is None:
            raise ValueError(
                f"Không tìm thấy learner_id={learner_id}"
            )

        profile = self.repository.find_learner_profile(
            learner_id
        )

        if profile is None:
            raise ValueError(
                f"Không tìm thấy profile của {learner_id}"
            )

        events = self.repository.get_events_by_learner(
            learner_id
        )

        states = self.repository.get_states_by_learner(
            learner_id
        )

        # CASE 1: Học viên chưa có lịch sử học tập
        if not events:
            return {
                "learner_id": learner_id,
                "case_id": (
                    RecommendationCase.LP_ONBOARDING_START
                ),
                "reason_codes": [
                    "NO_LEARNING_HISTORY",
                    "COLD_START_PROFILE_AVAILABLE",
                ],
                "evidence": {
                    "current_lesson_id": learner[
                        "current_lesson_id"
                    ],
                    "initial_diagnostic_score": profile[
                        "initial_diagnostic_score"
                    ],
                    "initial_diagnostic_confidence": profile[
                        "initial_diagnostic_confidence"
                    ],
                    "technical_readiness": profile[
                        "technical_readiness"
                    ],
                    "prior_programming": profile[
                        "prior_programming"
                    ],
                },
            }

        latest_event = events[-1]

        current_competency_id = latest_event.get(
            "competency_id"
        )

        current_state = self._find_state(
            states=states,
            competency_id=current_competency_id,
        )

        # CASE 2: Vừa hoàn thành bài bổ trợ
        if self._is_remediation_completed(latest_event):
            return {
                "learner_id": learner_id,
                "case_id": (
                    RecommendationCase
                    .PR_POST_REMEDIATION_CHECK
                ),
                "reason_codes": [
                    "REMEDIATION_COMPLETED",
                    "NEED_NEW_MASTERY_CHECK",
                ],
                "evidence": {
                    "activity_id": latest_event[
                        "activity_id"
                    ],
                    "competency_id": current_competency_id,
                    "score": latest_event.get("score"),
                },
            }

        # CASE 3: Vừa vượt mastery check hoặc hoàn thành bài
        #
        # Case này phải được kiểm tra trước lỗi cũ.
        # Nếu không, lỗi cũ trong lịch sử có thể khiến hệ thống
        # tiếp tục trả repeated misconception.
        if self._has_passed_current_content(
            event=latest_event,
            state=current_state,
        ):
            return {
                "learner_id": learner_id,
                "case_id": (
                    RecommendationCase.LP_NEXT_CORE_LESSON
                ),
                "reason_codes": [
                    "CURRENT_CONTENT_PASSED",
                    "MASTERY_THRESHOLD_REACHED",
                ],
                "evidence": {
                    "competency_id": current_competency_id,
                    "mastery": current_state["mastery"],
                    "confidence": current_state[
                        "confidence"
                    ],
                    "score": latest_event.get("score"),
                    "event_type": latest_event[
                        "event_type"
                    ],
                },
            }

        repeated_code, repeated_count = (
            self._get_repeated_misconception(
                events=events,
                competency_id=current_competency_id,
            )
        )

        # CASE 4: Lỗi đến từ kiến thức prerequisite
        prerequisite_gap = self._find_prerequisite_gap(
            latest_event=latest_event,
            states=states,
            repeated_code=repeated_code,
            repeated_count=repeated_count,
        )

        if prerequisite_gap is not None:
            reason_codes = [
                "REPEATED_ERROR",
                "LOW_PREREQUISITE_MASTERY",
            ]

            if repeated_code is not None:
                reason_codes.append(repeated_code)

            return {
                "learner_id": learner_id,
                "case_id": (
                    RecommendationCase.PR_PREREQUISITE_GAP
                ),
                "reason_codes": reason_codes,
                "evidence": prerequisite_gap,
            }

        # CASE 5: Lặp cùng misconception
        if (
            repeated_code is not None
            and repeated_count
            >= REPEATED_ERROR_THRESHOLD
        ):
            return {
                "learner_id": learner_id,
                "case_id": (
                    RecommendationCase
                    .PR_REPEATED_MISCONCEPTION
                ),
                "reason_codes": [
                    "REPEATED_MISCONCEPTION",
                    repeated_code,
                ],
                "evidence": {
                    "competency_id": current_competency_id,
                    "misconception_code": repeated_code,
                    "same_error_count": repeated_count,
                },
            }

        # CASE 6: Sai lần đầu
        if latest_event.get("is_correct") is False:
            return {
                "learner_id": learner_id,
                "case_id": (
                    RecommendationCase
                    .PR_CURRENT_FIRST_ERROR
                ),
                "reason_codes": [
                    "FIRST_OBSERVED_ERROR",
                ],
                "evidence": {
                    "competency_id": current_competency_id,
                    "attempt_number": latest_event.get(
                        "attempt_number",
                        1,
                    ),
                    "error_code": latest_event.get(
                        "error_code"
                    ),
                    "misconception_code": latest_event.get(
                        "misconception_code"
                    ),
                },
            }

        # Fallback an toàn khi dữ liệu chưa đủ
        return {
            "learner_id": learner_id,
            "case_id": (
                RecommendationCase.PR_CURRENT_FIRST_ERROR
            ),
            "reason_codes": [
                "INSUFFICIENT_EVIDENCE",
            ],
            "evidence": {
                "latest_event_id": latest_event[
                    "event_id"
                ],
                "event_type": latest_event.get(
                    "event_type"
                ),
                "competency_id": current_competency_id,
            },
        }

    @staticmethod
    def _is_remediation_completed(
        event: dict[str, Any],
    ) -> bool:
        return (
            event.get("event_type")
            == "ACTIVITY_COMPLETED"
            and event.get("metadata", {}).get(
                "is_remediation"
            )
            is True
        )

    @staticmethod
    def _has_passed_current_content(
        event: dict[str, Any],
        state: dict[str, Any] | None,
    ) -> bool:
        if state is None:
            return False

        passed_event_types = {
            "MASTERY_CHECK_COMPLETED",
            "LESSON_COMPLETED",
        }

        return (
            event.get("event_type")
            in passed_event_types
            and event.get("is_correct") is True
            and float(event.get("score", 0))
            >= MASTERY_THRESHOLD
            and float(state.get("mastery", 0))
            >= MASTERY_THRESHOLD
        )

    @staticmethod
    def _get_repeated_misconception(
        events: list[dict[str, Any]],
        competency_id: str | None,
    ) -> tuple[str | None, int]:
        """
        Chỉ đếm lỗi thuộc competency hiện tại.

        Nhờ vậy lỗi từ bài học cũ không ảnh hưởng
        recommendation của nội dung mới.
        """
        misconception_codes = [
            event.get("misconception_code")
            for event in events
            if (
                event.get("competency_id")
                == competency_id
                and event.get("is_correct") is False
                and event.get("misconception_code")
            )
        ]

        if not misconception_codes:
            return None, 0

        code, count = Counter(
            misconception_codes
        ).most_common(1)[0]

        return code, count

    def _find_prerequisite_gap(
        self,
        latest_event: dict[str, Any],
        states: list[dict[str, Any]],
        repeated_code: str | None,
        repeated_count: int,
    ) -> dict[str, Any] | None:
        if repeated_count < REPEATED_ERROR_THRESHOLD:
            return None

        current_competency_id = latest_event.get(
            "competency_id"
        )

        if current_competency_id is None:
            return None

        competency = self.repository.find_competency(
            current_competency_id
        )

        if competency is None:
            return None

        prerequisite_ids = competency.get(
            "prerequisite_ids",
            [],
        )

        prerequisite_gaps = []

        for prerequisite_id in prerequisite_ids:
            state = self._find_state(
                states=states,
                competency_id=prerequisite_id,
            )

            if state is None:
                continue

            mastery = float(
                state.get("mastery", 0)
            )

            if mastery < LOW_MASTERY_THRESHOLD:
                prerequisite_gaps.append(
                    {
                        "competency_id": prerequisite_id,
                        "mastery": mastery,
                        "confidence": float(
                            state.get("confidence", 0)
                        ),
                    }
                )

        if not prerequisite_gaps:
            return None

        # Chọn prerequisite yếu nhất
        weakest_gap = min(
            prerequisite_gaps,
            key=lambda item: item["mastery"],
        )

        return {
            "current_competency_id": (
                current_competency_id
            ),
            "prerequisite_competency_id": (
                weakest_gap["competency_id"]
            ),
            "prerequisite_mastery": (
                weakest_gap["mastery"]
            ),
            "prerequisite_confidence": (
                weakest_gap["confidence"]
            ),
            "misconception_code": repeated_code,
            "same_error_count": repeated_count,
        }

    @staticmethod
    def _find_state(
        states: list[dict[str, Any]],
        competency_id: str | None,
    ) -> dict[str, Any] | None:
        if competency_id is None:
            return None

        return next(
            (
                state
                for state in states
                if state.get("competency_id")
                == competency_id
            ),
            None,
        )