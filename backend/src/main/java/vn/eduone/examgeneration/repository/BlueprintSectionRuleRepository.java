package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.BlueprintSectionRule;

import java.util.List;

@Repository
public interface BlueprintSectionRuleRepository extends JpaRepository<BlueprintSectionRule, Long> {

    @Query("SELECT r FROM BlueprintSectionRule r JOIN FETCH r.blueprint JOIN FETCH r.section WHERE r.blueprint.id = :blueprintId ORDER BY r.displayOrder")
    List<BlueprintSectionRule> findByBlueprintIdOrdered(@Param("blueprintId") Long blueprintId);

    @Query("SELECT r FROM BlueprintSectionRule r JOIN FETCH r.blueprint JOIN FETCH r.section WHERE r.blueprint.id = :blueprintId AND r.active = true ORDER BY r.displayOrder")
    List<BlueprintSectionRule> findActiveByBlueprintIdOrdered(@Param("blueprintId") Long blueprintId);
}
