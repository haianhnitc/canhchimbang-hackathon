package vn.eduone.examgeneration.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "literature_author_bank")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiteratureAuthorBank {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pen_name", nullable = false)
    private String penName;

    @Column(name = "real_name")
    private String realName;

    private String country;

    private String period;

    @Column(columnDefinition = "TEXT")
    private String url;
}
