package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "user_leaf_balances")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLeafBalance {

    /**
     * Same UUID as {@code users.id} — 1:1 relationship without a FK constraint
     * to avoid cross-module coupling.
     */
    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private SubscriptionPlan subscriptionPlan = SubscriptionPlan.FREE;

    /**
     * Current daily leaf quota. Resets every midnight to the plan's
     * {@link LeafConfig#dailyLeafAllowance}. Does NOT accumulate.
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer dailyLeaves = 0;

    /**
     * Persistent bonus pool that never resets automatically.
     * Added via top-up or admin grants.
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer bonusLeaves = 0;

    /**
     * Date of the last daily reset. Used for lazy-refresh detection.
     */
    @Column(nullable = false)
    @Builder.Default
    private LocalDate lastDailyRefresh = LocalDate.of(1970, 1, 1);

    /** Total available leaves (computed helper — not persisted). */
    @Transient
    public int getTotalLeaves() {
        return safeInt(dailyLeaves) + safeInt(bonusLeaves);
    }

    private static int safeInt(Integer v) {
        return v == null ? 0 : v;
    }
}
