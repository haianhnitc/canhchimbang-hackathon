package vn.eduone.examgeneration.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedExamEditHistoryResponseDTO {
    private Long id;
    private Long examId;
    private LocalDateTime editedAt;
    private String action;
    private String content;
    private String editedBy;
}
