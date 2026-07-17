package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.Stimulus;
import vn.eduone.examgeneration.repository.StimulusRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StimulusService {

    private final StimulusRepository stimulusRepository;

    @Transactional(readOnly = true)
    public List<Stimulus> findAll() {
        return stimulusRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Stimulus findById(String id) {
        return stimulusRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Stimulus not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Stimulus> findBySubject(String subject) {
        return stimulusRepository.findBySubject(subject);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Stimulus save(Stimulus stimulus) {
        return stimulusRepository.save(stimulus);
    }

    @Transactional
    public Stimulus update(String id, Stimulus updated) {
        Stimulus existing = findById(id);
        existing.setSubject(updated.getSubject());
        existing.setTitle(updated.getTitle());
        existing.setContent(updated.getContent());
        return stimulusRepository.save(existing);
    }

    @Transactional
    public void deleteById(String id) {
        findById(id);
        stimulusRepository.deleteById(id);
    }
}
