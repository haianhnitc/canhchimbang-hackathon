package vn.eduone.examgeneration.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.eduone.examgeneration.entity.GeneratedExamAccessMode;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateGeneratedExamAccessRequestDTO {

    @NotNull
    private GeneratedExamAccessMode accessMode;
}
