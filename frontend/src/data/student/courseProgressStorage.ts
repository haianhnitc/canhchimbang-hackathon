import { cs101CourseOutline } from "./courseOutline";

export const CURRENT_STUDENT_COURSE_ID = "cs101-python";
export const STUDY_TIME_GOAL_SECONDS = 10 * 60 * 60;

const STORAGE_VERSION = 1;
const STORAGE_PREFIX = "eduone-course-progress";

export type ResolvedCourseItemStatus = "complete" | "plain" | "locked";
export type StoredSurveyAnswer = string | string[];

export interface RecommendationStudyStage {
  stage: string;
  duration_weeks: number;
  topics: string[];
  goal: string;
}

export interface RecommendationData {
  learner_profile: string;
  weekly_study_hours?: number;
  estimated_completion_weeks?: number;
  study_plan: RecommendationStudyStage[];
  recommended_projects: string[];
  focus_topics: string[];
}

export interface StoredSurveyDraft {
  answers: Record<string, StoredSurveyAnswer>;
  activeGroup: number;
  furthestGroup: number;
  isComplete: boolean;
  answeredCount: number;
  progress: number;
}

export interface StoredCourseProgress {
  version: number;
  introductionCompleted: boolean;
  surveyCompleted: boolean;
  recommendationText: string;
  recommendation?: RecommendationData;
  completedMaterials: string[];
  resolvedStatuses: Record<string, ResolvedCourseItemStatus>;
  progress: number;
  studyTimeSeconds: number;
  surveyDraft?: StoredSurveyDraft;
}

const materialKeys = cs101CourseOutline.flatMap((lesson, lessonIndex) =>
  lesson.sectionTitles.map((_, sectionIndex) => `${lessonIndex}-${sectionIndex}`),
);
const validMaterialKeys = new Set(materialKeys);
export const totalCourseProgressItems = materialKeys.length + 2;

function isRecord(value: unknown): value is Record<string, unknown> {
  return Boolean(value) && typeof value === "object" && !Array.isArray(value);
}

function clampPercentage(value: unknown) {
  return typeof value === "number" && Number.isFinite(value)
    ? Math.min(100, Math.max(0, Math.round(value)))
    : 0;
}

function sanitizeStudyTimeSeconds(value: unknown) {
  return typeof value === "number" && Number.isFinite(value)
    ? Math.max(0, Math.floor(value))
    : 0;
}

function sanitizeCompletedMaterials(value: unknown) {
  if (!Array.isArray(value)) return [];
  return [...new Set(value.filter((item): item is string => typeof item === "string" && (/^\d+-\d+$/.test(item) || validMaterialKeys.has(item))))];
}

function sanitizeSurveyDraft(value: unknown): StoredSurveyDraft | undefined {
  if (!isRecord(value) || !isRecord(value.answers)) return undefined;

  const answers = Object.fromEntries(
    Object.entries(value.answers).filter((entry): entry is [string, StoredSurveyAnswer] => {
      const answer = entry[1];
      return typeof answer === "string" || Array.isArray(answer) && answer.every(item => typeof item === "string");
    }),
  );

  return {
    answers,
    activeGroup: typeof value.activeGroup === "number" ? Math.max(0, Math.floor(value.activeGroup)) : 0,
    furthestGroup: typeof value.furthestGroup === "number" ? Math.max(0, Math.floor(value.furthestGroup)) : 0,
    isComplete: value.isComplete === true,
    answeredCount: typeof value.answeredCount === "number" ? Math.max(0, Math.floor(value.answeredCount)) : 0,
    progress: clampPercentage(value.progress),
  };
}

function sanitizeStringList(value: unknown) {
  if (!Array.isArray(value)) return [];
  return [...new Set(value
    .filter((item): item is string => typeof item === "string")
    .map(item => item.trim())
    .filter(Boolean))];
}

function sanitizePositiveNumber(value: unknown, maximum: number) {
  return typeof value === "number" && Number.isFinite(value) && value > 0
    ? Math.min(value, maximum)
    : undefined;
}

export function sanitizeRecommendationData(value: unknown): RecommendationData | undefined {
  if (!isRecord(value)) return undefined;
  const learnerProfile = typeof value.learner_profile === "string" ? value.learner_profile.trim() : "";
  const studyPlan = Array.isArray(value.study_plan)
    ? value.study_plan.flatMap(stage => {
      if (!isRecord(stage)) return [];
      const stageName = typeof stage.stage === "string" ? stage.stage.trim() : "";
      const goal = typeof stage.goal === "string" ? stage.goal.trim() : "";
      if (!stageName && !goal) return [];
      return [{
        stage: stageName,
        duration_weeks: Math.round(sanitizePositiveNumber(stage.duration_weeks, 52) ?? 0),
        topics: sanitizeStringList(stage.topics),
        goal,
      }];
    })
    : [];
  const recommendedProjects = sanitizeStringList(value.recommended_projects);
  const focusTopics = sanitizeStringList(value.focus_topics);

  if (!learnerProfile && studyPlan.length === 0 && recommendedProjects.length === 0 && focusTopics.length === 0) return undefined;
  return {
    learner_profile: learnerProfile,
    weekly_study_hours: sanitizePositiveNumber(value.weekly_study_hours, 168),
    estimated_completion_weeks: sanitizePositiveNumber(value.estimated_completion_weeks, 520),
    study_plan: studyPlan,
    recommended_projects: recommendedProjects,
    focus_topics: focusTopics,
  };
}

