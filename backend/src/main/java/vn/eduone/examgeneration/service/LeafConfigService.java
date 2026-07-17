package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.LeafConfig;
import vn.eduone.examgeneration.entity.SubscriptionPlan;
import vn.eduone.examgeneration.repository.LeafConfigRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LeafConfigService {

    private final LeafConfigRepository leafConfigRepository;

    @Transactional(readOnly = true)
    public List<LeafConfig> findAll() {
        return leafConfigRepository.findAll();
    }

    @Transactional(readOnly = true)
    public LeafConfig findById(Long id) {
        return leafConfigRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("LeafConfig not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public LeafConfig findByPlan(SubscriptionPlan plan) {
        return leafConfigRepository.findBySubscriptionPlanAndActive(plan, true)
                .orElseThrow(() -> new RuntimeException(
                        "No active LeafConfig found for plan: " + plan));
    }

    @Transactional
    public LeafConfig save(LeafConfig config) {
        if (config.getId() == null &&
                leafConfigRepository.findBySubscriptionPlan(config.getSubscriptionPlan()).isPresent()) {
            throw new RuntimeException(
                    "LeafConfig already exists for plan: " + config.getSubscriptionPlan());
        }
        return leafConfigRepository.save(config);
    }

    @Transactional
    public LeafConfig update(Long id, LeafConfig updated) {
        LeafConfig existing = findById(id);
        existing.setDailyLeafAllowance(updated.getDailyLeafAllowance());
        existing.setLeafCostPerPrompt(updated.getLeafCostPerPrompt());
        existing.setBonusLeafPerTopup(updated.getBonusLeafPerTopup());
        existing.setActive(updated.getActive());
        return leafConfigRepository.save(existing);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        leafConfigRepository.deleteById(id);
    }
}
