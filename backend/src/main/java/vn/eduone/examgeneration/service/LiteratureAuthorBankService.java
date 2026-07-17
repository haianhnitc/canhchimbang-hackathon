package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.LiteratureAuthorBank;
import vn.eduone.examgeneration.repository.LiteratureAuthorBankRepository;
import vn.eduone.examgeneration.repository.LiteratureStimuliBankRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LiteratureAuthorBankService {

    private final LiteratureAuthorBankRepository repository;
    private final LiteratureStimuliBankRepository stimuliRepository;

    @Transactional(readOnly = true)
    public List<LiteratureAuthorBank> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public LiteratureAuthorBank findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Literature author not found with id: " + id));
    }

    @Transactional
    public LiteratureAuthorBank create(LiteratureAuthorBank payload) {
        validate(payload);
        payload.setId(null);
        return repository.save(payload);
    }

    @Transactional
    public LiteratureAuthorBank update(Long id, LiteratureAuthorBank payload) {
        LiteratureAuthorBank existing = findById(id);
        existing.setPenName(payload.getPenName());
        existing.setRealName(payload.getRealName());
        existing.setCountry(payload.getCountry());
        existing.setPeriod(payload.getPeriod());
        existing.setUrl(payload.getUrl());
        validate(existing);
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        LiteratureAuthorBank existing = findById(id);
        long stimuliCount = stimuliRepository.countByAuthorId(id);
        if (stimuliCount > 0) {
            throw new RuntimeException("Cannot delete author '" + existing.getPenName() + "' because it still has " + stimuliCount + " stimuli.");
        }
        repository.delete(existing);
    }

    private void validate(LiteratureAuthorBank payload) {
        if (payload.getPenName() == null || payload.getPenName().isBlank()) {
            throw new RuntimeException("penName is required");
        }
    }
}
