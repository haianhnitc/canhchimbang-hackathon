import Head from "next/head";
import { useState } from "react";
import CourseContent from "@/src/components/student/CourseContent";
import CourseOverview from "@/src/components/student/CourseOverview";
import CourseSidebar from "@/src/components/student/CourseSidebar";
import MascotIcon from "@/src/components/student/MascotIcon";
import MentorPanel from "@/src/components/student/MentorPanel";
import StudentLayout from "@/src/layouts/StudentLayout";
import type { CourseView } from "@/src/types/student";

export default function StudentCoursesPage() {
  const [view, setView] = useState<CourseView>("overview");
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);

  return <><Head>
    <title>
      Nhà báo 4.0
    </title>
  </Head>
    <StudentLayout className={`learning-frame ${view === "overview" ? "has-mentor" : ""} ${isSidebarOpen ? "" : "sidebar-collapsed"}`}>
      <CourseSidebar view={view} onViewChange={setView} isOpen={isSidebarOpen} onToggle={() => setIsSidebarOpen(current => !current)} />
      {view === "content" ? <CourseContent /> : <CourseOverview />}
      {view === "overview" && <MentorPanel />}
      <button className="floating-helper mobile-helper" aria-label="Mở trợ lý học tập"><MascotIcon />
      </button>
    </StudentLayout>
  </>;
}
