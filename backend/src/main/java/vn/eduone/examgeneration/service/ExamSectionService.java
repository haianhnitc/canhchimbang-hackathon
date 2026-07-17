package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.ExamSection;
import vn.eduone.examgeneration.repository.ExamSectionRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExamSectionService {

    private final ExamSectionRepository examSectionRepository;

    @Transactional(readOnly = true)
    public List<ExamSection> findAll() {
        return examSectionRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ExamSection findById(Long id) {
        return examSectionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ExamSection not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public ExamSection findByCode(String code) {
        return examSectionRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("ExamSection not found with code: " + code));
    }

    @Transactional
    public ExamSection save(ExamSection section) {
        if (section.getId() == null && examSectionRepository.existsByCode(section.getCode())) {
            throw new RuntimeException("ExamSection with code '" + section.getCode() + "' already exists");
        }
        return examSectionRepository.save(section);
    }

    @Transactional
    public ExamSection update(Long id, ExamSection updated) {
        ExamSection existing = findById(id);
        existing.setName(updated.getName());
        existing.setDescription(updated.getDescription());
        return examSectionRepository.save(existing);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        examSectionRepository.deleteById(id);
    }
}
