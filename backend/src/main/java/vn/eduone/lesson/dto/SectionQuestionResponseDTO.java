package vn.eduone.lesson.dto;

import lombok.Builder;
import lombok.Data;
import vn.eduone.lesson.entity.QuizAnswer;
import vn.eduone.lesson.entity.SectionQuestion;

import java.util.UUID;

@Data
@Builder
public class SectionQuestionResponseDTO {

    private UUID id;
    private UUID sectionId;
    private String question;
    private String options;
    private QuizAnswer answer;
    private Integer orderIndex;

    public static SectionQuestionResponseDTO from(SectionQuestion q) {
        return SectionQuestionResponseDTO.builder()
                .id(q.getId())
                .sectionId(q.getSectionId())
                .question(q.getQuestion())
                .options(q.getOptions())
                .answer(q.getAnswer())
                .orderIndex(q.getOrderIndex())
                .build();
    }
}
