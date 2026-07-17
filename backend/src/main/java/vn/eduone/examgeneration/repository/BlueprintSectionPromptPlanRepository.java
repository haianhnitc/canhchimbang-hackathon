package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.BlueprintSectionPromptPlan;

import java.util.List;
import java.util.Optional;

@Repository
public interface BlueprintSectionPromptPlanRepository extends JpaRepository<BlueprintSectionPromptPlan, Long> {

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate")
    List<BlueprintSectionPromptPlan> findAllFetched();

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate WHERE p.id = :id")
    Optional<BlueprintSectionPromptPlan> findByIdFetched(@Param("id") Long id);

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate WHERE p.blueprint.id = :blueprintId")
    List<BlueprintSectionPromptPlan> findByBlueprintId(@Param("blueprintId") Long blueprintId);

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate WHERE p.blueprint.id = :blueprintId AND p.active = :active")
    List<BlueprintSectionPromptPlan> findByBlueprintIdAndActive(@Param("blueprintId") Long blueprintId, @Param("active") Boolean active);

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate WHERE p.blueprint.id = :blueprintId AND p.section.id = :sectionId")
    List<BlueprintSectionPromptPlan> findByBlueprintIdAndSectionId(@Param("blueprintId") Long blueprintId, @Param("sectionId") Long sectionId);

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate WHERE p.blueprint.id = :blueprintId ORDER BY p.executionOrder")
    List<BlueprintSectionPromptPlan> findByBlueprintIdOrderByExecutionOrder(@Param("blueprintId") Long blueprintId);

    @Query("SELECT p FROM BlueprintSectionPromptPlan p JOIN FETCH p.blueprint JOIN FETCH p.section JOIN FETCH p.promptTemplate WHERE p.blueprint.id = :blueprintId AND p.active = :active ORDER BY p.executionOrder")
    List<BlueprintSectionPromptPlan> findByBlueprintIdAndActiveOrderByExecutionOrder(@Param("blueprintId") Long blueprintId, @Param("active") Boolean active);
}
