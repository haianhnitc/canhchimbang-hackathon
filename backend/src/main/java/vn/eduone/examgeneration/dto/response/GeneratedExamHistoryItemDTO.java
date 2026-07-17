package vn.eduone.examgeneration.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedExamHistoryItemDTO {
    private Long id;
    private UUID userId;
    private String examName;
    private Integer leafUsed;
    private String examType;
    private String examSubType;
    private Long jobId;
    private LocalDateTime createdAt;
    private int questionCount;
    private int stimulusCount;
    @Builder.Default
    private List<String> subjects = new ArrayList<>();
}
