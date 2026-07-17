package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "leaf_transactions",
        indexes = @Index(name = "idx_leaf_tx_user_id", columnList = "user_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeafTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, columnDefinition = "uuid")
    private UUID userId;

    /**
     * Positive = credit, Negative = deduction.
     */
    @Column(nullable = false)
    private Integer amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private LeafTransactionType type;

    /**
     * Human-readable reason, e.g. "Exam generation: EXAM-2025-001" or
     * "Daily refresh for plan PRO".
     */
    @Column(length = 500)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** Balance snapshot after this transaction was applied. */
    @Column(name = "balance_after")
    private Integer balanceAfter;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
