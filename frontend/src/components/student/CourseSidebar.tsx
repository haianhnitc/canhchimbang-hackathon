import { CheckOutlined, ClockCircleOutlined, DownOutlined, MenuFoldOutlined, MenuUnfoldOutlined, RightOutlined } from "@ant-design/icons";
import { useState } from "react";
import { courseGoals, lessonNavigation } from "@/src/data/student/mockData";
import type { CourseView } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

interface CourseSidebarProps {
  view: CourseView;
  onViewChange: (view: CourseView) => void;
  isOpen: boolean;
  onToggle: () => void;
}

export default function CourseSidebar({ view, onViewChange, isOpen, onToggle }: CourseSidebarProps) {
  const [areGoalsOpen, setAreGoalsOpen] = useState(true);
  const [isContentOpen, setIsContentOpen] = useState(false);
  const [selectedLesson, setSelectedLesson] = useState<number | null>(null);

  const openLesson = (index: number) => {
    setSelectedLesson(index);
    onViewChange("content");
  };

  return (
    <aside className={`course-sidebar ${isOpen ? "" : "collapsed"}`}>
      <div className="course-sidebar-top">
        <div className="course-preview">
          <CourseArtwork kind="news" compact />
          <div className="time-strip"><span><ClockCircleOutlined aria-hidden="true" /> Thời gian học</span><strong>04 : 00</strong></div>
        </div>
        <button onClick={onToggle} aria-label={isOpen ? "Thu gọn thanh khóa học" : "Mở rộng thanh khóa học"} aria-expanded={isOpen}>
          {isOpen ? <MenuFoldOutlined className="text-[22px] !text-[var(--purple)]" aria-hidden="true" /> : <MenuUnfoldOutlined className="text-[22px] !text-[var(--purple)]" aria-hidden="true" />}
        </button>
      </div>
      <div className="course-sidebar-content">
        <h2>Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI</h2>
        <p className="muted">Hết hạn: 14/08/2026, 11:29</p>
        <div className="sidebar-progress-label">Tiến độ: 5%</div><div className="progress-track"><span style={{ width: "5%" }} /></div>
        <div className="goal-box">
          <button className="goal-header" type="button" onClick={() => setAreGoalsOpen(current => !current)} aria-expanded={areGoalsOpen}>
            <span>Hoàn thành 1/4 mục tiêu</span>
            <DownOutlined className={areGoalsOpen ? "" : "-rotate-90"} aria-hidden="true" />
          </button>
          <div className={`goal-summary ${areGoalsOpen ? "" : "visible"}`} aria-hidden={areGoalsOpen}>
            {courseGoals.map(goal => <span className={`goal-summary-status ${goal.status}`} key={goal.label}><CheckOutlined aria-hidden="true" /></span>)}
          </div>
          <div className={`goal-list-wrapper ${areGoalsOpen ? "open" : ""}`}>
            <ul className="goal-list">
              {courseGoals.map(goal => <li key={goal.label}><span className={`goal-status ${goal.status}`}><CheckOutlined aria-hidden="true" /></span><span>{goal.label}</span></li>)}
            </ul>
          </div>
        </div>
        <nav className="course-nav" aria-label="Điều hướng khóa học">
          <button className={view === "overview" ? "active" : ""} onClick={() => onViewChange("overview")}>Trang chủ khóa học</button>
          <button className="live-session-button">Phiên học trực tuyến</button>
          <button className="nav-title" type="button" onClick={() => setIsContentOpen(current => !current)} aria-expanded={isContentOpen}>Nội dung <RightOutlined className={isContentOpen ? "rotate-90" : ""} aria-hidden="true" /></button>
          <div className={`lesson-subnav ${isContentOpen ? "open" : ""}`}>
            <div>
              {lessonNavigation.map((lesson, index) => <button key={lesson} className={view === "content" && selectedLesson === index ? "selected" : ""} onClick={() => openLesson(index)}><span>{lesson}</span></button>)}
            </div>
          </div>
        </nav>
      </div>
    </aside>
  );
}
