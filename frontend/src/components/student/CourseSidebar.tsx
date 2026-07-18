import { CheckOutlined, ClockCircleOutlined, DownOutlined, LockFilled, MenuFoldOutlined, MenuUnfoldOutlined } from "@ant-design/icons";
import { useState } from "react";
import { courseGoals } from "@/src/data/student/mockData";
import type { CourseView } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

interface CourseSidebarProps {
  view: CourseView;
  onViewChange: (view: CourseView) => void;
  selectedLesson: number;
  onLessonSelect: (index: number) => void;
  isOpen: boolean;
  onToggle: () => void;
}

const courseSections = [
  {
    id: "introduction",
    lessonIndex: 0,
    title: "Giới thiệu chung về khóa học",
    children: [{ id: "overview", title: "Tổng quan khóa học", status: "plain" }],
  },
  {
    id: "survey",
    lessonIndex: 1,
    title: "Khảo sát. Khảo sát trước khóa học",
    children: [{ id: "survey-item", title: "Khảo sát trước khóa học", status: "complete" }],
  },
  {
    id: "lesson-1",
    lessonIndex: 2,
    title: "Bài 1. SỨC MẠNH CỦA GENAI TRONG KỶ NGUYÊN SỐ MỚI",
    children: [
      { id: "lesson-1-1", title: "1.1. AI và những xu hướng trong lĩnh vực truyền thông hiện đại", status: "complete" },
      { id: "lesson-1-2", title: "1.2. Ứng dụng AI hỗ trợ công việc hằng ngày", status: "locked" },
      { id: "lesson-1-3", title: "1.3. Kỹ năng tương tác và đặt câu lệnh hiệu quả", status: "locked" },
      { id: "lesson-1-4", title: "1.4. Câu hỏi ôn tập", status: "locked" },
    ],
  },
  {
    id: "lesson-2",
    lessonIndex: 3,
    title: "Bài 2. AI VÀ TRÁCH NHIỆM: HIỂU RỦI RO, TRÁNH THIÊN LỆCH",
    children: [
      { id: "lesson-2-1", title: "2.1. Nhận diện các vấn đề đạo đức của AI", status: "locked" },
      { id: "lesson-2-2", title: "2.2. Chính sách bảo mật và quyền riêng tư", status: "locked" },
    ],
  },
  { id: "lesson-3", lessonIndex: 4, title: "Bài 3. SỬ DỤNG AI ĐỂ PHÂN TÍCH VÀ TRỰC QUAN HÓA DỮ LIỆU", children: [] },
  { id: "lesson-4", lessonIndex: 5, title: "Bài 4. AI CHO CÁC TÁC VỤ PHỨC TẠP - TỔNG HỢP & NGHIÊN CỨU", children: [] },
  { id: "lesson-5", lessonIndex: 6, title: "Bài 5. TỰ ĐỘNG HÓA CÔNG VIỆC VỚI GENAI", children: [] },
] as const;

export default function CourseSidebar({ view, onViewChange, selectedLesson, onLessonSelect, isOpen, onToggle }: CourseSidebarProps) {
  const [areGoalsOpen, setAreGoalsOpen] = useState(true);
  const [isContentOpen, setIsContentOpen] = useState(true);
  const [openSections, setOpenSections] = useState<Record<string, boolean>>({ introduction: true, survey: true, "lesson-1": true });
  const [selectedItem, setSelectedItem] = useState("overview");

  const toggleSection = (sectionId: string) => {
    setOpenSections(current => ({ ...current, [sectionId]: !current[sectionId] }));
  };

  const openCourseItem = (lessonIndex: number, itemId: string, locked: boolean) => {
    if (locked) return;
    setSelectedItem(itemId);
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
          <button className={`live-session-button ${view === "live" ? "active" : ""}`} onClick={() => onViewChange("live")}>Phiên học trực tuyến</button>
          <button className="nav-title" type="button" onClick={() => setIsContentOpen(current => !current)} aria-expanded={isContentOpen}>Nội dung <DownOutlined className={isContentOpen ? "" : "-rotate-90"} aria-hidden="true" /></button>
          <div className={`lesson-subnav course-outline ${isContentOpen ? "open" : ""}`}>
            <div>
              {courseSections.map(section => {
                const sectionOpen = Boolean(openSections[section.id]);
                return <section className="outline-section" key={section.id}>
                  <button className="outline-section-toggle" type="button" onClick={() => toggleSection(section.id)} aria-expanded={sectionOpen}>
                    <span>{section.title}</span><DownOutlined className={sectionOpen ? "" : "-rotate-90"} aria-hidden="true" />
                  </button>
                  <div className={`outline-items ${sectionOpen ? "open" : ""}`}>
                    <div>{section.children.map(item => {
                      const isLocked = item.status === "locked";
                      const isSelected = view === "content" && selectedLesson === section.lessonIndex && (selectedItem === item.id || (section.children.length === 1 && selectedItem !== item.id));
                      return <button
                        className={`outline-item ${item.status} ${isSelected ? "selected" : ""}`}
                        type="button"
                        key={item.id}
                        disabled={isLocked}
                        onClick={() => openCourseItem(section.lessonIndex, item.id, isLocked)}
                      >
                        {item.status === "complete" && <span className="outline-status"><CheckOutlined aria-hidden="true" /></span>}
                        {item.status === "locked" && <span className="outline-status"><LockFilled aria-hidden="true" /></span>}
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
