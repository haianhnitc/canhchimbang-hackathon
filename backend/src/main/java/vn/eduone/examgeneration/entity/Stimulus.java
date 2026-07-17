package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "stimuli")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Stimulus {

    @Id
    @GeneratedValue
    @UuidGenerator
    private String id;

    private String subject;

    private String title;

    @Embedded
    private StimulusContent content;

}