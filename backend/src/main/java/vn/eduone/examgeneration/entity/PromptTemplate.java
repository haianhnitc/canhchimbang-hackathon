package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "prompt_templates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptTemplate {
    public static final int DEFAULT_LEAF_COST = 300;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code; // VD: MATH_GEN, ENGLISH_READING_GEN

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(columnDefinition = "TEXT")
    private String userPromptTemplate;

    @Column(nullable = false)
    private Integer version;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "leaf_cost", columnDefinition = "integer default 300")
    @Builder.Default
    private Integer leafCost = DEFAULT_LEAF_COST;

    @Column(name = "use_google_search", nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean useGoogleSearch = false;

    @Column(name = "use_url_context", nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean useUrlContext = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(32) default 'ALL'")
    @Builder.Default
    private PromptTemplateScope scope = PromptTemplateScope.ALL;

    @Column(name = "owner_id")
    private UUID ownerId;

    public Integer getLeafCost() {
        return leafCost != null ? leafCost : DEFAULT_LEAF_COST;
    }

    @PrePersist
    @PreUpdate
    public void normalizeDefaults() {
        if (leafCost == null) {
            leafCost = DEFAULT_LEAF_COST;
        }
        if (useGoogleSearch == null) {
            useGoogleSearch = false;
        }
        if (useUrlContext == null) {
            useUrlContext = false;
        }
        if (scope == null) {
            scope = PromptTemplateScope.ALL;
        }
        if (scope == PromptTemplateScope.ALL) {
            ownerId = null;
        } else if (ownerId == null) {
            throw new IllegalStateException("ownerId is required when scope is USER_SPECIFIC");
        }
    }
}
