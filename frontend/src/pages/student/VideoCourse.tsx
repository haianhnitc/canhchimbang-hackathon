import { ArrowLeftOutlined } from "@ant-design/icons";
import Head from "next/head";
import Link from "next/link";
import { useRef, useState } from "react";
import { useAuth } from "@/src/auth/AuthContext";
import AnsweredQuestions from "@/src/components/student/video/AnsweredQuestions";
import VideoQuizPlayer from "@/src/components/student/video/VideoQuizPlayer";
import type { VideoQuizPlayerHandle } from "@/src/components/student/video/VideoQuizPlayer";
import VideoLessonSidebar from "@/src/components/student/video/VideoLessonSidebar";
import { readVideoAnswers, saveVideoAnswers, VIDEO_LESSONS } from "@/src/data/student/videoCourse";
import StudentLayout from "@/src/layouts/StudentLayout";
import type { VideoAnswers } from "@/src/types/videoLesson";

interface VideoCourseProps {
  userId: string;
  isSidebarOpen: boolean;
  onToggleSidebar: () => void;
}

function VideoCourse({ userId, isSidebarOpen, onToggleSidebar }: VideoCourseProps) {
  const playerRef = useRef<VideoQuizPlayerHandle>(null);
  const [lessonId, setLessonId] = useState(VIDEO_LESSONS[0].id);
  const [answers, setAnswers] = useState<VideoAnswers>(() => readVideoAnswers(userId));
  const lesson = VIDEO_LESSONS.find(item => item.id === lessonId) ?? VIDEO_LESSONS[0];
  const answeredCount = lesson.questions.filter(question => answers[question.id] !== undefined).length;

  const saveAnswers = (change: (current: VideoAnswers) => VideoAnswers) => {
    setAnswers(current => {
      const next = change(current);
      saveVideoAnswers(userId, next);
      return next;
    });
  };

  const resetLesson = () => {
    playerRef.current?.restart();
    saveAnswers(current => Object.fromEntries(Object.entries(current).filter(([id]) => !lesson.questions.some(question => question.id === id))));
  };

  return <>
    <VideoLessonSidebar answers={answers} selectedId={lesson.id} onSelect={setLessonId} isOpen={isSidebarOpen} onToggle={onToggleSidebar} />
    <main className="h-dvh min-w-0 overflow-y-auto bg-[#f9f9ff] max-[760px]:h-auto">
      <header className="border-b border-[#e4e5ee] bg-white px-4 py-3 sm:px-8">
        <Link href="/student/Dashboard" className="flex w-fit items-center gap-2 text-xs font-bold !text-[#7146ef]"><ArrowLeftOutlined />Khóa học của tôi</Link>
      </header>
      {/* Giới hạn theo chiều cao để thanh điều khiển video không rơi khỏi màn hình. */}
      <div className="mx-auto w-full max-w-[max(720px,calc((100dvh-150px)*16/9))] p-4 sm:p-8">
        <VideoQuizPlayer key={lesson.id} ref={playerRef} lesson={lesson} answers={answers} onAnswer={(id, choice) => saveAnswers(current => ({ ...current, [id]: choice }))} />
        <h1 className="mb-1 mt-5 text-xl font-bold">{lesson.title}</h1>
        <p className="m-0 text-sm text-[#72809a]">{lesson.description}</p>
        <div className="mb-4 mt-6 border-b border-[#e4e0f2]"><h2 className="m-0 inline-block border-b-[3px] border-[#7146ef] pb-2 text-sm font-bold text-[#7146ef]">Câu hỏi đã làm ({answeredCount}/{lesson.questions.length})</h2></div>
        <AnsweredQuestions lesson={lesson} answers={answers} onReview={seconds => playerRef.current?.seekAndPlay(seconds)} onReset={resetLesson} />
      </div>
    </main>
  </>;
}

export default function StudentVideoCoursePage() {
  const { user } = useAuth();
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  return <>
    <Head><title>EduOne</title></Head>
    {/* responsive.css ép rail của learning-frame còn 68px, trên điện thoại phải trả lại cả chiều ngang. */}
    <StudentLayout className={`learning-frame max-[760px]:[&_.rail]:!w-full ${isSidebarOpen ? "" : "sidebar-collapsed"}`}>
      {user ? <VideoCourse key={user.id} userId={user.id} isSidebarOpen={isSidebarOpen} onToggleSidebar={() => setIsSidebarOpen(current => !current)} /> : null}
    </StudentLayout>
  </>;
}
