import { CaretRightFilled, CheckCircleFilled, CloseCircleFilled, FullscreenExitOutlined, FullscreenOutlined, MutedOutlined, PauseOutlined, SoundOutlined } from "@ant-design/icons";
import { useEffect, useImperativeHandle, useRef, useState } from "react";
import type { Ref } from "react";
import QuestionCode from "./QuestionCode";
import { formatTime } from "@/src/types/videoLesson";
import type { VideoAnswers, VideoLesson } from "@/src/types/videoLesson";

/** Thời gian hiện đúng/sai trước khi phát tiếp. */
const FEEDBACK_MS = 2000;

export interface VideoQuizPlayerHandle {
  seekAndPlay: (seconds: number) => void;
  restart: () => void;
}

interface VideoQuizPlayerProps {
  lesson: VideoLesson;
  answers: VideoAnswers;
  onAnswer: (questionId: string, choice: number) => void;
  ref?: Ref<VideoQuizPlayerHandle>;
}

export default function VideoQuizPlayer({ lesson, answers, onAnswer, ref }: VideoQuizPlayerProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const answersRef = useRef(answers);
  const feedbackTimer = useRef<number | undefined>(undefined);
  const [activeId, setActiveId] = useState<string | null>(null);
  const activeIdRef = useRef<string | null>(null);
  const [time, setTime] = useState(0);
  const [duration, setDuration] = useState(lesson.duration);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isMuted, setIsMuted] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);

  const activeIndex = lesson.questions.findIndex(question => question.id === activeId);
  const active = lesson.questions[activeIndex];
  const chosen = active ? answers[active.id] : undefined;
  const isAnswered = chosen !== undefined;

  const setActive = (id: string | null) => {
    activeIdRef.current = id;
    setActiveId(id);
  };

  /** Dừng tại câu chưa làm sớm nhất đã đi qua, nên tua vượt cũng bị kéo về. */
  const checkQuestion = () => {
    const video = videoRef.current;
    if (!video || activeIdRef.current) return;
    const due = lesson.questions.find(question => answersRef.current[question.id] === undefined && video.currentTime >= question.time);
    if (!due) return;
    setActive(due.id);
    video.pause();
    video.currentTime = due.time;
    setTime(due.time);
  };

  useEffect(() => {
    answersRef.current = answers;
  }, [answers]);

  // timeupdate chỉ bắn vài lần mỗi giây, dò theo khung hình để dừng đúng mốc.
  useEffect(() => {
    if (!isPlaying) return;
    let frame = 0;
    const tick = () => {
      checkQuestion();
      frame = window.requestAnimationFrame(tick);
    };
    frame = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(frame);
  });

  useEffect(() => {
    const syncFullscreen = () => setIsFullscreen(document.fullscreenElement === containerRef.current);
    document.addEventListener("fullscreenchange", syncFullscreen);
    return () => {
      document.removeEventListener("fullscreenchange", syncFullscreen);
      window.clearTimeout(feedbackTimer.current);
    };
  }, []);

  const play = () => {
    if (activeIdRef.current) return;
    void videoRef.current?.play().catch(() => setIsPlaying(false));
  };

  const togglePlay = () => {
    if (videoRef.current?.paused) play();
    else videoRef.current?.pause();
  };

  const seek = (seconds: number) => {
    const video = videoRef.current;
    if (!video || activeIdRef.current) return;
    video.currentTime = seconds;
    setTime(seconds);
    checkQuestion();
  };

  useImperativeHandle(ref, () => ({
    restart: () => {
      window.clearTimeout(feedbackTimer.current);
      setActive(null);
      const video = videoRef.current;
      if (!video) return;
      video.pause();
      video.currentTime = 0;
      setTime(0);
    },
    seekAndPlay: seconds => {
      seek(seconds);
      play();
      containerRef.current?.scrollIntoView({ behavior: "smooth", block: "nearest" });
    },
  }));

  const resume = () => {
    window.clearTimeout(feedbackTimer.current);
    setActive(null);
    // Còn câu khác cùng mốc thì hỏi tiếp, không thì phát.
    checkQuestion();
    play();
  };

  const choose = (choice: number) => {
    if (!active || isAnswered) return;
    answersRef.current = { ...answersRef.current, [active.id]: choice };
    onAnswer(active.id, choice);
    feedbackTimer.current = window.setTimeout(resume, FEEDBACK_MS);
  };

  const toggleFullscreen = () => {
    if (document.fullscreenElement) void document.exitFullscreen();
    // Phóng cả khung để lớp câu hỏi đi theo. iPhone không hỗ trợ nên phát tại chỗ.
    else void containerRef.current?.requestFullscreen?.();
  };

  const controlClass = "grid size-9 shrink-0 cursor-pointer place-items-center rounded-lg border-0 bg-transparent text-lg text-white hover:bg-white/15 disabled:cursor-not-allowed disabled:opacity-40";

  return <div ref={containerRef} className={`flex flex-col overflow-hidden bg-[#0f0d24] ${isFullscreen ? "h-full justify-center" : "rounded-2xl shadow-lg"}`}>
    {/* Xếp chồng bằng grid để khung tự cao thêm khi câu hỏi dài hơn video. */}
    <div className={`relative w-full ${isFullscreen ? "min-h-0 flex-1" : "grid grid-cols-[minmax(0,1fr)]"}`}>
      <video ref={videoRef} className={`cursor-pointer ${isFullscreen ? "absolute inset-0 size-full" : "aspect-video w-full self-center [grid-area:1/1]"}`} src={lesson.video} preload="auto" playsInline disablePictureInPicture
        onClick={togglePlay}
        onPlay={() => { if (activeIdRef.current) videoRef.current?.pause(); else setIsPlaying(true); }}
        onPause={() => setIsPlaying(false)}
        onTimeUpdate={event => { setTime(event.currentTarget.currentTime); checkQuestion(); }}
        onSeeking={checkQuestion}
        onLoadedMetadata={event => setDuration(event.currentTarget.duration)} />

      {!isPlaying && !active && <button type="button" onClick={play} aria-label="Phát video" className="absolute left-1/2 top-1/2 grid size-20 -translate-x-1/2 -translate-y-1/2 cursor-pointer place-items-center rounded-full border-0 bg-[#7146ef] text-4xl text-white shadow-xl hover:scale-105"><CaretRightFilled /></button>}

      {active && <div className={`z-10 flex bg-[#0f0d24]/85 p-3 backdrop-blur-sm sm:p-6 ${isFullscreen ? "absolute inset-0 overflow-y-auto" : "relative [grid-area:1/1]"}`} role="dialog" aria-label="Câu hỏi trong video">
        <div className="m-auto w-full max-w-2xl rounded-2xl bg-white p-4 shadow-2xl sm:p-6">
          <div className="flex items-center justify-between gap-3 text-xs font-bold text-[#7146ef]"><span>Câu {activeIndex + 1}/{lesson.questions.length}</span><span>Mốc {formatTime(active.time)}</span></div>
          <h3 className="mb-0 mt-2 text-sm font-bold leading-6 text-[#172039] sm:text-lg">{active.question}</h3>
          {active.code && <QuestionCode code={active.code} />}
          <div className="mt-3 grid gap-2 sm:grid-cols-2">{active.options.map((option, index) => {
            const isCorrect = isAnswered && index === active.answer;
            const isWrong = isAnswered && index === chosen && !isCorrect;
            const state = isCorrect ? "border-[#32a77e] bg-[#eefbf6] text-[#1f6f53]" : isWrong ? "border-[#d75370] bg-[#fff1f4] text-[#b0354f]" : "border-[#e2ddf2] bg-white text-[#3d4963] enabled:hover:border-[#7146ef] enabled:hover:bg-[#f4f0ff]";
            return <button type="button" key={option} disabled={isAnswered} onClick={() => choose(index)} className={`flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border-2 px-3 py-2 text-left text-xs transition disabled:cursor-default sm:text-sm ${state}`}>
              <span className="grid size-7 shrink-0 place-items-center rounded-lg bg-[#f2effb] font-bold">{String.fromCharCode(65 + index)}</span>
              <span className="min-w-0 flex-1">{option}</span>
              {isCorrect ? <CheckCircleFilled /> : isWrong ? <CloseCircleFilled /> : null}
            </button>;
          })}</div>
          {isAnswered && <div className="mt-3 flex flex-wrap items-center justify-between gap-3" aria-live="polite">
            <strong className={`text-sm ${chosen === active.answer ? "text-[#238563]" : "text-[#c33f5b]"}`}>{chosen === active.answer ? "Chính xác!" : "Chưa đúng."} <span className="font-normal text-[#72809a]">Video sẽ phát tiếp…</span></strong>
            <button type="button" onClick={resume} className="cursor-pointer rounded-lg border-0 bg-[#7146ef] px-4 py-2 text-xs font-bold text-white">Tiếp tục ngay</button>
          </div>}
        </div>
      </div>}
    </div>

    <div className="flex items-center gap-2 px-3 py-2 text-white">
      <button type="button" className={controlClass} onClick={togglePlay} disabled={Boolean(active)} aria-label={isPlaying ? "Tạm dừng" : "Phát"}>{isPlaying ? <PauseOutlined /> : <CaretRightFilled />}</button>
      <span className="shrink-0 text-xs tabular-nums">{formatTime(time)} / {formatTime(duration)}</span>
      <div className="relative mx-2 flex h-9 min-w-0 flex-1 items-center">
        <input type="range" min={0} max={duration} step={0.1} value={Math.min(time, duration)} disabled={Boolean(active)} onChange={event => seek(Number(event.target.value))} aria-label="Tua video" className="w-full cursor-pointer accent-[#7146ef] [color-scheme:light]" />
        {lesson.questions.map((question, index) => {
          const choice = answers[question.id];
          const tone = choice === undefined ? "bg-[#ffc53d]" : choice === question.answer ? "bg-[#32c48d]" : "bg-[#f0607f]";
          return <span key={question.id} title={`Câu ${index + 1} · ${formatTime(question.time)}`} className={`pointer-events-none absolute top-1/2 size-3 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white ${tone}`} style={{ left: `${(question.time / duration) * 100}%` }} />;
        })}
      </div>
      <button type="button" className={controlClass} onClick={() => { const video = videoRef.current; if (video) { video.muted = !video.muted; setIsMuted(video.muted); } }} aria-label={isMuted ? "Bật tiếng" : "Tắt tiếng"}>{isMuted ? <MutedOutlined /> : <SoundOutlined />}</button>
      <button type="button" className={controlClass} onClick={toggleFullscreen} aria-label="Toàn màn hình">{isFullscreen ? <FullscreenExitOutlined /> : <FullscreenOutlined />}</button>
    </div>
  </div>;
}
