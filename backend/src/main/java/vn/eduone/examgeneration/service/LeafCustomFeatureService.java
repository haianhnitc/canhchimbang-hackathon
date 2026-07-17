package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.LeafCustomFeature;
import vn.eduone.examgeneration.repository.LeafCustomFeatureRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LeafCustomFeatureService {

    private final LeafCustomFeatureRepository leafCustomFeatureRepository;

    @Transactional(readOnly = true)
    public List<LeafCustomFeature> findAll() {
        return leafCustomFeatureRepository.findAll();
    }

    @Transactional(readOnly = true)
    public LeafCustomFeature findById(Long id) {
        return leafCustomFeatureRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("LeafCustomFeature not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public LeafCustomFeature findByCode(String code) {
        return leafCustomFeatureRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("LeafCustomFeature not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public int calculateAmountForCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return 0;
        }

        Map<String, LeafCustomFeature> featuresByCode = new HashMap<>();
        leafCustomFeatureRepository.findByCodeIn(codes).forEach(feature ->
                featuresByCode.put(feature.getCode(), feature));

        int total = 0;
        for (String code : codes) {
            LeafCustomFeature feature = featuresByCode.get(code);
            if (feature == null) {
                throw new RuntimeException("LeafCustomFeature not found with code: " + code);
            }
            total += feature.getAmount();
        }
        return total;
    }

    @Transactional
    public LeafCustomFeature save(LeafCustomFeature feature) {
        if (feature.getId() == null && leafCustomFeatureRepository.existsByCode(feature.getCode())) {
            throw new RuntimeException("LeafCustomFeature with code '" + feature.getCode() + "' already exists");
        }
        return leafCustomFeatureRepository.save(feature);
    }

    @Transactional
    public LeafCustomFeature update(Long id, LeafCustomFeature updated) {
        LeafCustomFeature existing = findById(id);

        if (!existing.getCode().equals(updated.getCode())
                && leafCustomFeatureRepository.existsByCode(updated.getCode())) {
            throw new RuntimeException("LeafCustomFeature with code '" + updated.getCode() + "' already exists");
        }

        existing.setCode(updated.getCode());
        existing.setDescription(updated.getDescription());
        existing.setAmount(updated.getAmount());
        return leafCustomFeatureRepository.save(existing);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        leafCustomFeatureRepository.deleteById(id);
    }
}
