package vn.eduone.examgeneration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateGeneratedExamEditHistoryRequestDTO {

    @NotBlank
    private String action;

    @NotBlank
    private String content;

    @NotBlank
    private String editedBy;
}
