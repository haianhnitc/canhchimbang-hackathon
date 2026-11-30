import { CheckOutlined, MenuFoldOutlined, MenuUnfoldOutlined } from "@ant-design/icons";
import CourseArtwork from "@/src/components/student/CourseArtwork";
import { VIDEO_COURSE_TITLE, VIDEO_LESSONS, videoCourseProgress } from "@/src/data/student/videoCourse";
import { formatTime } from "@/src/types/videoLesson";
import type { VideoAnswers } from "@/src/types/videoLesson";

interface VideoLessonSidebarProps {
  answers: VideoAnswers;
  selectedId: string;
  onSelect: (lessonId: string) => void;
  isOpen: boolean;
  onToggle: () => void;
}

/** Mục lục bên trái, dùng chung style với CourseSidebar. */
export default function VideoLessonSidebar({ answers, selectedId, onSelect, isOpen, onToggle }: VideoLessonSidebarProps) {
  const progress = videoCourseProgress(answers);
  const questions = VIDEO_LESSONS.flatMap(lesson => lesson.questions);
  const answered = questions.filter(question => answers[question.id] !== undefined).length;

  return <aside className={`course-sidebar ${isOpen ? "" : "collapsed"}`}>
    <div className="course-sidebar-top">
      <div className="course-preview">
        <CourseArtwork kind="education" compact />
        <div className="time-strip"><span>Câu đã làm</span><strong>{answered}/{questions.length}</strong></div>
      </div>
      <button className="sidebar-toggle" type="button" onClick={onToggle} aria-label={isOpen ? "Thu gọn danh sách bài" : "Mở danh sách bài"} aria-expanded={isOpen}>
        {isOpen ? <MenuFoldOutlined aria-hidden="true" /> : <MenuUnfoldOutlined aria-hidden="true" />}
      </button>
    </div>
    <div className="course-sidebar-content">
      <h2>{VIDEO_COURSE_TITLE}</h2>
      <div className="sidebar-progress-label">Tiến độ: {progress}%</div>
      <div className="progress-track"><span style={{ width: `${progress}%` }} /></div>
      <nav aria-label="Danh sách bài giảng" className="course-outline col-span-full mt-5 max-[760px]:mt-2 max-[760px]:max-h-44 max-[760px]:overflow-y-auto">
        {VIDEO_LESSONS.map((lesson, index) => {
          const done = lesson.questions.filter(question => answers[question.id] !== undefined).length;
          const isComplete = done === lesson.questions.length;
          const isSelected = lesson.id === selectedId;
          return <button type="button" key={lesson.id} onClick={() => onSelect(lesson.id)} aria-current={isSelected ? "true" : undefined} className={`outline-item ${isComplete ? "complete" : ""} ${isSelected ? "selected" : ""}`}>
            <span className="outline-status"><CheckOutlined aria-hidden="true" /></span>
            <span className="min-w-0">Bài {index + 1}. {lesson.title}<small className="mt-0.5 block text-[11px] font-normal text-[#7c879b]">{formatTime(lesson.duration)} · đã làm {done}/{lesson.questions.length} câu</small></span>
          </button>;
        })}
      </nav>
    </div>
  </aside>;
}
