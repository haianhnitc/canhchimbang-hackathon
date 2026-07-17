package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.Stimulus;

import java.util.List;

@Repository
public interface StimulusRepository extends JpaRepository<Stimulus, String> {
    List<Stimulus> findBySubject(String subject);
}
