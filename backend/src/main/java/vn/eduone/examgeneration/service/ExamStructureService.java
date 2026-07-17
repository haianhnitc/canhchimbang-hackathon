package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.dto.examstructure.BuildExamPlanRequestDTO;
import vn.eduone.examgeneration.dto.examstructure.BuildExamPlanResponseDTO;
import vn.eduone.examgeneration.dto.examstructure.ExamStructureResponseDTO;
import vn.eduone.examgeneration.entity.*;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamStructureService {

    private final ExamBlueprintService examBlueprintService;
    private final BlueprintSectionRuleService sectionRuleService;
    private final SectionSubjectConfigService subjectConfigService;
    private final SubjectQuestionTypeConfigService questionTypeConfigService;
    private final PromptTemplateService promptTemplateService;

    @Transactional(readOnly = true)
    public ExamStructureResponseDTO getStructure(Long blueprintId, boolean activeOnly) {
        ExamBlueprint blueprint = examBlueprintService.findById(blueprintId);
        List<BlueprintSectionRule> rules = sectionRuleService.findByBlueprintId(blueprintId, activeOnly);

        List<ExamStructureResponseDTO.SectionRuleDTO> sectionRules = rules.stream().map(rule -> {
            List<SectionSubjectConfig> subjects = subjectConfigService.findBySectionRule(rule.getId(), activeOnly);
            List<ExamStructureResponseDTO.SubjectDTO> subjectItems = subjects.stream().map(subject -> {
                List<SubjectQuestionTypeConfig> questionTypes = questionTypeConfigService
                        .findBySubjectConfig(subject.getId(), activeOnly);

                return ExamStructureResponseDTO.SubjectDTO.builder()
                        .subjectConfigId(subject.getId())
                        .code(subject.getCode())
                        .name(subject.getName())
                        .basePromptTemplateId(subject.getBasePromptTemplate().getId())
                        .basePromptTemplateCode(subject.getBasePromptTemplate().getCode())
                        .basePromptTemplateName(subject.getBasePromptTemplate().getName())
                        .displayOrder(subject.getDisplayOrder())
                        .practiceLeafCost(subject.getPracticeLeafCost())
                        .defaultSelected(subject.getDefaultSelected())
                        .active(subject.getActive())
                        .questionTypes(questionTypes.stream().map(q -> ExamStructureResponseDTO.QuestionTypeDTO.builder()
                                .id(q.getId())
                                .code(q.getCode())
                                .name(q.getName())
                                .promptTemplateId(q.getPromptTemplate().getId())
                                .promptTemplateCode(q.getPromptTemplate().getCode())
                                .promptTemplateName(q.getPromptTemplate().getName())
                                .displayOrder(q.getDisplayOrder())
                                .active(q.getActive())
                                .build()).toList())
                        .build();
            }).toList();

            return ExamStructureResponseDTO.SectionRuleDTO.builder()
                    .sectionRuleId(rule.getId())
                    .sectionId(rule.getSection().getId())
                    .sectionCode(rule.getSection().getCode())
                    .sectionName(rule.getSection().getName())
                    .sectionDescription(rule.getSection().getDescription())
                    .displayOrder(rule.getDisplayOrder())
                    .requiredSection(rule.getRequiredSection())
                    .minSubjectsToChoose(rule.getMinSubjectsToChoose())
                    .maxSubjectsToChoose(rule.getMaxSubjectsToChoose())
                    .fullQuestionCount(rule.getFullQuestionCount())
                    .placementQuestionCount(rule.getPlacementQuestionCount())
                    .active(rule.getActive())
                    .subjects(subjectItems)
                    .build();
        }).toList();

        return ExamStructureResponseDTO.builder()
                .blueprintId(blueprint.getId())
                .blueprintCode(blueprint.getCode())
                .blueprintName(blueprint.getName())
                .logoUrl(blueprint.getLogoUrl())
                .active(blueprint.getActive())
                .sectionRules(sectionRules)
                .build();
    }

    @Transactional(readOnly = true)
    public BuildExamPlanResponseDTO buildPlan(BuildExamPlanRequestDTO request) {
        if (request.getBlueprintId() == null) {
            throw new RuntimeException("blueprintId is required");
        }
        ExamGenerationOption option = request.getOption() == null ? ExamGenerationOption.FULL : request.getOption();
        ExamBlueprint blueprint = examBlueprintService.findById(request.getBlueprintId());
        List<BlueprintSectionRule> rules = sectionRuleService.findByBlueprintId(request.getBlueprintId(), true)
                .stream()
                .filter(
                        sectionRule -> request.getSectionSelections().stream().anyMatch(
                                selectedSection -> Objects.equals(selectedSection.getSectionRuleId(), sectionRule.getId())
                        )
                )
                .toList();

        Map<Long, List<Long>> selectedByRule = request.getSectionSelections().stream()
                .collect(Collectors.toMap(
                        BuildExamPlanRequestDTO.SectionSelectionDTO::getSectionRuleId,
                        it -> Optional.ofNullable(it.getSubjectConfigIds()).orElseGet(ArrayList::new),
                        (left, right) -> right,
                        HashMap::new));

        List<PromptRequest> prompts = new ArrayList<>();
        List<BuildExamPlanResponseDTO.PlanItemDTO> items = new ArrayList<>();

        for (BlueprintSectionRule rule : rules) {
            List<SectionSubjectConfig> activeSubjects = subjectConfigService.findBySectionRule(rule.getId(), true);
            Map<Long, SectionSubjectConfig> subjectById = activeSubjects.stream()
                    .collect(Collectors.toMap(SectionSubjectConfig::getId, Function.identity()));

            if (option == ExamGenerationOption.PRACTICE) {
                continue;
            }

            List<SectionSubjectConfig> picked = resolveSectionSelection(rule, activeSubjects, selectedByRule.get(rule.getId()), subjectById);
            int questionCount = option == ExamGenerationOption.PLACEMENT_TEST
                    ? safeInt(rule.getPlacementQuestionCount(), 0)
                    : safeInt(rule.getFullQuestionCount(), 0);

            for (SectionSubjectConfig subject : picked) {
                appendPrompt(prompts, items, rule, subject, questionCount);
            }
        }

        if (option == ExamGenerationOption.PRACTICE) {
            if (request.getPracticeSubjectConfigId() == null) {
                throw new RuntimeException("practiceSubjectConfigId is required for PRACTICE");
            }
            SectionSubjectConfig subject = subjectConfigService.findById(request.getPracticeSubjectConfigId());
            BlueprintSectionRule rule = subject.getSectionRule();
            appendPrompt(prompts, items, rule, subject, safeInt(rule.getFullQuestionCount(), 0));
        }

        int estimatedLeaves;
        if (option == ExamGenerationOption.PRACTICE && items.size() == 1) {
            SectionSubjectConfig subject = subjectConfigService.findById(items.getFirst().getSubjectConfigId());
            int practiceConfigured = safeInt(subject.getPracticeLeafCost(), 0);
            estimatedLeaves = practiceConfigured > 0 ? practiceConfigured : promptTemplateService.calculateLeafCost(prompts);
        } else {
            estimatedLeaves = promptTemplateService.calculateLeafCost(prompts);
        }

        return BuildExamPlanResponseDTO.builder()
                .blueprintId(blueprint.getId())
                .blueprintCode(blueprint.getCode())
                .option(option)
                .estimatedLeaves(estimatedLeaves)
                .prompts(prompts)
                .items(items)
                .build();
    }

    private List<SectionSubjectConfig> resolveSectionSelection(
            BlueprintSectionRule rule,
            List<SectionSubjectConfig> activeSubjects,
            List<Long> explicitIds,
            Map<Long, SectionSubjectConfig> subjectById) {

        List<SectionSubjectConfig> selected;
        if (explicitIds != null && !explicitIds.isEmpty()) {
            selected = explicitIds.stream()
                    .map(subjectById::get)
                    .filter(Objects::nonNull)
                    .toList();
        } else {
            selected = activeSubjects.stream()
                    .filter(subject -> Boolean.TRUE.equals(subject.getDefaultSelected()))
                    .toList();
        }

        int min = safeInt(rule.getMinSubjectsToChoose(), 1);
        int max = safeInt(rule.getMaxSubjectsToChoose(), min);

        if (selected.size() < min) {
            if (Boolean.TRUE.equals(rule.getRequiredSection())) {
                throw new RuntimeException("Section " + rule.getSection().getCode() + " requires at least " + min + " subject(s)");
            }
            if (selected.isEmpty()) {
                return selected;
            }
        }
        if (selected.size() > max) {
            throw new RuntimeException("Section " + rule.getSection().getCode() + " allows at most " + max + " subject(s)");
        }
        return selected;
    }

    private void appendPrompt(List<PromptRequest> prompts,
                              List<BuildExamPlanResponseDTO.PlanItemDTO> items,
                              BlueprintSectionRule rule,
                              SectionSubjectConfig subject,
                              int questionCount) {
        Map<String, String> params = new HashMap<>();
        params.put("total_questions", String.valueOf(questionCount));
        params.put("question_count", String.valueOf(questionCount));
        params.put("section_code", rule.getSection().getCode());
        params.put("subject_code", subject.getCode());

        List<SubjectQuestionTypeConfig> questionTypes = questionTypeConfigService.findBySubjectConfig(subject.getId(), true);
        if (!questionTypes.isEmpty()) {
            String codes = questionTypes.stream().map(SubjectQuestionTypeConfig::getCode).collect(Collectors.joining(","));
            params.put("question_type_codes", codes);
        }

        prompts.add(PromptRequest.builder()
                .promptTemplateId(subject.getBasePromptTemplate().getId())
                .sectionCode(rule.getSection().getCode())
                .subjectName(subject.getName())
                .params(params)
                .build());

        items.add(BuildExamPlanResponseDTO.PlanItemDTO.builder()
                .sectionRuleId(rule.getId())
                .sectionCode(rule.getSection().getCode())
                .sectionName(rule.getSection().getName())
                .subjectConfigId(subject.getId())
                .subjectCode(subject.getCode())
                .subjectName(subject.getName())
                .questionCount(questionCount)
                .estimatedLeaves(subject.getBasePromptTemplate().getLeafCost())
                .build());
    }

    private int safeInt(Integer value, int fallback) {
        return value == null ? fallback : value;
    }
}
