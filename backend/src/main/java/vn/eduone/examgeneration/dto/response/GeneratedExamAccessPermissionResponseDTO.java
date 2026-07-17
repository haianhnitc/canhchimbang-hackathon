package vn.eduone.examgeneration.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.eduone.examgeneration.entity.GeneratedExamAccessMode;
import vn.eduone.examgeneration.entity.GeneratedExamPermission;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedExamAccessPermissionResponseDTO {
    private Long examId;
    private GeneratedExamPermission permission;
    private GeneratedExamAccessMode accessMode;
}
