package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

@Embeddable
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StimulusContent {

    @Column(columnDefinition = "TEXT")
    private String text;

    @Column(columnDefinition = "TEXT")
    private String tableContent;

    @Column(columnDefinition = "TEXT")
    private String figureContent;

    @Column(columnDefinition = "TEXT")
    private String sourceText;

    private String sourceUrl;
}