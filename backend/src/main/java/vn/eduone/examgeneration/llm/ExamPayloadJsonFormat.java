package vn.eduone.examgeneration.llm;

public final class ExamPayloadJsonFormat {

    private ExamPayloadJsonFormat() {
    }

    public static String jsonInstruction() {
        return """
                Return valid JSON only.
                The JSON object must use this snake_case structure and field naming:
                {
                  "stimuli": [
                    {
                      "id": "S1 or null",
                      "subject": "string or null",
                      "title": "string or null",
                      "shared_for_questions": ["string"],
                      "content": {
                        "text": "string or null",
                        "table_content": "string or null",
                        "figure_content": "string or null",
                        "source_text": "string or null",
                        "source_url": "string or null"
                      } or null
                    }
                  ],
                  "questions": [
                    {
                      "id": 1 or null,
                      "subject": "string or null",
                      "question_type": "string or null",
                      "stimulus_id": "string or null",
                      "content": "string or null",
                      "figure_content": "string or null",
                      "table_content": "string or null",
                      "options": [
                        {
                          "option_id": "A or null",
                          "label": "A or null",
                          "text": "string or null"
                        }
                      ],
                      "answer": {
                        "answer_type": "string or null",
                        "correct_option_id": "string or null",
                        "accepted_answers": ["string"],
                        "display_answer": "string or null"
                      } or null,
                      "solution": {
                        "explanation": "string or null",
                        "final_answer_text": "string or null"
                      } or null,
                      "metadata": {
                        "exam_section_id": 1 or null,
                        "grade": 1 or null,
                        "chapter": "string or null",
                        "difficulty_level": 1 or null,
                        "assessment_target": ["string"],
                        "tags": ["string"]
                      } or null
                    }
                  ]
                }
                Use null for missing scalar/object values and [] for missing list values. Do not use camelCase. Do not wrap the JSON in markdown fences.
                """;
    }
}
