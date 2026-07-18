import Head from "next/head";
import { useState } from "react";
import CourseContent from "@/src/components/student/CourseContent";
import CourseOverview from "@/src/components/student/CourseOverview";
import CourseSidebar from "@/src/components/student/CourseSidebar";
import LiveSessions from "@/src/components/student/LiveSessions";
import MascotIcon from "@/src/components/student/MascotIcon";
import MentorPanel from "@/src/components/student/MentorPanel";
import StudentLayout from "@/src/layouts/StudentLayout";
import type { CourseView } from "@/src/types/student";

export default function StudentCoursesPage() {
  const [view, setView] = useState<CourseView>("overview");
  const [selectedLesson, setSelectedLesson] = useState(0);
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);

  const openLesson = (index: number) => {
    setSelectedLesson(index);
    setView("content");
  };

  return <><Head>
    <title>EduOne</title>
  </Head>
    <StudentLayout className={`learning-frame ${view === "overview" ? "has-mentor" : ""} ${isSidebarOpen ? "" : "sidebar-collapsed"}`}>
      <CourseSidebar view={view} onViewChange={setView} selectedLesson={selectedLesson} onLessonSelect={openLesson} isOpen={isSidebarOpen} onToggle={() => setIsSidebarOpen(current => !current)} />
      {view === "content" ? <CourseContent selectedLesson={selectedLesson} onLessonSelect={openLesson} /> : view === "live" ? <LiveSessions /> : <CourseOverview />}
      {view === "overview" && <MentorPanel />}
      <button className="floating-helper mobile-helper" aria-label="Mở trợ lý học tập"><MascotIcon />
      </button>
    </StudentLayout>
  </>;
}
