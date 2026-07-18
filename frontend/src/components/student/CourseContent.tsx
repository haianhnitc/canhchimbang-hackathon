import { ArrowRightOutlined, BookOutlined, CheckOutlined, DownOutlined, FilePptOutlined, FileTextOutlined, InfoOutlined, LockFilled, PlayCircleFilled, ReadOutlined } from "@ant-design/icons";
import { useState } from "react";
import courseMaterials from "@/src/data/student/courseMaterials.generated.json";
import { chapters } from "@/src/data/student/mockData";
import type { Chapter as ChapterData } from "@/src/types/student";
import CourseIntroduction from "./CourseIntroduction";

function Chapter({ chapter, index }: { chapter: ChapterData; index: number }) {
  const [open, setOpen] = useState(true);
  return (
    <article className={`chapter-card ${chapter.locked ? "locked" : ""}`}>
      <button className="chapter-header" onClick={() => setOpen(!open)}><DownOutlined className={`chevron ${open ? "open" : ""}`} aria-hidden="true" /><span className="chapter-tag">{chapter.tag}</span><strong>{chapter.title}</strong><span className="lesson-count">{chapter.locked ? 'Hoàn thành "Bài 1" để mở khóa' : `${chapter.items.length} phần học`}</span></button>
      {open && <div className="chapter-items">{chapter.items.map((item, itemIndex) => <div className="chapter-item" key={item}><span className={`status-dot ${chapter.complete || (index === 1 && itemIndex === 0) ? "complete" : ""}`}>{chapter.locked || itemIndex > 0 ? <LockFilled aria-hidden="true" /> : <CheckOutlined aria-hidden="true" />}</span><FileTextOutlined className="doc-icon" aria-hidden="true" /><span>{item}</span></div>)}</div>}
    </article>
  );
}

interface CourseContentProps {
  selectedLesson: number;
  selectedMaterial: { lessonIndex: number; sectionIndex: number } | null;
  introductionCompleted: boolean;
  onCompleteIntroduction: () => void;
  onOpenSurvey: () => void;
  onCompleteMaterial: (lessonIndex: number, sectionIndex: number) => void;
  onOpenMaterial: (lessonIndex: number, sectionIndex: number) => void;
  onCourseComplete: () => void;
}

function EmptyMedia({ type }: { type: "video" | "slide" }) {
  const isVideo = type === "video";
  return <div className="material-empty"><span>{isVideo ? <PlayCircleFilled /> : <FilePptOutlined />}</span><strong>{isVideo ? "Video đang được cập nhật" : "Slide đang được cập nhật"}</strong><p>Tài nguyên sẽ xuất hiện tại đây khi giáo viên xuất bản.</p></div>;
}

