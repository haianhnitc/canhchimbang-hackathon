package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.LeafCustomFeature;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface LeafCustomFeatureRepository extends JpaRepository<LeafCustomFeature, Long> {
    Optional<LeafCustomFeature> findByCode(String code);
    List<LeafCustomFeature> findByCodeIn(Collection<String> codes);
    boolean existsByCode(String code);
}
