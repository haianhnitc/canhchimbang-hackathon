package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.Question;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Integer> {
    List<Question> findBySubject(String subject);
    List<Question> findByQuestionType(String questionType);
    List<Question> findBySubjectAndQuestionType(String subject, String questionType);
    List<Question> findByStimulusId(String stimulusId);
}