function MaterialDetail({ lessonIndex, sectionIndex, onComplete, onOpenMaterial, onCourseComplete }: { lessonIndex: number; sectionIndex: number; onComplete: () => void; onOpenMaterial: (lessonIndex: number, sectionIndex: number) => void; onCourseComplete: () => void }) {
  const lesson = courseMaterials[lessonIndex];
  const material = lesson?.sections[sectionIndex];
  if (!lesson || !material) return null;
  const hasNextSection = sectionIndex < lesson.sections.length - 1;
  const hasNextLesson = lessonIndex < courseMaterials.length - 1;
  const completeAndContinue = () => {
    onComplete();
    if (hasNextSection) onOpenMaterial(lessonIndex, sectionIndex + 1);
    else if (hasNextLesson) onOpenMaterial(lessonIndex + 1, 0);
    else onCourseComplete();
  };

  return <main className="content-panel material-detail-panel">
    <header className="material-page-header progress-only">
      <span>Bài {lessonIndex + 1} · Phần {sectionIndex + 1}/{lesson.sections.length}</span>
    </header>
    <nav className="material-type-strip" aria-label="Tài nguyên trong tiêu mục">
      <a href="#material-summary"><FileTextOutlined aria-hidden="true" /><span>Tóm tắt</span></a>
      <a href="#material-content"><ReadOutlined aria-hidden="true" /><span>Bài đọc</span></a>
      <a className={material.video ? "" : "unavailable"} href="#material-video" aria-label={material.video ? "Video" : "Video đang cập nhật"}><PlayCircleFilled aria-hidden="true" /><span>Video</span>{!material.video && <small>Sắp có</small>}</a>
      <a className={material.slide ? "" : "unavailable"} href="#material-slide" aria-label={material.slide ? "Slide" : "Slide đang cập nhật"}><FilePptOutlined aria-hidden="true" /><span>Slide</span>{!material.slide && <small>Sắp có</small>}</a>
    </nav>
    <div className="material-title-block"><span className="material-eyebrow">{lesson.lessonTitle}</span><h1>{material.title}</h1><p>Khám phá đầy đủ tài liệu học tập của tiêu mục.</p></div>
    <section className="material-field-card material-summary-card" id="material-summary">
      <div className="material-field-heading"><span><FileTextOutlined /></span><div><small>SUMMARY</small><h2>Tóm tắt bài học</h2></div></div>
      <p>{material.summary || "Nội dung tóm tắt đang được cập nhật."}</p>
    </section>
    <section className="material-field-card material-reading-card" id="material-content">
      <div className="material-field-heading"><span><ReadOutlined /></span><div><small>CONTENT</small><h2>Nội dung chi tiết</h2></div></div>
      <div className="material-rich-text">{material.content ? material.content.split(". ").map((paragraph, index) => <p key={index}>{paragraph}{paragraph.endsWith(".") ? "" : "."}</p>) : <p>Nội dung bài học đang được cập nhật.</p>}</div>
    </section>
    <div className="material-media-grid">
      <section className="material-field-card material-media-card video" id="material-video"><div className="material-field-heading"><span><PlayCircleFilled /></span><div><small>VIDEO</small><h2>Video bài giảng</h2></div></div>{material.video ? <a className="material-media-link" href={material.video} target="_blank" rel="noreferrer"><PlayCircleFilled /> Xem video bài giảng</a> : <EmptyMedia type="video" />}</section>
      <section className="material-field-card material-media-card slide" id="material-slide"><div className="material-field-heading"><span><FilePptOutlined /></span><div><small>SLIDE</small><h2>Slide bài giảng</h2></div></div>{material.slide ? <a className="material-media-link" href={material.slide} target="_blank" rel="noreferrer"><FilePptOutlined /> Mở slide bài giảng</a> : <EmptyMedia type="slide" />}</section>
    </div>
    <footer className="material-completion-bar"><div><CheckOutlined /><span><strong>Đã học xong tiêu mục này?</strong><small>Đánh dấu hoàn thành để mở khóa nội dung tiếp theo.</small></span></div><button className="showcase-button showcase-button-primary material-completion-button" type="button" onClick={completeAndContinue}>{hasNextSection || hasNextLesson ? "Hoàn thành và tiếp theo" : "Hoàn thành khóa học"} <ArrowRightOutlined className="showcase-button-icon" /></button></footer>
  </main>;
}

export default function CourseContent({ selectedLesson, selectedMaterial, onCompleteIntroduction, onOpenSurvey, onCompleteMaterial, onOpenMaterial, onCourseComplete }: CourseContentProps) {
  if (selectedLesson === 0) return <CourseIntroduction onNext={() => { onCompleteIntroduction(); onOpenSurvey(); }} />;
  if (selectedMaterial) return <MaterialDetail {...selectedMaterial} onComplete={() => onCompleteMaterial(selectedMaterial.lessonIndex, selectedMaterial.sectionIndex)} onOpenMaterial={onOpenMaterial} onCourseComplete={onCourseComplete} />;

  return (
    <main className="content-panel"><h1><span><BookOutlined aria-hidden="true" /></span> Nội dung khoá học</h1><div className="timeline">
      <span className="timeline-line" /><div className="timeline-marker info"><InfoOutlined aria-hidden="true" /></div>
      <article className="chapter-card intro-card"><div className="chapter-header"><DownOutlined aria-hidden="true" /><strong>Giới thiệu chung về khóa học</strong></div><div className="chapter-items"><div className="chapter-item"><FileTextOutlined className="doc-icon" aria-hidden="true" /><span>Tổng quan khóa học</span></div></div></article>
      {chapters.map((chapter, index) => <div className="timeline-row" key={chapter.title}><div className={`timeline-marker ${chapter.complete ? "done" : chapter.locked ? "lock" : "pending"}`}>{chapter.locked ? <LockFilled aria-hidden="true" /> : <CheckOutlined aria-hidden="true" />}</div><Chapter chapter={chapter} index={index} /></div>)}
    </div></main>
  );
}
