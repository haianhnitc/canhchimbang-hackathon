import { useState } from "react";
import { chapters } from "@/src/data/student/mockData";
import type { Chapter as ChapterData } from "@/src/types/student";

function Chapter({ chapter, index }: { chapter:ChapterData; index:number }) {
  const [open,setOpen] = useState(true);
  return (
    <article className={`chapter-card ${chapter.locked ? "locked" : ""}`}>
      <button className="chapter-header" onClick={() => setOpen(!open)}><span className={`chevron ${open ? "open" : ""}`}>▾</span><span className="chapter-tag">{chapter.tag}</span><strong>{chapter.title}</strong><span className="lesson-count">{chapter.locked ? 'Hoàn thành "Bài 1" để mở khóa' : `${chapter.items.length} phần học`}</span></button>
      {open && <div className="chapter-items">{chapter.items.map((item,itemIndex) => <div className="chapter-item" key={item}><span className={`status-dot ${chapter.complete || (index === 1 && itemIndex === 0) ? "complete" : ""}`}>{chapter.locked || itemIndex > 0 ? "▣" : "✓"}</span><span className="doc-icon">▤</span><span>{item}</span></div>)}</div>}
    </article>
  );
}

export default function CourseContent() {
  return (
    <main className="content-panel"><h1><span>▣</span> Nội dung khoá học</h1><div className="timeline">
      <span className="timeline-line"/><div className="timeline-marker info">i</div>
      <article className="chapter-card intro-card"><div className="chapter-header"><span>▾</span><strong>Giới thiệu chung về khóa học</strong></div><div className="chapter-items"><div className="chapter-item"><span className="doc-icon">▤</span><span>Tổng quan khóa học</span></div></div></article>
      {chapters.map((chapter,index) => <div className="timeline-row" key={chapter.title}><div className={`timeline-marker ${chapter.complete ? "done" : chapter.locked ? "lock" : "pending"}`}>{chapter.complete ? "✓" : chapter.locked ? "▣" : "✓"}</div><Chapter chapter={chapter} index={index}/></div>)}
    </div></main>
  );
}
