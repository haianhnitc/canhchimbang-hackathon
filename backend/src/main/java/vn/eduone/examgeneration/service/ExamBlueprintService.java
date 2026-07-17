package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.ExamBlueprint;
import vn.eduone.examgeneration.repository.ExamBlueprintRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExamBlueprintService {

    private final ExamBlueprintRepository examBlueprintRepository;

    @Transactional(readOnly = true)
    public List<ExamBlueprint> findAll() {
        return examBlueprintRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ExamBlueprint findById(Long id) {
        return examBlueprintRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ExamBlueprint not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public ExamBlueprint findByCode(String code) {
        return examBlueprintRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("ExamBlueprint not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public List<ExamBlueprint> findAllActive() {
        return examBlueprintRepository.findByActive(true);
    }

    @Transactional
    public ExamBlueprint save(ExamBlueprint blueprint) {
        if (blueprint.getId() == null && examBlueprintRepository.existsByCode(blueprint.getCode())) {
            throw new RuntimeException("ExamBlueprint with code '" + blueprint.getCode() + "' already exists");
        }
        normalizeBlueprint(blueprint);
        return examBlueprintRepository.save(blueprint);
    }

    @Transactional
    public ExamBlueprint update(Long id, ExamBlueprint updated) {
        ExamBlueprint existing = findById(id);
        existing.setName(updated.getName());
        existing.setLogoUrl(updated.getLogoUrl());
        existing.setIsActive(normalizeIsActive(updated.getIsActive()));
        existing.setAllowFullMode(Boolean.TRUE.equals(updated.getAllowFullMode()));
        existing.setAllowPracticeMode(Boolean.TRUE.equals(updated.getAllowPracticeMode()));
        existing.setAllowImageGeneration(Boolean.TRUE.equals(updated.getAllowImageGeneration()));
        existing.setDefaultFigureRatioPercent(normalizeFigureRatio(updated.getDefaultFigureRatioPercent()));
        existing.setActive(updated.getActive());
        return examBlueprintRepository.save(existing);
    }

    private void normalizeBlueprint(ExamBlueprint blueprint) {
        blueprint.setIsActive(normalizeIsActive(blueprint.getIsActive()));
        blueprint.setAllowFullMode(Boolean.TRUE.equals(blueprint.getAllowFullMode()));
        blueprint.setAllowPracticeMode(Boolean.TRUE.equals(blueprint.getAllowPracticeMode()));
        blueprint.setAllowImageGeneration(Boolean.TRUE.equals(blueprint.getAllowImageGeneration()));
        blueprint.setDefaultFigureRatioPercent(normalizeFigureRatio(blueprint.getDefaultFigureRatioPercent()));
    }

    private int normalizeIsActive(Integer status) {
        if (status == null) return 0;
        if (status < -1) return -1;
        if (status > 1) return 1;
        return status;
    }

    private int normalizeFigureRatio(Integer ratio) {
        if (ratio == null) {
            return 20;
        }
        if (ratio < 0) {
            return 0;
        }
        return Math.min(ratio, 100);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        examBlueprintRepository.deleteById(id);
    }
}
