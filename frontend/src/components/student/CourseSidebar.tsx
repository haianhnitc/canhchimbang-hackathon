import { CheckOutlined, ClockCircleOutlined, DownOutlined, LockFilled, MenuFoldOutlined, MenuUnfoldOutlined } from "@ant-design/icons";
import { useState } from "react";
import { cs101CourseOutline } from "@/src/data/student/courseOutline";
import { courseGoals } from "@/src/data/student/mockData";
import type { CourseView } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

interface CourseSidebarProps {
  view: CourseView;
  onViewChange: (view: CourseView) => void;
  selectedLesson: number;
  onLessonSelect: (index: number) => void;
  onSectionSelect: (lessonIndex: number, sectionIndex: number) => void;
  completedGoals: { lesson: boolean; survey: boolean };
  introductionCompleted: boolean;
  completedMaterials: string[];
  selectedMaterial: { lessonIndex: number; sectionIndex: number } | null;
  isOpen: boolean;
  onToggle: () => void;
}

const preservedCourseSections = [
  {
    id: "introduction",
    lessonIndex: 0,
    title: "Giới thiệu chung về khóa học",
    children: [{ id: "overview", title: "Tổng quan khóa học", status: "plain" }],
  },
  {
    id: "survey",
    lessonIndex: 1,
    title: "Khảo sát trước khóa học",
    children: [{ id: "survey-item", title: "Khảo sát trước khóa học", status: "plain" }],
  },
] as const;

const courseSections = [
  ...preservedCourseSections,
  ...cs101CourseOutline.map((lesson, lessonIndex) => ({
    id: `lesson-${lessonIndex + 1}`,
    lessonIndex: lessonIndex + 2,
    title: lesson.lessonTitle,
    children: lesson.sectionTitles.map((sectionTitle, sectionIndex) => ({
      id: `lesson-${lessonIndex + 1}-section-${sectionIndex + 1}`,
      title: sectionTitle,
      status: lessonIndex === 0
        ? sectionIndex === 0 ? "complete" as const : "plain" as const
        : "locked" as const,
    })),
  })),
];

