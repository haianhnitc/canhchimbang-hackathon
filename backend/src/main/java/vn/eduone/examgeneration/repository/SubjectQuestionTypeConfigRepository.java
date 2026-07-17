package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.SubjectQuestionTypeConfig;

import java.util.List;

@Repository
public interface SubjectQuestionTypeConfigRepository extends JpaRepository<SubjectQuestionTypeConfig, Long> {

    @Query("SELECT q FROM SubjectQuestionTypeConfig q JOIN FETCH q.subjectConfig sc JOIN FETCH q.promptTemplate WHERE sc.id = :subjectConfigId ORDER BY q.displayOrder")
    List<SubjectQuestionTypeConfig> findBySubjectConfigIdOrdered(@Param("subjectConfigId") Long subjectConfigId);

    @Query("SELECT q FROM SubjectQuestionTypeConfig q JOIN FETCH q.subjectConfig sc JOIN FETCH q.promptTemplate WHERE sc.id = :subjectConfigId AND q.active = true ORDER BY q.displayOrder")
    List<SubjectQuestionTypeConfig> findActiveBySubjectConfigIdOrdered(@Param("subjectConfigId") Long subjectConfigId);

    @Query("SELECT q FROM SubjectQuestionTypeConfig q JOIN FETCH q.subjectConfig sc JOIN FETCH sc.sectionRule sr JOIN FETCH sr.blueprint JOIN FETCH sr.section JOIN FETCH q.promptTemplate WHERE sr.id = :sectionRuleId AND q.active = true ORDER BY sc.displayOrder, q.displayOrder")
    List<SubjectQuestionTypeConfig> findActiveBySectionRuleIdOrdered(@Param("sectionRuleId") Long sectionRuleId);
}
