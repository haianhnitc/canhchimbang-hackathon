import Head from "next/head";
import { useEffect, useMemo, useRef, useState } from "react";
import { MessageFilled } from "@ant-design/icons";
import CourseContent from "@/src/components/student/CourseContent";
import CourseCompletionModal from "@/src/components/student/CourseCompletionModal";
import CourseOverview from "@/src/components/student/CourseOverview";
import CourseSidebar from "@/src/components/student/CourseSidebar";
import LiveSessions from "@/src/components/student/LiveSessions";
import MascotIcon from "@/src/components/student/MascotIcon";
import PreCourseSurvey from "@/src/components/student/PreCourseSurvey";
import RecommendationPanel from "@/src/components/student/RecommendationPanel";
import StudentLayout from "@/src/layouts/StudentLayout";
import { API_BASE_URL, useAuth } from "@/src/auth/AuthContext";
import {
  readCourseProgress,
  updateCourseProgress,
} from "@/src/data/student/courseProgressStorage";
import type { RecommendationData } from "@/src/data/student/courseProgressStorage";
import type { QuizCoachFeedback } from "@/src/data/student/quizRecommendationMock";
import type { CourseView } from "@/src/types/student";
import type { LessonResponse } from "@/src/types/teacher";

export default function StudentCoursesPage() {
  const { accessToken, user, isLoading: isAuthLoading } = useAuth();
  const [initialProgress] = useState(() => user ? readCourseProgress(user.id) : null);
  const [view, setView] = useState<CourseView>("overview");
  const [selectedLesson, setSelectedLesson] = useState(0);
  const [selectedMaterial, setSelectedMaterial] = useState<{ lessonIndex: number; sectionIndex: number } | null>(null);
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [introductionCompleted, setIntroductionCompleted] = useState(initialProgress?.introductionCompleted ?? false);
  const [surveyCompleted, setSurveyCompleted] = useState(initialProgress?.surveyCompleted ?? false);
  const [recommendation, setRecommendation] = useState<RecommendationData | undefined>(initialProgress?.recommendation);
  const [quizFeedback, setQuizFeedback] = useState<QuizCoachFeedback | null>(null);
  const [isFloatingChatOpen, setIsFloatingChatOpen] = useState(false);
  const [showRecommendationToast, setShowRecommendationToast] = useState(false);
  const [completedMaterials, setCompletedMaterials] = useState<string[]>(initialProgress?.completedMaterials ?? []);
  const [studyTimeSeconds, setStudyTimeSeconds] = useState(initialProgress?.studyTimeSeconds ?? 0);
  const studyTimeSecondsRef = useRef(studyTimeSeconds);
  const [showCompletionPopup, setShowCompletionPopup] = useState(false);
  const [lessons, setLessons] = useState<LessonResponse[]>([]);
  const [isLessonsLoading, setIsLessonsLoading] = useState(true);
  const [lessonsError, setLessonsError] = useState("");
  const totalCourseMaterials = useMemo(() => lessons.reduce((total, lesson) => total + lesson.sections.length, 0), [lessons]);
  const completedGoals = { lesson: totalCourseMaterials > 0 && completedMaterials.length >= totalCourseMaterials, survey: surveyCompleted };
  const resolvedStatuses = useMemo(
    () => {
      const completed = new Set(completedMaterials);
      const statuses: Record<string, "complete" | "plain" | "locked"> = { overview: introductionCompleted ? "complete" : "plain", "survey-item": surveyCompleted ? "complete" : "plain" };
      lessons.forEach((lesson, lessonIndex) => lesson.sections.forEach((_, sectionIndex) => {
        const key = `${lessonIndex}-${sectionIndex}`;
        const previousLesson = lessons[lessonIndex - 1];
        const available = surveyCompleted && (lessonIndex === 0 && sectionIndex === 0 || sectionIndex > 0 && completed.has(`${lessonIndex}-${sectionIndex - 1}`) || sectionIndex === 0 && Boolean(previousLesson && completed.has(`${lessonIndex - 1}-${previousLesson.sections.length - 1}`)));
        statuses[`lesson-${lessonIndex + 1}-section-${sectionIndex + 1}`] = completed.has(key) ? "complete" : available ? "plain" : "locked";
      }));
      return statuses;
    },
    [completedMaterials, introductionCompleted, lessons, surveyCompleted],
  );
  const courseProgress = Math.round((Number(introductionCompleted) + Number(surveyCompleted) + completedMaterials.length) / Math.max(1, totalCourseMaterials + 2) * 100);

  useEffect(() => {
    if (!user?.id) return;

    let lastTimestamp = Date.now();
    let remainderMilliseconds = 0;
    let wasVisible = !document.hidden;

    const saveStudyTime = () => {
      updateCourseProgress(user.id, { studyTimeSeconds: studyTimeSecondsRef.current });
    };
    const updateStudyTime = () => {
      const now = Date.now();
      if (wasVisible) {
        remainderMilliseconds += now - lastTimestamp;
        const elapsedSeconds = Math.floor(remainderMilliseconds / 1000);
        if (elapsedSeconds > 0) {
          remainderMilliseconds -= elapsedSeconds * 1000;
          studyTimeSecondsRef.current += elapsedSeconds;
          setStudyTimeSeconds(studyTimeSecondsRef.current);
        }
      }
      lastTimestamp = now;
      wasVisible = !document.hidden;
    };
    const handleVisibilityChange = () => {
      updateStudyTime();
      if (document.hidden) saveStudyTime();
    };
    const handleBeforeUnload = () => {
      updateStudyTime();
      saveStudyTime();
    };

    const timerId = window.setInterval(updateStudyTime, 1000);
    const saveTimerId = window.setInterval(saveStudyTime, 15000);
    document.addEventListener("visibilitychange", handleVisibilityChange);
    window.addEventListener("beforeunload", handleBeforeUnload);

    return () => {
      updateStudyTime();
      saveStudyTime();
      window.clearInterval(timerId);
      window.clearInterval(saveTimerId);
      document.removeEventListener("visibilitychange", handleVisibilityChange);
      window.removeEventListener("beforeunload", handleBeforeUnload);
    };
  }, [user?.id]);

  useEffect(() => {
    if (isAuthLoading) return;
    const controller = new AbortController();
    const loadLessons = async () => {
      if (!accessToken) {
        setIsLessonsLoading(false);
        setLessonsError("Không tìm thấy phiên đăng nhập để tải nội dung khóa học.");
        return;
      }
      setIsLessonsLoading(true);
      setLessonsError("");
      try {
        const response = await fetch(`${API_BASE_URL}/lessons`, { headers: { "Accept": "application/json", "Authorization": `Bearer ${accessToken}` }, signal: controller.signal });
        if (!response.ok) throw new Error(response.status === 401 ? "Phiên đăng nhập đã hết hạn." : "Không thể tải nội dung khóa học.");
        const result = await response.json() as LessonResponse[];
        if (!Array.isArray(result)) throw new Error("Dữ liệu bài học không đúng định dạng.");
        setLessons(result);
      } catch (error) {
        if (error instanceof DOMException && error.name === "AbortError") return;
        setLessonsError(error instanceof Error ? error.message : "Không thể tải nội dung khóa học.");
      } finally {
        if (!controller.signal.aborted) setIsLessonsLoading(false);
      }
    };
    void loadLessons();
    return () => controller.abort();
  }, [accessToken, isAuthLoading]);

  useEffect(() => {
    if (!user?.id) return;
    if (isLessonsLoading) return;
    updateCourseProgress(user.id, {
      introductionCompleted,
      surveyCompleted,
      recommendationText: recommendation?.learner_profile ?? "",
      recommendation,
      completedMaterials,
      resolvedStatuses,
      progress: courseProgress,
    });
  }, [completedMaterials, courseProgress, introductionCompleted, isLessonsLoading, recommendation, resolvedStatuses, surveyCompleted, user?.id]);

  useEffect(() => {
    if (!showRecommendationToast) return;
    const timeoutId = window.setTimeout(() => setShowRecommendationToast(false), 5000);
    return () => window.clearTimeout(timeoutId);
  }, [showRecommendationToast]);

  useEffect(() => {
    if (!isFloatingChatOpen) return;
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === "Escape") setIsFloatingChatOpen(false);
    };
    window.addEventListener("keydown", closeOnEscape);
    return () => window.removeEventListener("keydown", closeOnEscape);
  }, [isFloatingChatOpen]);

  const openLesson = (index: number) => {
    setSelectedLesson(index);
    setView("content");
  };

  return <><Head>
    <title>EduOne</title>
  </Head>
    <StudentLayout className={`learning-frame ${view === "survey" ? "survey-view" : ""} ${isSidebarOpen ? "" : "sidebar-collapsed"}`}>
      <CourseSidebar lessons={lessons} view={view} onViewChange={setView} selectedLesson={selectedLesson} onLessonSelect={openLesson} onSectionSelect={(lessonIndex, sectionIndex) => setSelectedMaterial({ lessonIndex, sectionIndex })} completedGoals={completedGoals} resolvedStatuses={resolvedStatuses} progress={courseProgress} studyTimeSeconds={studyTimeSeconds} selectedMaterial={selectedMaterial} isOpen={isSidebarOpen} onToggle={() => setIsSidebarOpen(current => !current)} />
      {view === "survey" ? <PreCourseSurvey onBack={() => setView("overview")} onComplete={nextRecommendation => {
        setSurveyCompleted(true);
        setRecommendation(nextRecommendation);
        setShowRecommendationToast(true);
        setIsFloatingChatOpen(true);
        setView("overview");
      }} onNext={() => { if (lessons[0]?.sections[0]) { setSelectedMaterial({ lessonIndex: 0, sectionIndex: 0 }); openLesson(2); } }} accessToken={accessToken} userId={user?.id} /> : view === "content" ? <CourseContent lessons={lessons} userId={user?.id} selectedLesson={selectedLesson} selectedMaterial={selectedMaterial} introductionCompleted={introductionCompleted} onCompleteIntroduction={() => setIntroductionCompleted(true)} onOpenSurvey={() => setView("survey")} onCompleteMaterial={(lessonIndex, sectionIndex) => setCompletedMaterials(current => current.includes(`${lessonIndex}-${sectionIndex}`) ? current : [...current, `${lessonIndex}-${sectionIndex}`])} onOpenMaterial={(lessonIndex, sectionIndex) => { setSelectedMaterial({ lessonIndex, sectionIndex }); openLesson(lessonIndex + 2); }} onCourseComplete={() => setShowCompletionPopup(true)} onQuizFeedback={feedback => { setQuizFeedback(feedback); if (feedback) { setShowRecommendationToast(true); setIsFloatingChatOpen(true); } }} /> : view === "live" ? <LiveSessions /> : <CourseOverview lessons={lessons} isLoading={isLessonsLoading} error={lessonsError} introductionCompleted={introductionCompleted} completedGoals={completedGoals} completedMaterials={completedMaterials} onOpenIntroduction={() => { setSelectedMaterial(null); openLesson(0); }} onOpenSurvey={() => setView("survey")} onOpenMaterial={(lessonIndex, sectionIndex) => { setSelectedMaterial({ lessonIndex, sectionIndex }); openLesson(lessonIndex + 2); }} />}
      {(recommendation || quizFeedback) && (
        <div className="floating-mentor-chat" aria-live="polite">
          {showRecommendationToast && !isFloatingChatOpen && (
            <button className="floating-mentor-toast" type="button" onClick={() => { setIsFloatingChatOpen(true); setShowRecommendationToast(false); }}>
              <strong>{quizFeedback ? "Mentor đã phân tích kết quả Quiz" : "Đã có gợi ý học tập mới"}</strong>
              <span>{quizFeedback ? "Nhấn để xem nội dung cần ôn lại" : "Nhấn để xem đề xuất cá nhân hóa"}</span>
            </button>
          )}
          {isFloatingChatOpen && (
            <RecommendationPanel recommendation={recommendation} quizFeedback={quizFeedback} userName={user?.name ?? "em"} onClose={() => setIsFloatingChatOpen(false)} />
          )}
          <button
            className="floating-helper"
            type="button"
            aria-label="Mở trợ lý học tập"
            aria-expanded={isFloatingChatOpen}
            onClick={() => {
              setIsFloatingChatOpen(current => !current);
              setShowRecommendationToast(false);
            }}
          >
            <span className="floating-helper-icon"><MascotIcon /></span>
            <MessageFilled className="floating-helper-message" />
          </button>
        </div>
      )}
    </StudentLayout>
    <CourseCompletionModal open={showCompletionPopup} onBackHome={() => { setShowCompletionPopup(false); setSelectedMaterial(null); setView("overview"); }} />
  </>;
}
