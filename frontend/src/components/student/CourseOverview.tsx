import { ArrowRightOutlined, BookOutlined, CheckOutlined, DownOutlined, EditOutlined, FileTextOutlined, LockFilled, PieChartOutlined, ReadOutlined, RobotOutlined, SafetyCertificateOutlined, SearchOutlined, TrophyOutlined, VideoCameraOutlined } from "@ant-design/icons";
import Image from "next/image";
import { useState } from "react";
import { readCoursePresentation } from "@/src/data/student/coursePresentationStorage";
import type { LessonResponse } from "@/src/types/teacher";

const outcomeIcons = [SafetyCertificateOutlined, SearchOutlined, VideoCameraOutlined, PieChartOutlined, RobotOutlined];

interface CourseOverviewProps {
  lessons: LessonResponse[];
  isLoading?: boolean;
  error?: string;
  onOpenIntroduction: () => void;
  onOpenSurvey: () => void;
  onOpenMaterial: (lessonIndex: number, sectionIndex: number) => void;
  completedGoals: { lesson: boolean; survey: boolean };
  completedMaterials: string[];
  introductionCompleted: boolean;
}

export default function CourseOverview({ lessons, isLoading = false, error, onOpenIntroduction, onOpenSurvey, onOpenMaterial, introductionCompleted, completedGoals, completedMaterials }: CourseOverviewProps) {
  const [presentation] = useState(readCoursePresentation);
  const [openGroups, setOpenGroups] = useState<Record<string, boolean>>({ introduction: true, survey: true, "lesson-0": true });
  const toggleGroup = (group: string) => setOpenGroups(current => ({ ...current, [group]: !current[group] }));
  const isMaterialAvailable = (lessonIndex: number, sectionIndex: number) => {
    if (!completedGoals.survey) return false;
    if (lessonIndex === 0 && sectionIndex === 0) return true;
    if (sectionIndex > 0) return completedMaterials.includes(`${lessonIndex}-${sectionIndex - 1}`);
    const previousLesson = lessons[lessonIndex - 1];
    return Boolean(previousLesson && completedMaterials.includes(`${lessonIndex - 1}-${previousLesson.sections.length - 1}`));
  };
  const totalSections = lessons.reduce((total, lesson) => total + lesson.sections.length, 0);
  const totalProgressItems = totalSections + 2;
  const completedCount = Number(introductionCompleted) + Number(completedGoals.survey) + completedMaterials.length;
  const progress = Math.min(100, Math.round(completedCount / Math.max(1, totalProgressItems) * 100));
  const nextMaterial = lessons.flatMap((lesson, lessonIndex) => lesson.sections.map((section, sectionIndex) => ({ lessonIndex, sectionIndex, section }))).find(item => isMaterialAvailable(item.lessonIndex, item.sectionIndex) && !completedMaterials.includes(`${item.lessonIndex}-${item.sectionIndex}`));
  const nextTitle = !introductionCompleted ? "Tổng quan khóa học" : !completedGoals.survey ? "Khảo sát trước khóa học" : nextMaterial?.section.title ?? "Bạn đã hoàn thành lộ trình";
  const continueLearning = () => {
    if (!introductionCompleted) onOpenIntroduction();
    else if (!completedGoals.survey) onOpenSurvey();
    else if (nextMaterial) onOpenMaterial(nextMaterial.lessonIndex, nextMaterial.sectionIndex);
    else if (lessons[0]?.sections[0]) onOpenMaterial(0, 0);
  };

  return (
    <main className="overview-panel">
      <section className="overview-hero">
        <div className="hero-copy">
          <span className="ai-badge"><RobotOutlined aria-hidden="true" /> {presentation.home.badge}</span><h1>{presentation.home.title}</h1><p>{presentation.home.description}</p>
          <div className="course-stats"><div><span>Bài học</span><b>{lessons.length || "—"}</b></div><div><span>Tiêu mục</span><b>{totalSections || "—"}</b></div><div><span>Tiến độ</span><b>{progress}%</b></div></div>
          <div className="hero-progress"><div><span>Tiến độ toàn khóa</span><strong>{completedCount}/{totalProgressItems} nội dung</strong></div><div className="hero-progress-track"><span style={{ width: `${progress}%` }} /></div></div>
          <div className="continue-bar"><button className="showcase-button showcase-button-primary" type="button" disabled={isLoading || !lessons.length && introductionCompleted && completedGoals.survey} onClick={continueLearning}>Tiếp tục học <ArrowRightOutlined className="showcase-button-icon !text-white" aria-hidden="true" /></button><span><small>BƯỚC TIẾP THEO</small><b>{isLoading ? "Đang đồng bộ nội dung..." : nextTitle}</b></span></div>
        </div>
        <div className="hero-art mascot-hero">
          <span className="hero-orbit hero-orbit-one" aria-hidden="true" />
          <span className="hero-orbit hero-orbit-two" aria-hidden="true" />
          <span className="hero-spark hero-spark-one" aria-hidden="true" />
          <span className="hero-spark hero-spark-two" aria-hidden="true" />
          <div className="hero-mascot-stage">
            <Image className="hero-mascot-image" src="/images/course-completion-mascot.png" alt="Linh vật EduOne chào mừng bạn đến với khóa học" width={1294} height={1216} priority />
          </div>
        </div>
      </section>
      <section className="intro-section">
        <div className="section-heading"><div><span><EditOutlined aria-hidden="true" /></span><div><small>MỤC TIÊU KHÓA HỌC</small><h2>Bạn sẽ học được gì?</h2></div></div><p>Kiến thức và kỹ năng đạt được sau khi hoàn thành CS101.</p></div>
        {error && <div className="mb-5 rounded-2xl border border-[#f2d5dc] bg-[#fff5f7] px-4 py-3 text-sm text-[#c84a64]">{error}</div>}
        <div className="outcome-grid">{presentation.home.learningOutcomes.map((text, index) => { const OutcomeIcon = outcomeIcons[index % outcomeIcons.length]; return <article key={`${text}-${index}`}><div className={`outcome-icon c${index % outcomeIcons.length}`}><OutcomeIcon aria-hidden="true" /></div><p>{text}</p></article>; })}</div>
        <section className="home-curriculum" aria-labelledby="home-curriculum-title">
          <div className="home-curriculum-heading"><div><span><BookOutlined aria-hidden="true" /></span><div><small>LỘ TRÌNH HỌC TẬP</small><h2 id="home-curriculum-title">Nội dung khóa học</h2></div></div><p>{isLoading ? "Đang đồng bộ..." : `${lessons.length} bài học · ${lessons.reduce((total, lesson) => total + lesson.sections.length, 0)} tiêu mục`}</p></div>
          <div className="home-curriculum-quick-links">
            <button type="button" onClick={onOpenIntroduction}><span><ReadOutlined /></span><span><strong>Tổng quan khóa học</strong><small>{introductionCompleted ? "Đã hoàn thành" : "Nên xem trước khi bắt đầu"}</small></span>{introductionCompleted ? <CheckOutlined /> : <ArrowRightOutlined />}</button>
            <button type="button" onClick={onOpenSurvey}><span><FileTextOutlined /></span><span><strong>Khảo sát trước khóa học</strong><small>{completedGoals.survey ? "Đã hoàn thành" : "Bắt buộc để mở khóa bài học"}</small></span>{completedGoals.survey ? <CheckOutlined /> : <ArrowRightOutlined />}</button>
          </div>
          <div className="home-course-timeline">
            <span className="home-course-line" aria-hidden="true" />
            {lessons.map((lesson, lessonIndex) => {
              const groupId = `lesson-${lessonIndex}`;
              const isOpen = Boolean(openGroups[groupId]);
              const lessonCompleted = lesson.sections.length > 0 && lesson.sections.every((_, sectionIndex) => completedMaterials.includes(`${lessonIndex}-${sectionIndex}`));
              const lessonAvailable = isMaterialAvailable(lessonIndex, 0) || lesson.sections.some((_, sectionIndex) => completedMaterials.includes(`${lessonIndex}-${sectionIndex}`));
              const isLocked = !lessonAvailable;
              return <div className="home-course-row" key={lesson.id}>
                <span className={`home-course-marker ${lessonCompleted ? "done" : isLocked ? "locked" : "pending"}`}>{lessonCompleted ? <CheckOutlined /> : isLocked ? <LockFilled /> : null}</span>
                <article className={`home-course-card ${isLocked ? "locked" : ""}`}>
                  <button className="home-course-card-toggle" type="button" onClick={() => toggleGroup(groupId)} aria-expanded={isOpen}><DownOutlined className={`home-course-chevron ${isOpen ? "" : "-rotate-90"}`} /><span className="home-course-tag">Bài {lessonIndex + 1}</span><strong>{lesson.title.replace(/^Bài\s+\d+\s*:\s*/i, "")}</strong>{isLocked ? <span className="home-course-lock-note">{!completedGoals.survey ? "Hoàn thành “Khảo sát trước khóa học” để mở khóa" : `Hoàn thành Bài ${lessonIndex} để mở khóa bài học này`}</span> : <small>{lesson.sections.length} phần học</small>}</button>
                  {isOpen && <div className="home-course-items">{lesson.sections.map((section, sectionIndex) => {
                    const completed = completedMaterials.includes(`${lessonIndex}-${sectionIndex}`);
                    const available = isMaterialAvailable(lessonIndex, sectionIndex);
                    return <button type="button" disabled={!available && !completed} onClick={() => onOpenMaterial(lessonIndex, sectionIndex)} key={section.id}><span className={`home-item-status ${completed ? "complete" : available ? "available" : "locked"}`}>{completed ? <CheckOutlined /> : available ? null : <LockFilled />}</span><FileTextOutlined className="home-item-document" /><span className="home-item-label">{section.title}</span></button>;
                  })}</div>}
                </article>
              </div>;
            })}
            {!isLoading && lessons.length === 0 && <div className="rounded-2xl border border-dashed border-[#ddd5ee] bg-white/70 px-5 py-8 text-center text-sm text-[#7f899d]">Chưa có bài học được xuất bản.</div>}
          </div>
        </section>
        <section className="graduation-panel"><div className="graduation-panel-heading"><span><TrophyOutlined /></span><div><small>HOÀN THÀNH KHÓA HỌC</small><h2>Điều kiện tốt nghiệp</h2></div><strong>{progress}%</strong></div><div className="graduation-requirements">{[{ label: "Xem tổng quan khóa học", done: introductionCompleted }, { label: "Hoàn thành khảo sát đầu vào", done: completedGoals.survey }, { label: `Hoàn thành ${totalSections} tiêu mục`, done: completedGoals.lesson }].map(item => <div className={item.done ? "done" : ""} key={item.label}><span>{item.done ? <CheckOutlined /> : null}</span><strong>{item.label}</strong><small>{item.done ? "Đã hoàn thành" : "Chưa hoàn thành"}</small></div>)}</div></section>
      </section>
    </main>
  );
}
