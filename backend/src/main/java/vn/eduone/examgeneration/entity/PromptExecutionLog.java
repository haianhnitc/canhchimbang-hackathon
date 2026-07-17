package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "prompt_execution_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = true)
    private ExamGenerationJob job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private BlueprintSectionPromptPlan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prompt_template_id")
    private PromptTemplate promptTemplate;

    @Column(nullable = false)
    private Integer executionOrder;

    @Column(nullable = false)
    private Integer iterationIndex; // lần chạy thứ 1,2,3

    @Column(nullable = false)
    private String status; // PENDING, SUCCESS, FAILED

    @Column(columnDefinition = "TEXT")
    private String renderedPrompt;

    @Column(columnDefinition = "TEXT")
    private String modelResponse;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;
}