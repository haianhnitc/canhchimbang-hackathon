import Head from "next/head";
import { useState } from "react";
import CourseContent from "@/src/components/student/CourseContent";
import CourseCompletionModal from "@/src/components/student/CourseCompletionModal";
import CourseOverview from "@/src/components/student/CourseOverview";
import CourseSidebar from "@/src/components/student/CourseSidebar";
import LiveSessions from "@/src/components/student/LiveSessions";
import MascotIcon from "@/src/components/student/MascotIcon";
import MentorPanel from "@/src/components/student/MentorPanel";
import PreCourseSurvey from "@/src/components/student/PreCourseSurvey";
import StudentLayout from "@/src/layouts/StudentLayout";
import { cs101CourseOutline } from "@/src/data/student/courseOutline";
import type { CourseView } from "@/src/types/student";

const totalCourseMaterials = cs101CourseOutline.reduce((total, lesson) => total + lesson.sectionTitles.length, 0);

export default function StudentCoursesPage() {
  const [view, setView] = useState<CourseView>("overview");
  const [selectedLesson, setSelectedLesson] = useState(0);
  const [selectedMaterial, setSelectedMaterial] = useState<{ lessonIndex: number; sectionIndex: number } | null>(null);
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [introductionCompleted, setIntroductionCompleted] = useState(false);
  const [surveyCompleted, setSurveyCompleted] = useState(false);
  const [completedMaterials, setCompletedMaterials] = useState<string[]>([]);
  const [showCompletionPopup, setShowCompletionPopup] = useState(false);
  const completedGoals = { lesson: completedMaterials.length === totalCourseMaterials, survey: surveyCompleted };

  const openLesson = (index: number) => {
    setSelectedLesson(index);
    setView("content");
  };

  return <><Head>
    <title>EduOne</title>
  </Head>
    <StudentLayout className={`learning-frame ${view === "overview" ? "has-mentor" : ""} ${view === "survey" ? "survey-view" : ""} ${isSidebarOpen ? "" : "sidebar-collapsed"}`}>
      <CourseSidebar view={view} onViewChange={setView} selectedLesson={selectedLesson} onLessonSelect={openLesson} onSectionSelect={(lessonIndex, sectionIndex) => setSelectedMaterial({ lessonIndex, sectionIndex })} introductionCompleted={introductionCompleted} completedGoals={completedGoals} completedMaterials={completedMaterials} selectedMaterial={selectedMaterial} isOpen={isSidebarOpen} onToggle={() => setIsSidebarOpen(current => !current)} />
      {view === "survey" ? <PreCourseSurvey onBack={() => setView("overview")} onComplete={() => setSurveyCompleted(true)} onNext={() => { setSelectedMaterial({ lessonIndex: 0, sectionIndex: 0 }); openLesson(2); }} /> : view === "content" ? <CourseContent selectedLesson={selectedLesson} selectedMaterial={selectedMaterial} introductionCompleted={introductionCompleted} onCompleteIntroduction={() => setIntroductionCompleted(true)} onOpenSurvey={() => setView("survey")} onCompleteMaterial={(lessonIndex, sectionIndex) => setCompletedMaterials(current => current.includes(`${lessonIndex}-${sectionIndex}`) ? current : [...current, `${lessonIndex}-${sectionIndex}`])} onOpenMaterial={(lessonIndex, sectionIndex) => { setSelectedMaterial({ lessonIndex, sectionIndex }); openLesson(lessonIndex + 2); }} onCourseComplete={() => setShowCompletionPopup(true)} /> : view === "live" ? <LiveSessions /> : <CourseOverview introductionCompleted={introductionCompleted} completedGoals={completedGoals} completedMaterials={completedMaterials} onOpenIntroduction={() => { setSelectedMaterial(null); openLesson(0); }} onOpenSurvey={() => setView("survey")} onOpenMaterial={(lessonIndex, sectionIndex) => { setSelectedMaterial({ lessonIndex, sectionIndex }); openLesson(lessonIndex + 2); }} />}
      {view === "overview" && <MentorPanel />}
      <button className="floating-helper mobile-helper" aria-label="Mở trợ lý học tập"><MascotIcon />
      </button>
    </StudentLayout>
    <CourseCompletionModal open={showCompletionPopup} onBackHome={() => { setShowCompletionPopup(false); setSelectedMaterial(null); setView("overview"); }} />
  </>;
}