export default function CourseSidebar({ view, onViewChange, selectedLesson, onLessonSelect, onSectionSelect, introductionCompleted, completedGoals, completedMaterials, selectedMaterial, isOpen, onToggle }: CourseSidebarProps) {
  const [areGoalsOpen, setAreGoalsOpen] = useState(true);
  const [isContentOpen, setIsContentOpen] = useState(true);
  const [openSections, setOpenSections] = useState<Record<string, boolean>>({ introduction: true, survey: true, "lesson-1": true });
  const [selectedItem, setSelectedItem] = useState("overview");
  const displayedGoals = courseGoals.map((goal, index) => ({ ...goal, status: index === 0 && completedGoals.lesson || index === 1 && completedGoals.survey ? "complete" : goal.status }));
  const completedGoalCount = displayedGoals.filter(goal => goal.status === "active" || goal.status === "complete").length;
  const isMaterialAvailable = (lessonIndex: number, sectionIndex: number) => {
    if (!completedGoals.survey) return false;
    if (lessonIndex === 0 && sectionIndex === 0) return true;
    if (sectionIndex > 0) return completedMaterials.includes(`${lessonIndex}-${sectionIndex - 1}`);
    const previousLesson = cs101CourseOutline[lessonIndex - 1];
    return Boolean(previousLesson && completedMaterials.includes(`${lessonIndex - 1}-${previousLesson.sectionTitles.length - 1}`));
  };

  const toggleSection = (sectionId: string) => {
    setOpenSections(current => ({ ...current, [sectionId]: !current[sectionId] }));
  };

  const openCourseItem = (lessonIndex: number, sectionIndex: number, itemId: string, locked: boolean) => {
    if (locked) return;
    setSelectedItem(itemId);
    if (itemId === "survey-item") {
      onViewChange("survey");
      return;
    }
    if (lessonIndex >= 2) onSectionSelect(lessonIndex - 2, sectionIndex);
    onLessonSelect(lessonIndex);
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
            <span>Hoàn thành {completedGoalCount}/4 mục tiêu</span>
            <DownOutlined className={areGoalsOpen ? "" : "-rotate-90"} aria-hidden="true" />
          </button>
          <div className={`goal-summary ${areGoalsOpen ? "" : "visible"}`} aria-hidden={areGoalsOpen}>
            {displayedGoals.map(goal => <span className={`goal-summary-status ${goal.status}`} key={goal.label}>
              <CheckOutlined aria-hidden="true" /></span>)}
          </div>
          <div className={`goal-list-wrapper ${areGoalsOpen ? "open" : ""}`}>
            <ul className="goal-list">
              {displayedGoals.map(goal => <li key={goal.label}>
                <span className={`goal-status ${goal.status}`}>
                  <CheckOutlined aria-hidden="true" />
                </span>
                <span>
                  {goal.label}
                </span>
              </li>)}
            </ul>
          </div>
        </div>
        <nav className="course-nav" aria-label="Điều hướng khóa học">
          <button className={view === "overview" ? "active" : ""} onClick={() => onViewChange("overview")}>Trang chủ khóa học</button>
          <button className={`live-session-button ${view === "live" ? "active" : ""}`} onClick={() => onViewChange("live")}>Phiên học trực tuyến</button>
          <button className="nav-title" type="button" onClick={() => setIsContentOpen(current => !current)} aria-expanded={isContentOpen}>Nội dung <DownOutlined className={isContentOpen ? "" : "-rotate-90"} aria-hidden="true" /></button>
          <div className={`lesson-subnav course-outline ${isContentOpen || view === "content" && selectedMaterial ? "open" : ""}`}>
            <div>
              {courseSections.map(section => {
                const sectionOpen = Boolean(openSections[section.id]) || view === "content" && section.lessonIndex >= 2 && selectedMaterial?.lessonIndex === section.lessonIndex - 2;
                return <section className="outline-section" key={section.id}>
                  <button className="outline-section-toggle" type="button" onClick={() => toggleSection(section.id)} aria-expanded={sectionOpen}>
                    <span>{section.title}</span><DownOutlined className={`outline-chevron ${sectionOpen ? "" : "-rotate-90"}`} aria-hidden="true" />
                  </button>
                  <div className={`outline-items ${sectionOpen ? "open" : ""}`}>
                    <div>{section.children.map((item, sectionIndex) => {
                      const materialLessonIndex = section.lessonIndex - 2;
                      const materialKey = `${materialLessonIndex}-${sectionIndex}`;
                      const resolvedStatus = item.id === "overview" ? introductionCompleted ? "complete" : "plain" : item.id === "survey-item" ? completedGoals.survey ? "complete" : "plain" : completedMaterials.includes(materialKey) ? "complete" : isMaterialAvailable(materialLessonIndex, sectionIndex) ? "plain" : "locked";
                      const isLocked = resolvedStatus === "locked";
                      const isSelected = item.id === "survey-item"
                        ? view === "survey"
                        : section.lessonIndex >= 2
                          ? view === "content" && selectedMaterial?.lessonIndex === materialLessonIndex && selectedMaterial.sectionIndex === sectionIndex
                          : view === "content" && selectedLesson === section.lessonIndex && (selectedItem === item.id || (section.children.length === 1 && selectedItem !== item.id));
                      return <button
                        className={`outline-item ${resolvedStatus} ${isSelected ? "selected" : ""}`}
                        type="button"
                        key={item.id}
                        disabled={isLocked}
                        onClick={() => openCourseItem(section.lessonIndex, sectionIndex, item.id, isLocked)}
                      >
                        {item.id === "survey-item" ? <span className={`outline-status ${resolvedStatus === "complete" ? "complete" : "pending"}`}><CheckOutlined aria-hidden="true" /></span> : resolvedStatus === "locked" ? <span className="outline-status"><LockFilled aria-hidden="true" /></span> : section.lessonIndex >= 2 ? <span className={`outline-status ${resolvedStatus === "complete" ? "complete" : "pending"}`}><CheckOutlined aria-hidden="true" /></span> : resolvedStatus === "complete" ? <span className="outline-status complete"><CheckOutlined aria-hidden="true" /></span> : null}
                        <span>{item.title}</span>
                      </button>;
                    })}</div>
                  </div>
                </section>;
              })}
            </div>
          </div>
        </nav>
      </div>
    </aside>
  );
}
