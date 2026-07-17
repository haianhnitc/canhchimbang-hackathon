package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.LiteratureStimuliBank;

@Repository
public interface LiteratureStimuliBankRepository extends JpaRepository<LiteratureStimuliBank, Long> {
    long countByAuthorId(Long authorId);
}
