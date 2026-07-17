package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.PromptTemplate;

import java.util.List;
import java.util.Optional;

@Repository
public interface PromptTemplateRepository extends JpaRepository<PromptTemplate, Long> {
    Optional<PromptTemplate> findByCode(String code);
    List<PromptTemplate> findByActive(Boolean active);
    Optional<PromptTemplate> findByCodeAndActive(String code, Boolean active);
    boolean existsByCode(String code);
}
