import { ArrowRightOutlined, BookOutlined, CheckCircleFilled, CheckOutlined, CloseCircleFilled, DownOutlined, FilePptOutlined, FileTextOutlined, InfoOutlined, LockFilled, PlayCircleFilled, QuestionCircleOutlined, ReadOutlined, ReloadOutlined, TrophyOutlined } from "@ant-design/icons";
import { useState } from "react";
import { createQuizCoachFeedback } from "@/src/data/student/quizRecommendationMock";
import type { QuizCoachFeedback } from "@/src/data/student/quizRecommendationMock";
import type { Chapter as ChapterData } from "@/src/types/student";
import type { LessonResponse, QuizQuestionResponse } from "@/src/types/teacher";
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
  lessons: LessonResponse[];
  userId?: string;
  selectedLesson: number;
  selectedMaterial: { lessonIndex: number; sectionIndex: number } | null;
  introductionCompleted: boolean;
  onCompleteIntroduction: () => void;
  onOpenSurvey: () => void;
  onCompleteMaterial: (lessonIndex: number, sectionIndex: number) => void;
  onOpenMaterial: (lessonIndex: number, sectionIndex: number) => void;
  onCourseComplete: () => void;
  onQuizFeedback: (feedback: QuizCoachFeedback | null) => void;
}

function EmptyMedia({ type }: { type: "video" | "slide" }) {
  const isVideo = type === "video";
  return <div className="material-empty"><span>{isVideo ? <PlayCircleFilled /> : <FilePptOutlined />}</span><strong>{isVideo ? "Video đang được cập nhật" : "Slide đang được cập nhật"}</strong><p>Tài nguyên sẽ xuất hiện tại đây khi giáo viên xuất bản.</p></div>;
}

interface SavedQuizAttempt {
  answers: Record<string, string>;
  score: number;
  submittedAt: string;
}