export function calculateCourseProgress(introductionCompleted: boolean, surveyCompleted: boolean, completedMaterials: string[]) {
  const completedCount = Number(introductionCompleted) + Number(surveyCompleted) + sanitizeCompletedMaterials(completedMaterials).length;
  return Math.round((completedCount / totalCourseProgressItems) * 100);
}

export function resolveCourseItemStatuses(introductionCompleted: boolean, surveyCompleted: boolean, completedMaterials: string[]) {
  const completed = new Set(sanitizeCompletedMaterials(completedMaterials));
  const statuses: Record<string, ResolvedCourseItemStatus> = {
    overview: introductionCompleted ? "complete" : "plain",
    "survey-item": surveyCompleted ? "complete" : "plain",
  };

  cs101CourseOutline.forEach((lesson, lessonIndex) => {
    lesson.sectionTitles.forEach((_, sectionIndex) => {
      const itemId = `lesson-${lessonIndex + 1}-section-${sectionIndex + 1}`;
      const materialKey = `${lessonIndex}-${sectionIndex}`;
      const previousLesson = cs101CourseOutline[lessonIndex - 1];
      const isAvailable = surveyCompleted && (
        lessonIndex === 0 && sectionIndex === 0
        || sectionIndex > 0 && completed.has(`${lessonIndex}-${sectionIndex - 1}`)
        || sectionIndex === 0 && Boolean(previousLesson && completed.has(`${lessonIndex - 1}-${previousLesson.sectionTitles.length - 1}`))
      );
      statuses[itemId] = completed.has(materialKey) ? "complete" : isAvailable ? "plain" : "locked";
    });
  });

  return statuses;
}

function createCourseProgress(value?: Partial<StoredCourseProgress>): StoredCourseProgress {
  const introductionCompleted = value?.introductionCompleted === true;
  const surveyCompleted = value?.surveyCompleted === true;
  const completedMaterials = sanitizeCompletedMaterials(value?.completedMaterials);
  const recommendationText = typeof value?.recommendationText === "string" ? value.recommendationText : "";
  const recommendation = sanitizeRecommendationData(value?.recommendation)
    ?? (recommendationText ? { learner_profile: recommendationText, study_plan: [], recommended_projects: [], focus_topics: [] } : undefined);

  return {
    version: STORAGE_VERSION,
    introductionCompleted,
    surveyCompleted,
    recommendationText: recommendation?.learner_profile || recommendationText,
    recommendation,
    completedMaterials,
    resolvedStatuses: value?.resolvedStatuses ?? resolveCourseItemStatuses(introductionCompleted, surveyCompleted, completedMaterials),
    progress: value?.progress === undefined ? calculateCourseProgress(introductionCompleted, surveyCompleted, completedMaterials) : clampPercentage(value.progress),
    studyTimeSeconds: sanitizeStudyTimeSeconds(value?.studyTimeSeconds),
    surveyDraft: sanitizeSurveyDraft(value?.surveyDraft),
  };
}

export function getCourseProgressStorageKey(userId: string, courseId = CURRENT_STUDENT_COURSE_ID) {
  return `${STORAGE_PREFIX}:v${STORAGE_VERSION}:${userId}:${courseId}`;
}

export function readCourseProgress(userId: string, courseId = CURRENT_STUDENT_COURSE_ID) {
  try {
    const rawValue = window.localStorage.getItem(getCourseProgressStorageKey(userId, courseId));
    if (!rawValue) return createCourseProgress();
    const parsed: unknown = JSON.parse(rawValue);
    return isRecord(parsed) ? createCourseProgress(parsed as Partial<StoredCourseProgress>) : createCourseProgress();
  } catch {
    return createCourseProgress();
  }
}

export function updateCourseProgress(userId: string, updates: Partial<StoredCourseProgress>, courseId = CURRENT_STUDENT_COURSE_ID) {
  try {
    const nextProgress = createCourseProgress({ ...readCourseProgress(userId, courseId), ...updates });
    window.localStorage.setItem(getCourseProgressStorageKey(userId, courseId), JSON.stringify(nextProgress));
    return nextProgress;
  } catch {
    return undefined;
  }
}
