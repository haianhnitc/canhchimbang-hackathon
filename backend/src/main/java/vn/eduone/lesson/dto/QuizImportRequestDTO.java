package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Bulk-import quiz questions for a section from the raw text the AI quiz flow
 * produces, e.g.:
 *
 *   #Question: nội dung câu hỏi
 *   #Option: A. Con mèo / B. Con chó / C. Con lợn / D. Con gà
 *   #Answer: A
 *   #Question: ...
 *
 * The backend parses this into individual {@code section_questions} rows.
 * The target section is taken from the URL path, not the body.
 */
@Data
public class QuizImportRequestDTO {

    @NotBlank(message = "rawText is required")
    private String rawText;
}
