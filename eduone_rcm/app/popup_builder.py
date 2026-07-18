from typing import Any


class PopupBuilder:
    def build(
        self,
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, Any]:
        case_id = recommendation["case_id"]

        builders = {
            "LP_ONBOARDING_START": self._build_onboarding,
            "PR_CURRENT_FIRST_ERROR": self._build_first_error,
            "PR_REPEATED_MISCONCEPTION": (
                self._build_repeated_misconception
            ),
            "PR_PREREQUISITE_GAP": (
                self._build_prerequisite_gap
            ),
            "PR_POST_REMEDIATION_CHECK": (
                self._build_post_remediation_check
            ),
            "LP_NEXT_CORE_LESSON": (
                self._build_next_core_lesson
            ),
        }

        builder = builders.get(case_id)

        if builder is None:
            raise ValueError(
                f"Chưa hỗ trợ popup cho case_id={case_id}"
            )

        popup = builder(
            learner=learner,
            recommendation=recommendation,
        )

        popup["cta"] = self._build_cta(
            recommendation=recommendation
        )

        return popup

    @staticmethod
    def _build_cta(
        recommendation: dict[str, Any],
    ) -> dict[str, Any]:
        case_id = recommendation["case_id"]
        activity = recommendation[
            "recommended_activity"
        ]

        cta_text_by_case = {
            "LP_ONBOARDING_START": "Bắt đầu chuẩn bị",
            "PR_CURRENT_FIRST_ERROR": "Xem lại nội dung",
            "PR_REPEATED_MISCONCEPTION": "Luyện tập ngay",
            "PR_PREREQUISITE_GAP": "Ôn lại kiến thức nền",
            "PR_POST_REMEDIATION_CHECK": "Kiểm tra ngay",
            "LP_NEXT_CORE_LESSON": "Học bài tiếp theo",
        }

        return {
            "text": cta_text_by_case.get(
                case_id,
                "Bắt đầu ngay",
            ),
            "type": "OPEN_ACTIVITY",
            "activity_id": activity[
                "activity_id"
            ],
            "url": PopupBuilder._build_activity_url(
                activity
            ),
        }

    @staticmethod
    def _build_activity_url(
        activity: dict[str, Any],
    ) -> str:
        activity_id = activity["activity_id"]
        lesson_id = activity["lesson_id"]

        if activity_id.startswith("ACT_"):
            return (
                f"/courses/cs101/lessons/"
                f"{lesson_id}/activities/"
                f"{activity_id}"
            )

        return (
            f"/courses/cs101/practice/"
            f"{activity_id}"
        )

    @staticmethod
    def _build_onboarding(
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, str]:
        activity = recommendation[
            "recommended_activity"
        ]

        return {
            "title": "Chuẩn bị trước khi bắt đầu",
            "message": (
                f"{learner['display_name']}, em nên hoàn thành "
                f"“{activity['title']}” trước. Bước này giúp em "
                "sẵn sàng học Python thuận lợi hơn."
            ),
        }

    @staticmethod
    def _build_first_error(
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, str]:
        activity = recommendation[
            "recommended_activity"
        ]

        return {
            "title": "Thử xem lại một chút nhé",
            "message": (
                f"{learner['display_name']}, đây mới là lần đầu "
                "em gặp khó ở nội dung này. Hãy xem lại "
                f"“{activity['title']}” rồi thử lại nhé."
            ),
        }

    @staticmethod
    def _build_repeated_misconception(
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, str]:
        activity = recommendation[
            "recommended_activity"
        ]

        count = recommendation["evidence"].get(
            "same_error_count",
            2,
        )

        return {
            "title": "Có một lỗi đang lặp lại",
            "message": (
                f"{learner['display_name']}, em đã gặp cùng một "
                f"lỗi {count} lần. Bài “{activity['title']}” sẽ "
                "giúp em luyện lại phần kiến thức này."
            ),
        }

    @staticmethod
    def _build_prerequisite_gap(
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, str]:
        activity = recommendation[
            "recommended_activity"
        ]

        return {
            "title": "Ôn lại một bước nền tảng",
            "message": (
                f"{learner['display_name']}, khó khăn hiện tại "
                "có thể liên quan đến một kiến thức nền. Hãy học "
                f"“{activity['title']}” trước khi quay lại bài."
            ),
        }

    @staticmethod
    def _build_post_remediation_check(
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, str]:
        activity = recommendation[
            "recommended_activity"
        ]

        return {
            "title": "Kiểm tra lại kiến thức",
            "message": (
                f"{learner['display_name']}, em vừa hoàn thành "
                "bài bổ trợ. Hãy làm bài kiểm tra ngắn "
                f"“{activity['title']}” để xác nhận kết quả."
            ),
        }

    @staticmethod
    def _build_next_core_lesson(
        learner: dict[str, Any],
        recommendation: dict[str, Any],
    ) -> dict[str, str]:
        activity = recommendation[
            "recommended_activity"
        ]

        return {
            "title": "Em đã sẵn sàng học tiếp",
            "message": (
                f"Rất tốt, {learner['display_name']}! Nội dung "
                f"tiếp theo dành cho em là “{activity['title']}”."
            ),
        }