package vn.eduone.examgeneration.gemini.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PromptRequest {

    /**
     * ID of the PromptTemplate to use from the database.
     */
    private Long promptTemplateId;

    /**
     * Placeholder → value pairs that will be substituted into the prompt template.
     * Keys should match the {{placeholder}} tokens in the template content.
     */
    @Builder.Default
    private Map<String, String> params = new HashMap<>();

    /**
     * Optional section code for logging purposes (e.g. MATH, ENGLISH).
     */
    private String sectionCode;

    /**
     * Optional subject display name to use in generated exam responses.
     */
    private String subjectName;
}
