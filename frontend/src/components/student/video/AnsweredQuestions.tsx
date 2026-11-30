import { CheckCircleFilled, CloseCircleFilled, PlayCircleOutlined, ReloadOutlined } from "@ant-design/icons";
import QuestionCode from "./QuestionCode";
import { formatTime } from "@/src/types/videoLesson";
import type { VideoAnswers, VideoLesson } from "@/src/types/videoLesson";

/** Bấm vào mốc thì xem lại đoạn trước câu hỏi. */
const REVIEW_LEAD_SECONDS = 10;

interface AnsweredQuestionsProps {
  lesson: VideoLesson;
  answers: VideoAnswers;
  onReview: (seconds: number) => void;
  onReset: () => void;
}

export default function AnsweredQuestions({ lesson, answers, onReview, onReset }: AnsweredQuestionsProps) {
  const done = lesson.questions.filter(question => answers[question.id] !== undefined);
  const correct = done.filter(question => answers[question.id] === question.answer).length;
  const remaining = lesson.questions.length - done.length;

  if (done.length === 0) return <p className="m-0 rounded-2xl border border-dashed border-[#d8d0f2] bg-white p-8 text-center text-sm text-[#72809a]">Chưa có câu nào. Xem video, câu hỏi sẽ hiện lên và được lưu tại đây.</p>;

  return <div className="grid gap-3">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <strong className="text-sm">Đúng {correct}/{done.length} câu đã làm{remaining > 0 ? ` · còn ${remaining} câu trong video` : ""}</strong>
      <button type="button" onClick={onReset} className="flex cursor-pointer items-center gap-2 rounded-lg border border-[#d8d0f2] bg-white px-3 py-2 text-xs font-bold text-[#7146ef]"><ReloadOutlined />Làm lại bài này</button>
    </div>
    {lesson.questions.map((question, index) => {
      const choice = answers[question.id];
      if (choice === undefined) return null;
      const isRight = choice === question.answer;
      return <article key={question.id} className="rounded-2xl border border-[#e8e2f5] bg-white p-4 sm:p-5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className={`flex items-center gap-2 text-xs font-bold ${isRight ? "text-[#238563]" : "text-[#c33f5b]"}`}>{isRight ? <CheckCircleFilled /> : <CloseCircleFilled />}Câu {index + 1} · {isRight ? "Đúng" : "Sai"}</span>
          <button type="button" onClick={() => onReview(Math.max(0, question.time - REVIEW_LEAD_SECONDS))} className="flex cursor-pointer items-center gap-2 rounded-full border-0 bg-[#eee9ff] px-3 py-1.5 text-xs font-bold text-[#7146ef]" title="Xem lại đoạn này"><PlayCircleOutlined />{formatTime(question.time)}</button>
        </div>
        <h3 className="mb-0 mt-2 text-sm font-bold leading-6">{question.question}</h3>
        {question.code && <QuestionCode code={question.code} />}
        <ul className="m-0 mt-3 grid list-none gap-2 p-0 sm:grid-cols-2">{question.options.map((option, optionIndex) => {
          const isCorrect = optionIndex === question.answer;
          const isChosen = optionIndex === choice;
          const state = isCorrect ? "border-[#8ed2ba] bg-[#eefbf6] text-[#1f6f53]" : isChosen ? "border-[#eda5b5] bg-[#fff1f4] text-[#b0354f]" : "border-[#ece9f5] text-[#68748d]";
          return <li key={option} className={`flex items-center gap-2 rounded-xl border px-3 py-2 text-xs ${state}`}><strong>{String.fromCharCode(65 + optionIndex)}.</strong><span className="min-w-0 flex-1">{option}</span>{isChosen && <small className="shrink-0 font-bold">Bạn chọn</small>}</li>;
        })}</ul>
        <p className="mb-0 mt-3 rounded-xl bg-[#f7f5ff] p-3 text-xs leading-6 text-[#465269]"><strong>Giải thích: </strong>{question.explanation}</p>
      </article>;
    })}
  </div>;
}