function QuizPractice({ questions, sectionId, sectionTitle, userId, onFeedback }: { questions: QuizQuestionResponse[]; sectionId: string; sectionTitle: string; userId?: string; onFeedback: (feedback: QuizCoachFeedback | null) => void }) {
  const storageKey = `eduone-quiz-attempt:${userId ?? "guest"}:${sectionId}`;
  const [attempt, setAttempt] = useState<SavedQuizAttempt | null>(() => {
    if (typeof window === "undefined") return null;
    try {
      const stored = window.localStorage.getItem(storageKey);
      return stored ? JSON.parse(stored) as SavedQuizAttempt : null;
    } catch {
      return null;
    }
  });
  const [answers, setAnswers] = useState<Record<string, string>>(() => attempt?.answers ?? {});
  const isSubmitted = Boolean(attempt);
  const allAnswered = questions.every((question, index) => Boolean(answers[question.id || String(index)]));

  const submitQuiz = () => {
    if (!allAnswered) return;
    const score = questions.reduce((total, question, index) => total + Number(answers[question.id || String(index)] === question.answer), 0);
    const nextAttempt = { answers, score, submittedAt: new Date().toISOString() };
    try {
      window.localStorage.setItem(storageKey, JSON.stringify(nextAttempt));
    } catch {
      // Vẫn hiển thị kết quả nếu trình duyệt chặn localStorage.
    }
    setAttempt(nextAttempt);
    onFeedback(createQuizCoachFeedback(questions, answers, sectionTitle));
  };

  const resetQuiz = () => {
    window.localStorage.removeItem(storageKey);
    setAnswers({});
    setAttempt(null);
    onFeedback(null);
  };

  return <div>
    {attempt && <div className="mb-5 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[#d8d0f2] bg-gradient-to-r from-[#f3efff] via-white to-[#eefbfc] p-5"><div className="flex items-center gap-4"><span className="grid size-12 place-items-center rounded-2xl bg-gradient-to-br from-[#7864f4] to-[#42bfd1] text-xl text-white shadow-lg"><TrophyOutlined /></span><div><span className="text-[10px] font-bold uppercase tracking-[.15em] text-[var(--purple)]">Kết quả gần nhất</span><strong className="mt-1 block text-lg text-[#354159]">{attempt.score}/{questions.length} câu đúng · {Math.round(attempt.score / questions.length * 100)}%</strong></div></div><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={resetQuiz}><ReloadOutlined className="showcase-button-icon" />Làm lại</button></div>}
    <div className="grid gap-4">{questions.map((question, questionIndex) => {
      const questionKey = question.id || String(questionIndex);
      const selectedAnswer = answers[questionKey];
      const options = question.options?.split(/\s*\/\s*|\n+/).filter(Boolean) ?? [];
      return <article className="rounded-2xl border border-[#e8e2f5] bg-[#fbfaff] p-5" key={questionKey}>
        <div className="flex items-start gap-3"><span className="grid size-8 shrink-0 place-items-center rounded-xl bg-[#eee9ff] text-xs font-bold text-[var(--purple)]">{questionIndex + 1}</span><strong className="pt-1 text-sm leading-6 text-[#465269]">{question.question}</strong></div>
        <div className="mt-4 grid gap-2 sm:grid-cols-2">{options.map((option, optionIndex) => {
          const optionKey = String.fromCharCode(65 + optionIndex);
          const isSelected = selectedAnswer === optionKey;
          const isCorrect = question.answer === optionKey;
          const resultClass = isSubmitted ? isCorrect ? "border-[#8ed2ba] bg-[#eefbf6] text-[#237b5f]" : isSelected ? "border-[#eda5b5] bg-[#fff1f4] text-[#bf3f5c]" : "border-[#e6e1f0] bg-white text-[#788298]" : isSelected ? "border-[#a994eb] bg-[#f1edff] text-[#6545cf] shadow-[0_5px_14px_#7146ef12]" : "border-[#e6e1f0] bg-white text-[#68748d] hover:border-[#cfc3ed] hover:bg-[#faf8ff]";
          return <button className={`flex min-h-12 items-center gap-3 rounded-xl border px-3 py-2 text-left text-xs transition ${resultClass}`} type="button" disabled={isSubmitted} aria-pressed={isSelected} onClick={() => setAnswers(current => ({ ...current, [questionKey]: optionKey }))} key={`${questionKey}-${optionKey}`}><span className={`grid size-7 shrink-0 place-items-center rounded-lg font-bold ${isSelected || isSubmitted && isCorrect ? "bg-white shadow-sm" : "bg-[#f4f2f8]"}`}>{optionKey}</span><span className="min-w-0 flex-1 leading-5">{option.replace(/^[A-D][).:\-]\s*/i, "")}</span>{isSubmitted && isCorrect ? <CheckCircleFilled className="text-[#32a77e]" /> : isSubmitted && isSelected ? <CloseCircleFilled className="text-[#d75370]" /> : null}</button>;
        })}</div>
        {isSubmitted && <p className={`mb-0 mt-3 flex items-center gap-2 text-xs font-semibold ${selectedAnswer === question.answer ? "text-[#2a9d73]" : "text-[#d14b68]"}`}>{selectedAnswer === question.answer ? <CheckCircleFilled /> : <CloseCircleFilled />}{selectedAnswer === question.answer ? "Trả lời chính xác" : `Đáp án đúng: ${question.answer}`}</p>}
      </article>;
    })}</div>
    {!isSubmitted && <div className="mt-5 flex flex-wrap items-center justify-between gap-3 border-t border-[#eeeaf6] pt-5"><span className="text-xs text-[#8791a5]">Đã trả lời {Object.keys(answers).length}/{questions.length} câu</span><button className="showcase-button showcase-button-primary flex cursor-pointer items-center gap-2 font-bold disabled:cursor-not-allowed disabled:opacity-45 disabled:hover:translate-y-0" type="button" disabled={!allAnswered} onClick={submitQuiz}><CheckOutlined className="showcase-button-icon" />Nộp đáp án</button></div>}
  </div>;
}

