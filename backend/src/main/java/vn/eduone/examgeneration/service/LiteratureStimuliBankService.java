package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.LiteratureAuthorBank;
import vn.eduone.examgeneration.entity.LiteratureStimuliBank;
import vn.eduone.examgeneration.repository.LiteratureStimuliBankRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class LiteratureStimuliBankService {

    private final LiteratureStimuliBankRepository repository;
    private final LiteratureAuthorBankService authorService;

    @Transactional(readOnly = true)
    public List<LiteratureStimuliBank> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public LiteratureStimuliBank findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Literature stimulus not found with id: " + id));
    }

    @Transactional
    public LiteratureStimuliBank create(Long authorId, LiteratureStimuliBank payload) {
        LiteratureAuthorBank author = authorService.findById(authorId);
        validate(payload);
        payload.setId(null);
        payload.setAuthor(author);
        return repository.save(payload);
    }

    @Transactional
    public LiteratureStimuliBank update(Long id, Long authorId, LiteratureStimuliBank payload) {
        LiteratureStimuliBank existing = findById(id);
        LiteratureAuthorBank author = authorService.findById(authorId);

        existing.setAuthor(author);
        existing.setName(payload.getName());
        existing.setContent(payload.getContent());
        existing.setUrl(payload.getUrl());
        existing.setType(payload.getType());
        existing.setNotes(payload.getNotes());

        validate(existing);
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findById(id));
    }

    @Transactional(readOnly = true)
    public List<LiteratureStimuliBank> pickRandomStimuli(int desiredCount) {
        if (desiredCount <= 0) {
            return List.of();
        }

        List<LiteratureStimuliBank> all = repository.findAll();
        if (all.isEmpty()) {
            throw new RuntimeException("No literature stimuli available in the bank.");
        }

        List<LiteratureStimuliBank> shuffled = new ArrayList<>(all);
        Collections.shuffle(shuffled);

        if (desiredCount <= shuffled.size()) {
            return new ArrayList<>(shuffled.subList(0, desiredCount));
        }

        List<LiteratureStimuliBank> result = new ArrayList<>(shuffled);
        while (result.size() < desiredCount) {
            result.add(all.get(ThreadLocalRandom.current().nextInt(all.size())));
        }
        return result;
    }

    private void validate(LiteratureStimuliBank payload) {
        if (payload.getName() == null || payload.getName().isBlank()) {
            throw new RuntimeException("name is required");
        }
        if (payload.getContent() == null || payload.getContent().isBlank()) {
            throw new RuntimeException("content is required");
        }
        if (payload.getType() == null) {
            throw new RuntimeException("type is required");
        }
    }
}
