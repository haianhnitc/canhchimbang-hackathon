package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "leaf_configs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeafConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Subscription plan this config applies to. Must be unique per plan.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 50)
    private SubscriptionPlan subscriptionPlan;

    /**
     * Number of daily leaves a user on this plan receives each day.
     * This amount does NOT accumulate — it resets every midnight.
     */
    @Column(nullable = false)
    private Integer dailyLeafAllowance;

    /**
     * Leaves deducted per single prompt execution during AI generation.
     * Total cost = leafCostPerPrompt × number of prompts in the request.
     */
    @Column(nullable = false)
    private Integer leafCostPerPrompt;

    /**
     * Leaves granted per bonus top-up unit (informational field for billing).
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer bonusLeafPerTopup = 100;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;
}
