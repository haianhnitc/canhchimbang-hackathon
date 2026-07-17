package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.dto.systemconfig.ProviderOptionDTO;
import vn.eduone.examgeneration.dto.systemconfig.SystemConfigResponseDTO;
import vn.eduone.examgeneration.dto.systemconfig.UpdateSystemConfigRequestDTO;
import vn.eduone.examgeneration.entity.SystemConfig;
import vn.eduone.examgeneration.llm.ExamGenerationLlmClient;
import vn.eduone.examgeneration.llm.ExamGenerationLlmProperties;
import vn.eduone.examgeneration.repository.SystemConfigRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SystemConfigService {

    private final SystemConfigRepository systemConfigRepository;
    private final ExamGenerationLlmProperties llmProperties;
    private final List<ExamGenerationLlmClient> llmClients;

    @Transactional(readOnly = true)
    public SystemConfigResponseDTO getSystemConfig() {
        SystemConfig config = systemConfigRepository.findAll().stream().findFirst().orElse(null);
        ActiveLlmConfig active = resolveActiveLlmConfig();
        return toResponse(config, active);
    }

    @Transactional
    public SystemConfigResponseDTO updateSystemConfig(UpdateSystemConfigRequestDTO request) {
        String provider = llmProperties.getProvider().name();
        String model = normalizeModel(request.getLlmTextModel());

        ExamGenerationLlmClient client = getClientMap().get(provider);
        if (client == null) {
            throw new RuntimeException("No LLM client configured for provider: " + provider);
        }
        if (!client.getSupportedTextModels().contains(model)) {
            throw new RuntimeException("Unsupported model '" + request.getLlmTextModel() + "' for provider " + provider);
        }

        SystemConfig config = systemConfigRepository.findAll().stream().findFirst()
                .orElseGet(SystemConfig::new);
        config.setLlmProvider(provider);
        config.setLlmTextModel(model);
        SystemConfig saved = systemConfigRepository.save(config);
        return toResponse(saved, ActiveLlmConfig.builder()
                .provider(saved.getLlmProvider())
                .textModel(saved.getLlmTextModel())
                .build());
    }

    @Transactional(readOnly = true)
    public ActiveLlmConfig resolveActiveLlmConfig() {
        SystemConfig saved = systemConfigRepository.findAll().stream().findFirst().orElse(null);

        String provider = llmProperties.getProvider().name();
        ExamGenerationLlmClient client = resolveClient(provider);

        String model = saved != null && saved.getLlmTextModel() != null
                ? normalizeModel(saved.getLlmTextModel())
                : normalizeModel(client.getDefaultTextModel());

        if (!client.getSupportedTextModels().contains(model)) {
            model = normalizeModel(client.getDefaultTextModel());
        }

        return ActiveLlmConfig.builder()
                .provider(provider)
                .textModel(model)
                .build();
    }

    private SystemConfigResponseDTO toResponse(SystemConfig config, ActiveLlmConfig active) {
        return SystemConfigResponseDTO.builder()
                .id(config != null ? config.getId() : null)
                .llmProvider(active.getProvider())
                .llmTextModel(active.getTextModel())
                .providerOptions(buildProviderOptions())
                .updatedAt(config != null ? config.getUpdatedAt() : null)
                .build();
    }

    @Transactional(readOnly = true)
    public ExamGenerationLlmClient resolveClient(String provider) {
        String resolvedProvider = provider != null ? provider.trim() : null;
        if (resolvedProvider == null || resolvedProvider.isBlank()) {
            resolvedProvider = llmProperties.getProvider().name();
        }
        ExamGenerationLlmClient client = getClientMap().get(resolvedProvider);
        if (client == null) {
            throw new RuntimeException("No LLM client configured for provider: " + resolvedProvider);
        }
        return client;
    }

    @Transactional(readOnly = true)
    public ExamGenerationLlmClient findClient(String provider) {
        String resolvedProvider = provider != null ? provider.trim() : null;
        if (resolvedProvider == null || resolvedProvider.isBlank()) {
            return null;
        }
        return getClientMap().get(resolvedProvider);
    }

    private List<ProviderOptionDTO> buildProviderOptions() {
        return llmClients.stream()
                .sorted(Comparator.comparing(ExamGenerationLlmClient::getProviderKey))
                .map(client -> ProviderOptionDTO.builder()
                        .provider(client.getProviderKey())
                        .label(client.getProviderLabel())
                        .supportedModels(client.getSupportedTextModels())
                        .build())
                .toList();
    }

    private Map<String, ExamGenerationLlmClient> getClientMap() {
        return llmClients.stream()
                .collect(Collectors.toMap(ExamGenerationLlmClient::getProviderKey, Function.identity()));
    }

    private String normalizeModel(String value) {
        return value == null ? null : value.trim();
    }
}
