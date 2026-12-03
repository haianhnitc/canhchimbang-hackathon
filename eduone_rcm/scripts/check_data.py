from app.repository import JsonRepository


def main() -> None:
    repository = JsonRepository()

    learners = repository.get_learners()
    profiles = repository.get_learner_profiles()
    activities = repository.get_activities()
    competencies = repository.get_competencies()
    events = repository.get_learning_events()
    states = repository.get_competency_states()

    print("=== EDUONE SAMPLE DATA ===")
    print(f"Learners: {len(learners)}")
    print(f"Profiles: {len(profiles)}")
    print(f"Competencies: {len(competencies)}")
    print(f"Activities: {len(activities)}")
    print(f"Learning events: {len(events)}")
    print(f"Competency states: {len(states)}")

    print("\n=== LEARNER DETAILS ===")

    for learner in learners:
        learner_id = learner["learner_id"]
        profile = repository.find_learner_profile(learner_id)
        learner_events = repository.get_events_by_learner(
            learner_id
        )
        learner_states = repository.get_states_by_learner(
            learner_id
        )

        print(
            f"{learner_id}: "
            f"{learner['display_name']} | "
            f"lesson={learner['current_lesson_id']} | "
            f"events={len(learner_events)} | "
            f"states={len(learner_states)} | "
            f"diagnostic_score="
            f"{profile['initial_diagnostic_score']}"
        )


if __name__ == "__main__":
    main()