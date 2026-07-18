package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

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
 */
@Data
public class QuizImportRequestDTO {

    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @NotBlank(message = "rawText is required")
    private String rawText;

    /** If true, replace existing questions of the section; otherwise append. */
    private boolean replaceExisting = true;
}
