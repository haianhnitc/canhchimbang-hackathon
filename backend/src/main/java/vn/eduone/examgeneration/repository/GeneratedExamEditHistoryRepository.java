package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.GeneratedExamEditHistory;

import java.util.List;

@Repository
public interface GeneratedExamEditHistoryRepository extends JpaRepository<GeneratedExamEditHistory, Long> {
    List<GeneratedExamEditHistory> findByGeneratedExamIdOrderByEditedAtDescIdDesc(Long generatedExamId);
}
