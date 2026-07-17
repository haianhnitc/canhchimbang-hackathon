import { lessonNavigation } from "@/src/data/student/mockData";
import type { CourseView } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

export default function CourseSidebar({ view, onViewChange }: { view:CourseView; onViewChange:(view:CourseView)=>void }) {
  return (
    <aside className="course-sidebar">
      <CourseArtwork kind="news" compact/>
      <div className="time-strip"><span>⏱ Thời gian học</span><strong>04 : 00</strong></div>
      <h2>Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI</h2>
      <p className="muted">Hết hạn: 14/08/2026, 11:29</p>
      <div className="sidebar-progress-label">Tiến độ: 5%</div><div className="progress-track"><span style={{ width:"5%" }}/></div>
      <div className="goal-box"><div><span>Hoàn thành 1/4 mục tiêu</span><b>›</b></div><div className="goal-dots"><i/><i/><i className="done"/><i/></div></div>
      <nav className="course-nav" aria-label="Điều hướng khóa học">
        <button className={view === "overview" ? "active" : ""} onClick={() => onViewChange("overview")}>Trang chủ khóa học</button>
        <button>Phiên học trực tuyến</button><div className="nav-title">Nội dung <span>⌄</span></div>
        {lessonNavigation.map((lesson,index) => <button key={lesson} className={view === "content" && index === 0 ? "selected" : ""} onClick={() => onViewChange("content")}><span>{lesson}</span><b>›</b></button>)}
      </nav>
    </aside>
  );
}
