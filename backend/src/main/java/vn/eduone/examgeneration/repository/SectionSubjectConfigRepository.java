package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.SectionSubjectConfig;

import java.util.List;

@Repository
public interface SectionSubjectConfigRepository extends JpaRepository<SectionSubjectConfig, Long> {

    @Query("SELECT s FROM SectionSubjectConfig s JOIN FETCH s.sectionRule sr JOIN FETCH sr.blueprint JOIN FETCH sr.section JOIN FETCH s.basePromptTemplate WHERE sr.id = :sectionRuleId ORDER BY s.displayOrder")
    List<SectionSubjectConfig> findBySectionRuleIdOrdered(@Param("sectionRuleId") Long sectionRuleId);

    @Query("SELECT s FROM SectionSubjectConfig s JOIN FETCH s.sectionRule sr JOIN FETCH sr.blueprint JOIN FETCH sr.section JOIN FETCH s.basePromptTemplate WHERE sr.id = :sectionRuleId AND s.active = true ORDER BY s.displayOrder")
    List<SectionSubjectConfig> findActiveBySectionRuleIdOrdered(@Param("sectionRuleId") Long sectionRuleId);
}
