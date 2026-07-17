package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.LeafConfig;
import vn.eduone.examgeneration.entity.SubscriptionPlan;

import java.util.Optional;

@Repository
public interface LeafConfigRepository extends JpaRepository<LeafConfig, Long> {
    Optional<LeafConfig> findBySubscriptionPlan(SubscriptionPlan plan);
    Optional<LeafConfig> findBySubscriptionPlanAndActive(SubscriptionPlan plan, Boolean active);
}
