import { ArrowLeftOutlined, CheckCircleFilled, PlayCircleOutlined } from "@ant-design/icons";
import Head from "next/head";
import Link from "next/link";
import { useRef, useState } from "react";
import { useAuth } from "@/src/auth/AuthContext";
import AnsweredQuestions from "@/src/components/student/video/AnsweredQuestions";
import VideoQuizPlayer from "@/src/components/student/video/VideoQuizPlayer";
import type { VideoQuizPlayerHandle } from "@/src/components/student/video/VideoQuizPlayer";
import { readVideoAnswers, saveVideoAnswers, VIDEO_COURSE_TITLE, VIDEO_LESSONS, videoCourseProgress } from "@/src/data/student/videoCourse";
import StudentLayout from "@/src/layouts/StudentLayout";
import { formatTime } from "@/src/types/videoLesson";
import type { VideoAnswers } from "@/src/types/videoLesson";

function VideoCourse({ userId }: { userId: string }) {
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

  return <div className="min-w-0 bg-[#f9f9ff] max-[760px]:pb-20">
    <header className="flex flex-wrap items-center justify-between gap-3 border-b border-[#e4e5ee] bg-white px-4 py-3 sm:px-8">
      <div><Link href="/student/Dashboard" className="flex items-center gap-2 text-xs font-bold !text-[#7146ef]"><ArrowLeftOutlined />Khóa học của tôi</Link><strong className="mt-1 block text-base">{VIDEO_COURSE_TITLE}</strong></div>
      <span className="text-xs text-[#72809a]">{VIDEO_LESSONS.length} bài giảng · đã làm {videoCourseProgress(answers)}% câu hỏi</span>
    </header>
    <div className="mx-auto grid max-w-7xl gap-6 p-4 sm:p-8 lg:grid-cols-[minmax(0,1fr)_320px]">
      <main className="min-w-0">
        <VideoQuizPlayer key={lesson.id} ref={playerRef} lesson={lesson} answers={answers} onAnswer={(id, choice) => saveAnswers(current => ({ ...current, [id]: choice }))} />
        <h1 className="mb-1 mt-5 text-xl font-bold">{lesson.title}</h1>
        <p className="m-0 text-sm text-[#72809a]">{lesson.description}</p>
        <div className="mb-4 mt-6 border-b border-[#e4e0f2]"><h2 className="m-0 inline-block border-b-[3px] border-[#7146ef] pb-2 text-sm font-bold text-[#7146ef]">Câu hỏi đã làm ({answeredCount}/{lesson.questions.length})</h2></div>
        <AnsweredQuestions lesson={lesson} answers={answers} onReview={seconds => playerRef.current?.seekAndPlay(seconds)} onReset={resetLesson} />
      </main>
      <nav aria-label="Danh sách bài giảng" className="grid content-start gap-2">{VIDEO_LESSONS.map((item, index) => {
        const done = item.questions.filter(question => answers[question.id] !== undefined).length;
        const isCurrent = item.id === lesson.id;
        const isComplete = done === item.questions.length;
        return <button type="button" key={item.id} onClick={() => setLessonId(item.id)} aria-current={isCurrent ? "true" : undefined} className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-3 text-left ${isCurrent ? "border-[#7146ef] bg-[#f1edff]" : "border-[#e8e5f3] bg-white hover:border-[#c4b5f5]"}`}>
          <span className={`mt-0.5 text-xl ${isComplete ? "text-[#32a77e]" : "text-[#7146ef]"}`}>{isComplete ? <CheckCircleFilled /> : <PlayCircleOutlined />}</span>
          <span className="min-w-0"><strong className="block text-sm">Bài {index + 1}. {item.title}</strong><small className="text-xs text-[#72809a]">{formatTime(item.duration)} · đã làm {done}/{item.questions.length} câu</small></span>
        </button>;
      })}</nav>
    </div>
  </div>;
}

export default function StudentVideoCoursePage() {
  const { user } = useAuth();
  return <>
    <Head><title>EduOne</title></Head>
    <StudentLayout className="grid-cols-[82px_minmax(0,1fr)] max-[760px]:grid-cols-1">
      {user ? <VideoCourse key={user.id} userId={user.id} /> : null}
    </StudentLayout>
  </>;
}
