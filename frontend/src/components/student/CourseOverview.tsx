import { ArrowUpOutlined, BookOutlined, CheckOutlined, ClockCircleOutlined, DownOutlined, EditOutlined, FileTextOutlined, LockFilled, PieChartOutlined, ReadOutlined, RobotOutlined, SafetyCertificateOutlined, SearchOutlined, TrophyOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { useState } from "react";
import { cs101CourseOutline } from "@/src/data/student/courseOutline";
import { learningOutcomes } from "@/src/data/student/mockData";
import CourseArtwork from "./CourseArtwork";

const outcomeIcons = [SafetyCertificateOutlined, SearchOutlined, VideoCameraOutlined, PieChartOutlined, RobotOutlined];

interface CourseOverviewProps {
  onOpenIntroduction: () => void;
  onOpenSurvey: () => void;
  onOpenMaterial: (lessonIndex: number, sectionIndex: number) => void;
  completedGoals: { lesson: boolean; survey: boolean };
  completedMaterials: string[];
  introductionCompleted: boolean;
}

export default function CourseOverview({ onOpenIntroduction, onOpenSurvey, onOpenMaterial, introductionCompleted, completedGoals, completedMaterials }: CourseOverviewProps) {
  const [openGroups, setOpenGroups] = useState<Record<string, boolean>>({ introduction: true, survey: true, "lesson-0": true });
  const toggleGroup = (group: string) => setOpenGroups(current => ({ ...current, [group]: !current[group] }));
  const isMaterialAvailable = (lessonIndex: number, sectionIndex: number) => {
    if (!completedGoals.survey) return false;
    if (lessonIndex === 0 && sectionIndex === 0) return true;
    if (sectionIndex > 0) return completedMaterials.includes(`${lessonIndex}-${sectionIndex - 1}`);
    const previousLesson = cs101CourseOutline[lessonIndex - 1];
    return Boolean(previousLesson && completedMaterials.includes(`${lessonIndex - 1}-${previousLesson.sectionTitles.length - 1}`));
  };

  return (
    <main className="overview-panel">
      <section className="overview-hero">
        <div className="hero-copy">
          <span className="ai-badge"><RobotOutlined aria-hidden="true" /> Tạo ra bởi AI</span><h1>Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI</h1><p>AI for Impact</p>
          <div className="course-stats"><div><span>Khối lượng</span><b>5 bài học</b></div><div><span>Thời lượng</span><b>4 tuần</b></div></div>
          <div className="partner-line"><span>Được tài trợ bởi <b>avpn</b></span><span>Với sự hỗ trợ từ <b>Google.org</b></span></div>
          <div className="continue-bar"><button type="button" onClick={() => !introductionCompleted ? onOpenIntroduction() : !completedGoals.survey ? onOpenSurvey() : onOpenMaterial(0, 0)}>Tiếp tục học <ArrowUpOutlined className="rotate-45" aria-hidden="true" /></button><span>{!introductionCompleted ? "Bài đọc: " : !completedGoals.survey ? "Bắt buộc: " : "Bài học: "}<b>{!introductionCompleted ? "Tổng quan khóa học" : !completedGoals.survey ? "Khảo sát trước khóa học" : "1.1. Mở đầu và Giới thiệu"}</b></span></div>
        </div>
        <div className="hero-art"><CourseArtwork kind="news" /><div className="hero-timer"><span><ClockCircleOutlined aria-hidden="true" /> Thời gian học</span><b>04 : 00</b></div></div>
      </section>
      <section className="intro-section">
        <h2><span><EditOutlined aria-hidden="true" /></span> Giới thiệu khóa học</h2><p>Ứng dụng AI để phân tích đa phương tiện, tối ưu sản xuất nội dung và kiểm chứng thông tin.</p>
        <div className="outcome-grid">{learningOutcomes.map((text, index) => { const OutcomeIcon = outcomeIcons[index]; return <article key={text}><div className={`outcome-icon c${index}`}><OutcomeIcon aria-hidden="true" /></div><p>{text}</p></article>; })}</div>
        <section className="home-curriculum" aria-labelledby="home-curriculum-title">
          <div className="home-curriculum-heading"><div><span><BookOutlined aria-hidden="true" /></span><div><small>LỘ TRÌNH HỌC TẬP</small><h2 id="home-curriculum-title">Nội dung khóa học</h2></div></div><p>7 bài học · 76 tiêu mục</p></div>
          <div className="home-course-timeline">
            <span className="home-course-line" aria-hidden="true" />
            <div className="home-course-row">
              <span className={`home-course-marker ${introductionCompleted ? "done" : "info"}`}>{introductionCompleted ? <CheckOutlined /> : "i"}</span>
              <article className="home-course-card">
                <button className="home-course-card-toggle" type="button" onClick={() => toggleGroup("introduction")} aria-expanded={Boolean(openGroups.introduction)}><DownOutlined className={`home-course-chevron ${openGroups.introduction ? "" : "-rotate-90"}`} /><strong>Giới thiệu chung về khóa học</strong></button>
                {openGroups.introduction && <div className="home-course-items"><button type="button" onClick={onOpenIntroduction}><ReadOutlined className="home-item-document" /><span className="home-item-label">Tổng quan khóa học</span></button></div>}
              </article>
            </div>
            <div className="home-course-row">
              <span className={`home-course-marker ${completedGoals.survey ? "done" : "pending"}`}>{completedGoals.survey ? <CheckOutlined /> : null}</span>
              <article className="home-course-card">
                <button className="home-course-card-toggle" type="button" onClick={() => toggleGroup("survey")} aria-expanded={Boolean(openGroups.survey)}><DownOutlined className={`home-course-chevron ${openGroups.survey ? "" : "-rotate-90"}`} /><span className="home-course-tag">Khảo sát</span><strong>Khảo sát trước khóa học</strong><small>1 phần học</small></button>
                {openGroups.survey && <div className="home-course-items"><button type="button" onClick={onOpenSurvey}>{completedGoals.survey && <span className="home-item-status complete"><CheckOutlined /></span>}<FileTextOutlined className="home-item-document" /><span className="home-item-label">Khảo sát trước khóa học</span></button></div>}
              </article>
            </div>
            {cs101CourseOutline.map((lesson, lessonIndex) => {
              const groupId = `lesson-${lessonIndex}`;
              const isOpen = Boolean(openGroups[groupId]);
              const lessonCompleted = lesson.sectionTitles.every((_, sectionIndex) => completedMaterials.includes(`${lessonIndex}-${sectionIndex}`));
              const lessonAvailable = isMaterialAvailable(lessonIndex, 0) || lesson.sectionTitles.some((_, sectionIndex) => completedMaterials.includes(`${lessonIndex}-${sectionIndex}`));
              const isLocked = !lessonAvailable;
              return <div className="home-course-row" key={lesson.lessonTitle}>
                <span className={`home-course-marker ${lessonCompleted ? "done" : isLocked ? "locked" : "pending"}`}>{lessonCompleted ? <CheckOutlined /> : isLocked ? <LockFilled /> : null}</span>
                <article className={`home-course-card ${isLocked ? "locked" : ""}`}>
                  <button className="home-course-card-toggle" type="button" onClick={() => toggleGroup(groupId)} aria-expanded={isOpen}><DownOutlined className={`home-course-chevron ${isOpen ? "" : "-rotate-90"}`} /><span className="home-course-tag">Bài {lessonIndex + 1}</span><strong>{lesson.lessonTitle.replace(/^Bài\s+\d+\s*:\s*/i, "")}</strong>{isLocked ? <span className="home-course-lock-note">{!completedGoals.survey ? "Hoàn thành “Khảo sát trước khóa học” để mở khóa" : `Hoàn thành Bài ${lessonIndex} để mở khóa bài học này`}</span> : <small>{lesson.sectionTitles.length} phần học</small>}</button>
                  {isOpen && <div className="home-course-items">{lesson.sectionTitles.map((title, sectionIndex) => {
                    const completed = completedMaterials.includes(`${lessonIndex}-${sectionIndex}`);
                    const available = isMaterialAvailable(lessonIndex, sectionIndex);
                    return <button type="button" disabled={!available && !completed} onClick={() => onOpenMaterial(lessonIndex, sectionIndex)} key={title}><span className={`home-item-status ${completed ? "complete" : available ? "available" : "locked"}`}>{completed ? <CheckOutlined /> : available ? null : <LockFilled />}</span><FileTextOutlined className="home-item-document" /><span className="home-item-label">{title}</span></button>;
                  })}</div>}
                </article>
              </div>;
            })}
          </div>
        </section>
        <h2 className="graduation-title"><span><TrophyOutlined aria-hidden="true" /></span> Điều kiện tốt nghiệp</h2>
      </section>
    </main>
  );
}
