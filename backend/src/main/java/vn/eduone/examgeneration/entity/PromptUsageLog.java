package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "prompt_usage_logs")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PromptUsageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Job / phiên generate đề
     */
    @Column(name = "generation_job_id")
    private Long generationJobId;

    /**
     * Liên kết tới log thực thi prompt nếu bạn đã có PromptExecutionLog
     */
    @Column(name = "prompt_execution_log_id")
    private Long promptExecutionLogId;

    /**
     * Phần nào của đề: MATH, ENGLISH, READING...
     */
    @Column(name = "section_code", length = 100)
    private String sectionCode;

    /**
     * Prompt nào được dùng: MATH_GEN, READING_GEN...
     */
    @Column(name = "prompt_code", length = 100)
    private String promptCode;

    /**
     * Lần chạy thứ mấy của prompt đó
     */
    @Column(name = "iteration_index")
    private Integer iterationIndex;

    /**
     * Model sử dụng: gpt-4.1, gpt-4o, ...
     */
    @Column(name = "model_name", length = 100)
    private String modelName;

    /**
     * Số token input
     */
    @Column(name = "input_tokens", nullable = false)
    @Builder.Default
    private Integer inputTokens = 0;

    /**
     * Số token output
     */
    @Column(name = "output_tokens", nullable = false)
    @Builder.Default
    private Integer outputTokens = 0;

    /**
     * Tổng token, tiện query/report
     */
    @Column(name = "total_tokens", nullable = false)
    @Builder.Default
    private Integer totalTokens = 0;

    /**
     * Số ảnh input gửi vào model
     */
    @Column(name = "input_image_count", nullable = false)
    @Builder.Default
    private Integer inputImageCount = 0;

    /**
     * Số ảnh output model trả về nếu có
     */
    @Column(name = "output_image_count", nullable = false)
    @Builder.Default
    private Integer outputImageCount = 0;

    @Column(name = "thoughts_tokens", nullable = false)
    @Builder.Default
    private Integer thoughtsTokens = 0;

    @Column(name = "cached_content_tokens", nullable = false)
    @Builder.Default
    private Integer cachedContentTokens = 0;

    /**
     * Có thể lưu luôn estimated cost nếu cần
     */
    @Column(name = "estimated_cost", precision = 12, scale = 6)
    private BigDecimal estimatedCost;

    /**
     * Trạng thái call
     */
    @Column(name = "status", length = 50)
    private String status;

    /**
     * Request id từ provider nếu có
     */
    @Column(name = "provider_request_id", length = 255)
    private String providerRequestId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        this.totalTokens = safe(inputTokens) + safe(outputTokens);
    }

    @PreUpdate
    public void preUpdate() {
        this.totalTokens = safe(inputTokens) + safe(outputTokens);
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }
}