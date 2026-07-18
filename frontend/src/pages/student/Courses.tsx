import Head from "next/head";
import { useEffect, useMemo, useState } from "react";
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
import { useAuth } from "@/src/auth/AuthContext";
import { cs101CourseOutline } from "@/src/data/student/courseOutline";
import {
  calculateCourseProgress,
  readCourseProgress,
  resolveCourseItemStatuses,
  updateCourseProgress,
} from "@/src/data/student/courseProgressStorage";
import type { RecommendationData } from "@/src/data/student/courseProgressStorage";
import type { CourseView } from "@/src/types/student";

const totalCourseMaterials = cs101CourseOutline.reduce((total, lesson) => total + lesson.sectionTitles.length, 0);

export default function StudentCoursesPage() {
  const { accessToken, user } = useAuth();
  const [initialProgress] = useState(() => user ? readCourseProgress(user.id) : null);
  const [view, setView] = useState<CourseView>("overview");
  const [selectedLesson, setSelectedLesson] = useState(0);
  const [selectedMaterial, setSelectedMaterial] = useState<{ lessonIndex: number; sectionIndex: number } | null>(null);
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [introductionCompleted, setIntroductionCompleted] = useState(initialProgress?.introductionCompleted ?? false);
  const [surveyCompleted, setSurveyCompleted] = useState(initialProgress?.surveyCompleted ?? false);
  const [recommendation, setRecommendation] = useState<RecommendationData | undefined>(initialProgress?.recommendation);
  const [isFloatingChatOpen, setIsFloatingChatOpen] = useState(false);
  const [showRecommendationToast, setShowRecommendationToast] = useState(false);
  const [completedMaterials, setCompletedMaterials] = useState<string[]>(initialProgress?.completedMaterials ?? []);
  const [showCompletionPopup, setShowCompletionPopup] = useState(false);
  const completedGoals = { lesson: completedMaterials.length === totalCourseMaterials, survey: surveyCompleted };
  const resolvedStatuses = useMemo(
    () => resolveCourseItemStatuses(introductionCompleted, surveyCompleted, completedMaterials),
    [completedMaterials, introductionCompleted, surveyCompleted],
  );
  const courseProgress = calculateCourseProgress(introductionCompleted, surveyCompleted, completedMaterials);

  useEffect(() => {
    if (!user?.id) return;
    updateCourseProgress(user.id, {
      introductionCompleted,
      surveyCompleted,
      recommendationText: recommendation?.learner_profile ?? "",
      recommendation,
      completedMaterials,
      resolvedStatuses,
      progress: courseProgress,
    });
  }, [completedMaterials, courseProgress, introductionCompleted, recommendation, resolvedStatuses, surveyCompleted, user?.id]);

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
      <CourseSidebar view={view} onViewChange={setView} selectedLesson={selectedLesson} onLessonSelect={openLesson} onSectionSelect={(lessonIndex, sectionIndex) => setSelectedMaterial({ lessonIndex, sectionIndex })} completedGoals={completedGoals} resolvedStatuses={resolvedStatuses} progress={courseProgress} selectedMaterial={selectedMaterial} isOpen={isSidebarOpen} onToggle={() => setIsSidebarOpen(current => !current)} />
      {view === "survey" ? <PreCourseSurvey onBack={() => setView("overview")} onComplete={nextRecommendation => {
        setSurveyCompleted(true);
        setRecommendation(nextRecommendation);
        setShowRecommendationToast(true);
        setIsFloatingChatOpen(true);
        setView("overview");
      }} onNext={() => { setSelectedMaterial({ lessonIndex: 0, sectionIndex: 0 }); openLesson(2); }} accessToken={accessToken} userId={user?.id} /> : view === "content" ? <CourseContent selectedLesson={selectedLesson} selectedMaterial={selectedMaterial} introductionCompleted={introductionCompleted} onCompleteIntroduction={() => setIntroductionCompleted(true)} onOpenSurvey={() => setView("survey")} onCompleteMaterial={(lessonIndex, sectionIndex) => setCompletedMaterials(current => current.includes(`${lessonIndex}-${sectionIndex}`) ? current : [...current, `${lessonIndex}-${sectionIndex}`])} onOpenMaterial={(lessonIndex, sectionIndex) => { setSelectedMaterial({ lessonIndex, sectionIndex }); openLesson(lessonIndex + 2); }} onCourseComplete={() => setShowCompletionPopup(true)} /> : view === "live" ? <LiveSessions /> : <CourseOverview introductionCompleted={introductionCompleted} completedGoals={completedGoals} completedMaterials={completedMaterials} onOpenIntroduction={() => { setSelectedMaterial(null); openLesson(0); }} onOpenSurvey={() => setView("survey")} onOpenMaterial={(lessonIndex, sectionIndex) => { setSelectedMaterial({ lessonIndex, sectionIndex }); openLesson(lessonIndex + 2); }} />}
      {recommendation && (
        <div className="floating-mentor-chat" aria-live="polite">
          {showRecommendationToast && !isFloatingChatOpen && (
            <button className="floating-mentor-toast" type="button" onClick={() => { setIsFloatingChatOpen(true); setShowRecommendationToast(false); }}>
              <strong>Đã có gợi ý học tập mới</strong>
              <span>Nhấn để xem đề xuất cá nhân hóa</span>
            </button>
          )}
          {isFloatingChatOpen && (
            <RecommendationPanel recommendation={recommendation} userName={user?.name ?? "em"} onClose={() => setIsFloatingChatOpen(false)} />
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