function MaterialDetail({ lessons, userId, lessonIndex, sectionIndex, onComplete, onOpenMaterial, onCourseComplete, onQuizFeedback }: { lessons: LessonResponse[]; userId?: string; lessonIndex: number; sectionIndex: number; onComplete: () => void; onOpenMaterial: (lessonIndex: number, sectionIndex: number) => void; onCourseComplete: () => void; onQuizFeedback: (feedback: QuizCoachFeedback | null) => void }) {
  const lesson = lessons[lessonIndex];
  const material = lesson?.sections[sectionIndex];
  if (!lesson || !material) return null;
  const hasNextSection = sectionIndex < lesson.sections.length - 1;
  const hasNextLesson = lessonIndex < lessons.length - 1;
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
      <a className={material.videoUrl ? "" : "unavailable"} href="#material-video" aria-label={material.videoUrl ? "Video" : "Video đang cập nhật"}><PlayCircleFilled aria-hidden="true" /><span>Video</span>{!material.videoUrl && <small>Sắp có</small>}</a>
      <a className={material.slideUrl ? "" : "unavailable"} href="#material-slide" aria-label={material.slideUrl ? "Slide" : "Slide đang cập nhật"}><FilePptOutlined aria-hidden="true" /><span>Slide</span>{!material.slideUrl && <small>Sắp có</small>}</a>
      <a className={material.quiz?.length ? "" : "unavailable"} href="#material-quiz" aria-label={material.quiz?.length ? "Quiz" : "Quiz đang cập nhật"}><QuestionCircleOutlined aria-hidden="true" /><span>Quiz</span>{!material.quiz?.length && <small>Sắp có</small>}</a>
    </nav>
    <div className="material-title-block"><span className="material-eyebrow">{lesson.title}</span><h1>{material.title}</h1><p>Khám phá đầy đủ tài liệu học tập của tiêu mục.</p></div>
    <section className="material-field-card material-summary-card" id="material-summary">
      <div className="material-field-heading"><span><FileTextOutlined /></span><div><small>SUMMARY</small><h2>Tóm tắt bài học</h2></div></div>
      <p>{material.summary || "Nội dung tóm tắt đang được cập nhật."}</p>
    </section>
    <section className="material-field-card material-reading-card" id="material-content">
      <div className="material-field-heading"><span><ReadOutlined /></span><div><small>CONTENT</small><h2>Nội dung chi tiết</h2></div></div>
      <div className="material-rich-text">{material.content ? material.content.split(". ").map((paragraph, index) => <p key={index}>{paragraph}{paragraph.endsWith(".") ? "" : "."}</p>) : <p>Nội dung bài học đang được cập nhật.</p>}</div>
    </section>
    <div className="material-media-grid">
      <section className="material-field-card material-media-card video" id="material-video"><div className="material-field-heading"><span><PlayCircleFilled /></span><div><small>VIDEO</small><h2>Video bài giảng</h2></div></div>{material.videoUrl ? <video className="aspect-video w-full rounded-2xl bg-black shadow-lg" controls preload="metadata" src={material.videoUrl}>Trình duyệt không hỗ trợ phát video.</video> : <EmptyMedia type="video" />}</section>
      <section className="material-field-card material-media-card slide" id="material-slide"><div className="material-field-heading"><span><FilePptOutlined /></span><div><small>SLIDE</small><h2>Slide bài giảng</h2></div></div>{material.slideUrl ? <div className="space-y-3"><div className="overflow-hidden rounded-2xl border border-[#eadfcf] bg-[#fffaf2] shadow-[0_8px_20px_#9d6f2b12]"><iframe className="aspect-video w-full border-0 bg-white" src={`https://view.officeapps.live.com/op/embed.aspx?src=${encodeURIComponent(material.slideUrl)}`} title={`Slide bài giảng: ${material.title}`} loading="lazy" allowFullScreen /></div><div className="flex flex-wrap items-center justify-between gap-3"><span className="text-[11px] leading-5 text-[#8992a3]">Bạn có thể xem và chuyển trang slide ngay tại đây.</span><a className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 text-xs font-bold" href={material.slideUrl} target="_blank" rel="noreferrer"><FilePptOutlined className="showcase-button-icon" />Mở / Tải Slide</a></div></div> : <EmptyMedia type="slide" />}</section>
    </div>
    <section className="material-field-card" id="material-quiz"><div className="material-field-heading"><span><QuestionCircleOutlined /></span><div><small>QUIZ</small><h2>Làm bài ôn tập</h2></div></div>{material.quiz?.length ? <QuizPractice questions={material.quiz} sectionId={material.id} sectionTitle={material.title} userId={userId} onFeedback={onQuizFeedback} /> : <div className="material-empty"><span><QuestionCircleOutlined /></span><strong>Quiz đang được cập nhật</strong><p>Câu hỏi ôn tập sẽ xuất hiện tại đây khi giáo viên xuất bản.</p></div>}</section>
    <footer className="material-completion-bar"><div><CheckOutlined /><span><strong>Đã học xong tiêu mục này?</strong><small>Đánh dấu hoàn thành để mở khóa nội dung tiếp theo.</small></span></div><button className="showcase-button showcase-button-primary material-completion-button" type="button" onClick={completeAndContinue}>{hasNextSection || hasNextLesson ? "Hoàn thành và tiếp theo" : "Hoàn thành khóa học"} <ArrowRightOutlined className="showcase-button-icon" /></button></footer>
  </main>;
}

export default function CourseContent({ lessons, userId, selectedLesson, selectedMaterial, onCompleteIntroduction, onOpenSurvey, onCompleteMaterial, onOpenMaterial, onCourseComplete, onQuizFeedback }: CourseContentProps) {
  if (selectedLesson === 0) return <CourseIntroduction onNext={() => { onCompleteIntroduction(); onOpenSurvey(); }} />;
  if (selectedMaterial) return <MaterialDetail key={`${selectedMaterial.lessonIndex}-${selectedMaterial.sectionIndex}`} lessons={lessons} userId={userId} {...selectedMaterial} onComplete={() => onCompleteMaterial(selectedMaterial.lessonIndex, selectedMaterial.sectionIndex)} onOpenMaterial={onOpenMaterial} onCourseComplete={onCourseComplete} onQuizFeedback={onQuizFeedback} />;

  const chapters: ChapterData[] = lessons.map((lesson, index) => ({ tag: `Bài ${index + 1}`, title: lesson.title, items: lesson.sections.map(section => section.title), locked: index > 0 }));

  return (
    <main className="content-panel"><h1><span><BookOutlined aria-hidden="true" /></span> Nội dung khoá học</h1><div className="timeline">
      <span className="timeline-line" /><div className="timeline-marker info"><InfoOutlined aria-hidden="true" /></div>
      <article className="chapter-card intro-card"><div className="chapter-header"><DownOutlined aria-hidden="true" /><strong>Giới thiệu chung về khóa học</strong></div><div className="chapter-items"><div className="chapter-item"><FileTextOutlined className="doc-icon" aria-hidden="true" /><span>Tổng quan khóa học</span></div></div></article>
      {chapters.map((chapter, index) => <div className="timeline-row" key={chapter.title}><div className={`timeline-marker ${chapter.complete ? "done" : chapter.locked ? "lock" : "pending"}`}>{chapter.locked ? <LockFilled aria-hidden="true" /> : <CheckOutlined aria-hidden="true" />}</div><Chapter chapter={chapter} index={index} /></div>)}
    </div></main>
  );
}
