import { BookOutlined, CheckOutlined, DownOutlined, FileTextOutlined, InfoOutlined, LockFilled } from "@ant-design/icons";
import { useState } from "react";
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
  onLessonSelect: (index: number) => void;
}

export default function CourseContent({ selectedLesson, onLessonSelect }: CourseContentProps) {
  if (selectedLesson === 0) {
    return <CourseIntroduction onNext={() => onLessonSelect(1)} />;
  }

  return (
    <main className="content-panel"><h1><span><BookOutlined aria-hidden="true" /></span> Nội dung khoá học</h1><div className="timeline">
      <span className="timeline-line" /><div className="timeline-marker info"><InfoOutlined aria-hidden="true" /></div>
      <article className="chapter-card intro-card"><div className="chapter-header"><DownOutlined aria-hidden="true" /><strong>Giới thiệu chung về khóa học</strong></div><div className="chapter-items"><div className="chapter-item"><FileTextOutlined className="doc-icon" aria-hidden="true" /><span>Tổng quan khóa học</span></div></div></article>
      {chapters.map((chapter, index) => <div className="timeline-row" key={chapter.title}><div className={`timeline-marker ${chapter.complete ? "done" : chapter.locked ? "lock" : "pending"}`}>{chapter.locked ? <LockFilled aria-hidden="true" /> : <CheckOutlined aria-hidden="true" />}</div><Chapter chapter={chapter} index={index} /></div>)}
    </div></main>
  );
}
