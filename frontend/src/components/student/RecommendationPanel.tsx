import {
  BulbOutlined,
  CalendarOutlined,
  CheckOutlined,
  CloseOutlined,
  ClockCircleOutlined,
  FlagOutlined,
  FilePptOutlined,
  PlayCircleOutlined,
  QuestionCircleOutlined,
  ReloadOutlined,
  RocketOutlined,
  UserOutlined,
} from "@ant-design/icons";
import { useState } from "react";
import type { RecommendationData } from "@/src/data/student/courseProgressStorage";
import type { QuizCoachFeedback, RecommendedQuizQuestion } from "@/src/data/student/quizRecommendationMock";
import MascotIcon from "./MascotIcon";

interface RecommendationPanelProps {
  recommendation?: RecommendationData;
  quizFeedback?: QuizCoachFeedback | null;
  userName: string;
  onClose: () => void;
}

function formatNumber(value: number) {
  return new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 1 }).format(value);
}

function SuggestedQuestion({ question, index }: { question: RecommendedQuizQuestion; index: number }) {
  const [selectedAnswer, setSelectedAnswer] = useState("");
  const [isChecked, setIsChecked] = useState(false);
  const options = question.options?.split(/\s*\/\s*|\n+/).filter(Boolean) ?? [];
  const isCorrect = selectedAnswer === question.answer;

  return <article className="overflow-hidden rounded-2xl border border-[#ddd4f7] bg-white shadow-[0_10px_30px_#5b4e830d]">
    <div className="flex items-start gap-3 border-b border-[#eee9f8] bg-gradient-to-r from-[#f6f2ff] to-white p-4"><span className="grid size-9 shrink-0 place-items-center rounded-xl bg-gradient-to-br from-[#7657e6] to-[#43bfd1] text-xs font-bold text-white">{index + 1}</span><div><small className="text-[9px] font-bold tracking-[.12em] text-[var(--purple)]">CÂU HỎI GỢI Ý</small><strong className="mt-1 block text-sm leading-5 text-[#435068]">{question.question}</strong></div></div>
    <div className="grid gap-2 p-4">{options.map((option, optionIndex) => {
      const optionKey = String.fromCharCode(65 + optionIndex);
      const isSelected = selectedAnswer === optionKey;
      const resultClass = isChecked
        ? optionKey === question.answer ? "border-[#8ed2ba] bg-[#eefbf6] text-[#237b5f]" : isSelected ? "border-[#eda5b5] bg-[#fff1f4] text-[#bf3f5c]" : "border-[#e9e5f2] bg-white text-[#788298]"
        : isSelected ? "border-[#a994eb] bg-[#f1edff] text-[#6545cf]" : "border-[#e9e5f2] bg-white text-[#68748d] hover:border-[#cfc3ed]";
      return <button className={`flex items-center gap-2 rounded-xl border px-3 py-2 text-left text-xs transition ${resultClass}`} type="button" disabled={isChecked} aria-pressed={isSelected} onClick={() => setSelectedAnswer(optionKey)} key={optionKey}><span className="grid size-7 shrink-0 place-items-center rounded-lg bg-white font-bold shadow-sm">{optionKey}</span><span>{option.replace(/^[A-D][).:\-]\s*/i, "")}</span></button>;
    })}</div>
    <div className="border-t border-[#eee9f8] p-4 pt-3">{isChecked && <p className={`mb-3 mt-0 text-xs font-semibold ${isCorrect ? "text-[#289775]" : "text-[#d14b68]"}`}>{isCorrect ? "Chính xác! Em đã nắm lại kiến thức này." : `Chưa đúng. Đáp án là ${question.answer}, em thử lại nhé.`}</p>}<button className={`showcase-button ${isChecked && !isCorrect ? "showcase-button-secondary" : "showcase-button-primary"} flex w-full cursor-pointer items-center justify-center gap-2 text-xs font-bold disabled:cursor-not-allowed disabled:opacity-45`} type="button" disabled={!selectedAnswer} onClick={() => { if (isChecked) { setSelectedAnswer(""); setIsChecked(false); } else setIsChecked(true); }}>{isChecked && !isCorrect ? <><ReloadOutlined />Làm lại câu gợi ý</> : "Kiểm tra đáp án"}</button></div>
  </article>;
}

