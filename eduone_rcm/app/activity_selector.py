from typing import Any

from app.cases import RecommendationCase
from app.repository import JsonRepository


class ActivitySelector:
    def __init__(
        self,
        repository: JsonRepository,
    ) -> None:
        self.repository = repository

    def select_activity(
        self,
        learner_id: str,
        case_result: dict[str, Any],
    ) -> dict[str, Any]:
        case_id = case_result["case_id"]
        evidence = case_result["evidence"]

        activities = [
            activity
            for activity in self.repository.get_activities()
            if activity.get("review_status") == "APPROVED"
        ]

        if case_id == RecommendationCase.LP_ONBOARDING_START:
            return self._select_onboarding_activity(
                learner_id=learner_id,
                activities=activities,
            )

        if case_id == RecommendationCase.PR_CURRENT_FIRST_ERROR:
            return self._select_current_activity(
                evidence=evidence,
                activities=activities,
            )

        if (
            case_id
            == RecommendationCase.PR_REPEATED_MISCONCEPTION
        ):
            return self._select_by_misconception(
                evidence=evidence,
                activities=activities,
            )

        if case_id == RecommendationCase.PR_PREREQUISITE_GAP:
            return self._select_prerequisite_activity(
                evidence=evidence,
                activities=activities,
            )

        if (
            case_id
            == RecommendationCase.PR_POST_REMEDIATION_CHECK
        ):
            return self._select_mastery_check(
                evidence=evidence,
                activities=activities,
            )

        if case_id == RecommendationCase.LP_NEXT_CORE_LESSON:
            return self._select_next_core_activity(
                learner_id=learner_id,
                activities=activities,
            )

        raise ValueError(
            f"Không hỗ trợ case_id={case_id}"
        )

    def _select_onboarding_activity(
        self,
        learner_id: str,
        activities: list[dict[str, Any]],
    ) -> dict[str, Any]:
        profile = self.repository.find_learner_profile(
            learner_id
        )

        if profile is None:
            raise ValueError(
                f"Không tìm thấy profile của {learner_id}"
            )

        technical_readiness = profile.get(
            "technical_readiness"
        )

        if technical_readiness != "Đã chạy được":
            return self._find_activity_by_section(
                activities=activities,
                section_id="L01_S04",
            )

        diagnostic_score = float(
            profile.get("initial_diagnostic_score", 0)
        )

        if diagnostic_score <= 0.25:
            return self._find_activity_by_section(
                activities=activities,
                section_id="L01_S05",
            )

        if diagnostic_score <= 0.75:
            return self._find_activity_by_section(
                activities=activities,
                section_id="L02_S03",
            )

        return self._find_activity_by_section(
            activities=activities,
            section_id="L02_S04",
        )
    
    def _select_current_activity(
        self,
        evidence: dict[str, Any],
        activities: list[dict[str, Any]],
    ) -> dict[str, Any]:
        competency_id = evidence["competency_id"]

        preferred_section_by_competency = {
            "C01_THONNY": "L01_S04",
            "C02_PRINT_INPUT": "L01_S07",
            "C03_VARIABLE": "L01_S08",
            "C04_DATA_TYPES": "L01_S11",
            "C05_TYPE_CONVERSION": "L01_S13",
            "C06_OPERATORS": "L01_S15",
            "C07_IF_ELSE": "L02_S04",
            "C08_BOOLEAN_LOGIC": "L02_S06",
            "C09_WHILE": "L02_S10",
            "C10_LIST": "L03_S03",
            "C11_FOR": "L03_S06",
            "C12_AGGREGATION": "L03_S07",
            "C13_LINEAR_SEARCH": "L04_S03",
            "C14_MENU_PROGRAM": "L04_S04",
            "C15_FUNCTION": "L04_S07",
            "C17_SCRATCH_ANIMATION": "L05_S02",
            "C18_DICTIONARY": "L05_S03",
            "C19_GENAI": "L05_S03",
            "C20_TKINTER_CANVAS": "L06_S04",
            "C21_GUI_WIDGETS": "L06_S09",
            "C22_GAME_DATA": "L06_S11",
            "C23_GAME_LOGIC": "L06_S13",
            "C24_SCENE_MODEL": "L07_S04",
            "C25_SCENE_NAVIGATION": "L07_S09",
            "C26_FINAL_PROJECT": "L07_S11",
        }

        preferred_section_id = (
            preferred_section_by_competency.get(
                competency_id
            )
        )

        if preferred_section_id is not None:
            preferred_activity = next(
                (
                    activity
                    for activity in activities
                    if activity.get("source_section_id")
                    == preferred_section_id
                ),
                None,
            )

            if preferred_activity is not None:
                return preferred_activity

        candidates = [
            activity
            for activity in activities
            if (
                activity.get("activity_type")
                == "CORE_SECTION"
                and competency_id
                in activity.get(
                    "target_competency_ids",
                    [],
                )
            )
        ]

        return self._pick_best(
            candidates=candidates,
            preferred_types=["CORE_SECTION"],
        )

    @staticmethod
    def _select_by_misconception(
        evidence: dict[str, Any],
        activities: list[dict[str, Any]],
    ) -> dict[str, Any]:
        misconception_code = evidence[
            "misconception_code"
        ]

        candidates = [
            activity
            for activity in activities
            if misconception_code
            in activity.get("misconception_codes", [])
        ]

        return ActivitySelector._pick_best(
            candidates=candidates,
            preferred_types=[
                "DEBUGGING_EXERCISE",
                "GUIDED_PRACTICE",
            ],
        )

    @staticmethod
    def _select_prerequisite_activity(
        evidence: dict[str, Any],
        activities: list[dict[str, Any]],
    ) -> dict[str, Any]:
        prerequisite_id = evidence[
            "prerequisite_competency_id"
        ]

        candidates = [
            activity
            for activity in activities
            if (
                prerequisite_id
                in activity.get(
                    "target_competency_ids",
                    [],
                )
                and activity.get("activity_type")
                in {
                    "GUIDED_PRACTICE",
                    "DEBUGGING_EXERCISE",
                }
            )
        ]

        return ActivitySelector._pick_best(
            candidates=candidates,
            preferred_types=[
                "GUIDED_PRACTICE",
                "DEBUGGING_EXERCISE",
            ],
        )

    @staticmethod
    def _select_mastery_check(
        evidence: dict[str, Any],
        activities: list[dict[str, Any]],
    ) -> dict[str, Any]:
        competency_id = evidence["competency_id"]

        candidates = [
            activity
            for activity in activities
            if (
                activity.get("activity_type")
                == "MASTERY_CHECK"
                and competency_id
                in activity.get(
                    "target_competency_ids",
                    [],
                )
            )
        ]

        return ActivitySelector._pick_best(
            candidates=candidates,
            preferred_types=["MASTERY_CHECK"],
        )

    def _select_next_core_activity(
        self,
        learner_id: str,
        activities: list[dict[str, Any]],
    ) -> dict[str, Any]:
        learner = self.repository.find_learner(
            learner_id
        )

        if learner is None:
            raise ValueError(
                f"Không tìm thấy learner_id={learner_id}"
            )

        current_lesson_id = learner[
            "current_lesson_id"
        ]

        next_lesson_id = self._get_next_lesson_id(
            current_lesson_id
        )

        preferred_start_sections = {
            "L01": "L01_S03",
            "L02": "L02_S03",
            "L03": "L03_S03",
            "L04": "L04_S03",
            "L05": "L05_S02",
            "L06": "L06_S03",
            "L07": "L07_S03",
        }

        preferred_section_id = (
            preferred_start_sections.get(
                next_lesson_id
            )
        )

        if preferred_section_id is not None:
            preferred_activity = next(
                (
                    activity
                    for activity in activities
                    if (
                        activity.get("source_section_id")
                        == preferred_section_id
                        and activity.get("review_status")
                        == "APPROVED"
                    )
                ),
                None,
            )

            if preferred_activity is not None:
                return preferred_activity

        candidates = [
            activity
            for activity in activities
            if (
                activity.get("lesson_id")
                == next_lesson_id
                and activity.get("activity_type")
                == "CORE_SECTION"
            )
        ]

        return self._pick_best(
            candidates=candidates,
            preferred_types=["CORE_SECTION"],
        )

    def _get_next_lesson_id(
        self,
        current_lesson_id: str,
    ) -> str:
        lessons = sorted(
            self.repository.get_course_catalog(),
            key=lambda lesson: lesson["lesson_order"],
        )

        for index, lesson in enumerate(lessons):
            if lesson["lesson_id"] != current_lesson_id:
                continue

            if index + 1 >= len(lessons):
                return current_lesson_id

            return lessons[index + 1]["lesson_id"]

        raise ValueError(
            f"Không tìm thấy lesson_id={current_lesson_id}"
        )

    @staticmethod
    def _find_activity_by_section(
        activities: list[dict[str, Any]],
        section_id: str,
    ) -> dict[str, Any]:
        activity = next(
            (
                item
                for item in activities
                if item.get("source_section_id")
                == section_id
            ),
            None,
        )

        if activity is None:
            raise ValueError(
                f"Không tìm thấy activity của {section_id}"
            )

        return activity

    @staticmethod
    def _pick_best(
        candidates: list[dict[str, Any]],
        preferred_types: list[str],
    ) -> dict[str, Any]:
        if not candidates:
            raise ValueError(
                "Không tìm thấy activity phù hợp"
            )

        type_priority = {
            activity_type: index
            for index, activity_type
            in enumerate(preferred_types)
        }

        return sorted(
            candidates,
            key=lambda activity: (
                type_priority.get(
                    activity.get("activity_type"),
                    999,
                ),
                activity.get("difficulty", 99),
                activity.get(
                    "estimated_minutes",
                    999,
                ),
            ),
        )[0]