export default function RecommendationPanel({ recommendation, quizFeedback, userName, onClose }: RecommendationPanelProps) {
  const hasStats = recommendation && (recommendation.weekly_study_hours || recommendation.estimated_completion_weeks || recommendation.study_plan.length > 0);

  return (
    <section className="recommendation-panel" role="dialog" aria-modal="false" aria-label="Lộ trình học tập cá nhân hóa">
      <header className="recommendation-panel-header">
        <div className="recommendation-panel-identity">
          <span className="recommendation-panel-mascot"><MascotIcon /></span>
          <span>
            <small>AI LEARNING MENTOR</small>
            <strong>{quizFeedback ? `Gợi ý ôn tập cho ${userName}` : `Lộ trình dành riêng cho ${userName}`}</strong>
          </span>
        </div>
        <button type="button" onClick={onClose} aria-label="Đóng lộ trình học tập"><CloseOutlined /></button>
      </header>

      <div className="recommendation-panel-scroll">
        {quizFeedback && <section className="space-y-4">
          <div className="rounded-3xl border border-[#ded5ff] bg-gradient-to-br from-[#f5f1ff] via-white to-[#eefbfc] p-5 shadow-[0_14px_35px_#5b4e8310]">
            <div className="flex items-start gap-3"><span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-gradient-to-br from-[#7657e6] to-[#43bfd1] text-lg text-white"><BulbOutlined /></span><div><small className="text-[9px] font-bold tracking-[.14em] text-[var(--purple)]">PHẢN HỒI SAU QUIZ</small><h2 className="mb-0 mt-1 text-lg font-bold text-[#354159]">Mình đã tìm ra phần em cần ôn lại</h2></div></div>
            <p className="mb-0 mt-4 text-sm leading-6 text-[#66738b]">Dựa trên các câu chưa đúng trong section <strong className="text-[#4c3e78]">“{quizFeedback.sectionTitle}”</strong>, em hãy xem các gợi ý bên dưới.</p>
          </div>

          {quizFeedback.incorrectEvenQuestionNumbers.length > 0 && <div className="rounded-3xl border border-[#f1ddc9] bg-[#fffaf3] p-5 shadow-[0_12px_32px_#a874300d]">
            <div className="flex items-start gap-3"><span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#fff0d8] text-lg text-[#d8872f]"><PlayCircleOutlined /></span><div><small className="text-[9px] font-bold tracking-[.13em] text-[#c77928]">ÔN LẠI HỌC LIỆU</small><h3 className="mb-0 mt-1 text-base font-bold text-[#4b556b]">Xem lại video và bài giảng</h3></div></div>
            <p className="mb-0 mt-3 text-xs leading-5 text-[#778197]">Em chưa đúng câu {quizFeedback.incorrectEvenQuestionNumbers.join(", ")}. Hãy xem lại nội dung của section này rồi quay lại làm quiz.</p>
            <div className="mt-4 grid grid-cols-2 gap-2"><a className="showcase-button showcase-button-secondary flex items-center justify-center gap-2 text-xs font-bold" href="#material-video" onClick={onClose}><PlayCircleOutlined />Xem video</a><a className="showcase-button showcase-button-secondary flex items-center justify-center gap-2 text-xs font-bold" href="#material-slide" onClick={onClose}><FilePptOutlined />Xem bài giảng</a></div>
          </div>}

          {quizFeedback.incorrectOddQuestionNumbers.length > 0 && <div className="rounded-3xl border border-[#ddd5f7] bg-[#faf8ff] p-5">
            <div className="mb-4 flex items-start gap-3"><span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#eee8ff] text-lg text-[var(--purple)]"><QuestionCircleOutlined /></span><div><small className="text-[9px] font-bold tracking-[.13em] text-[var(--purple)]">LUYỆN TẬP BỔ SUNG</small><h3 className="mb-0 mt-1 text-base font-bold text-[#4b556b]">Thử lại với câu hỏi gợi ý</h3><p className="mb-0 mt-1 text-xs text-[#8791a5]">Gợi ý từ các câu {quizFeedback.incorrectOddQuestionNumbers.join(", ")} em chưa làm đúng.</p></div></div>
            <div className="space-y-3">{quizFeedback.suggestedQuestions.map((question, index) => <SuggestedQuestion question={question} index={index} key={question.id} />)}</div>
          </div>}
        </section>}

        {recommendation && <section className="recommendation-profile-card">
          <div className="recommendation-section-title">
            <span><UserOutlined /></span>
            <div><small>PHÂN TÍCH TỪ KHẢO SÁT</small><h2>Hồ sơ học tập của em</h2></div>
          </div>
          <p>{recommendation.learner_profile || "Lộ trình đã được cá nhân hóa dựa trên câu trả lời khảo sát của em."}</p>
          {recommendation.focus_topics.length > 0 && (
            <div className="recommendation-focus-topics">
              <span>Chủ đề em quan tâm</span>
              <div>{recommendation.focus_topics.map(topic => <strong key={topic}>#{topic}</strong>)}</div>
            </div>
          )}
        </section>}

        {hasStats && (
          <div className="recommendation-stats">
            {recommendation?.weekly_study_hours && <article><span><ClockCircleOutlined /></span><div><strong>{formatNumber(recommendation.weekly_study_hours)} giờ</strong><small>Mỗi tuần</small></div></article>}
            {recommendation?.estimated_completion_weeks && <article><span><CalendarOutlined /></span><div><strong>{formatNumber(recommendation.estimated_completion_weeks)} tuần</strong><small>Dự kiến hoàn thành</small></div></article>}
            {recommendation && recommendation.study_plan.length > 0 && <article><span><FlagOutlined /></span><div><strong>{recommendation.study_plan.length} chặng</strong><small>Trong lộ trình</small></div></article>}
          </div>
        )}

        {recommendation && recommendation.study_plan.length > 0 && (
          <section className="recommendation-content-section">
            <div className="recommendation-content-heading">
              <span><BulbOutlined /></span>
              <div><small>LỘ TRÌNH ĐỀ XUẤT</small><h2>Kế hoạch học tập</h2></div>
            </div>
            <div className="recommendation-roadmap">
              {recommendation.study_plan.map((stage, index) => (
                <article className="recommendation-stage" key={`${stage.stage}-${index}`}>
                  <span className="recommendation-stage-number">{index + 1}</span>
                  <div className="recommendation-stage-card">
                    <header>
                      <h3>{stage.stage || `Chặng ${index + 1}`}</h3>
                      {stage.duration_weeks > 0 && <span>{stage.duration_weeks} tuần</span>}
                    </header>
                    {stage.goal && <p><FlagOutlined /> <span><strong>Mục tiêu:</strong> {stage.goal}</span></p>}
                    {stage.topics.length > 0 && <ul>{stage.topics.map(topic => <li key={topic}><CheckOutlined /> <span>{topic}</span></li>)}</ul>}
                  </div>
                </article>
              ))}
            </div>
          </section>
        )}

        {recommendation && recommendation.recommended_projects.length > 0 && (
          <section className="recommendation-content-section recommendation-project-section">
            <div className="recommendation-content-heading">
              <span><RocketOutlined /></span>
              <div><small>HỌC QUA SẢN PHẨM</small><h2>Dự án phù hợp với em</h2></div>
            </div>
            <div className="recommendation-projects">
              {recommendation.recommended_projects.map((project, index) => (
                <article key={project}><span>{String(index + 1).padStart(2, "0")}</span><p>{project}</p></article>
              ))}
            </div>
          </section>
        )}
      </div>
    </section>
  );
}
