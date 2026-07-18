import {
  BulbOutlined,
  CheckCircleFilled,
  ClockCircleOutlined,
  CodeOutlined,
  LeftOutlined,
  RightOutlined,
  SafetyCertificateOutlined,
  UserOutlined,
  WarningOutlined,
} from "@ant-design/icons";
import { useEffect, useMemo, useRef, useState } from "react";
import { API_BASE_URL } from "@/src/auth/AuthContext";
import {
  readCourseProgress,
  sanitizeRecommendationData,
  updateCourseProgress,
} from "@/src/data/student/courseProgressStorage";
import type { RecommendationData } from "@/src/data/student/courseProgressStorage";

type QuestionType = "single" | "multiple" | "scale";

interface SurveyQuestion {
  id: string;
  group: string;
  prompt: string;
  type: QuestionType;
  options?: string[];
  maxChoices?: number;
  code?: string;
}

const surveyGroups = [
  { title: "Hồ sơ & điều kiện", description: "Giúp chúng tôi hiểu điều kiện học tập hiện tại của em.", icon: UserOutlined, color: "from-[#7b64e8] to-[#a58ff1]" },
  { title: "Mục tiêu & cách học", description: "Cá nhân hóa nội dung theo sở thích và mục tiêu của em.", icon: BulbOutlined, color: "from-[#e879b4] to-[#f2a1c9]" },
  { title: "Rủi ro & duy trì", description: "Nhận diện sớm những hỗ trợ em có thể cần trong khóa học.", icon: WarningOutlined, color: "from-[#ef9a58] to-[#f5bd6c]" },
  { title: "Chẩn đoán năng lực", description: "Một vài câu ngắn để lựa chọn điểm bắt đầu phù hợp.", icon: CodeOutlined, color: "from-[#27b8d0] to-[#6dd9e6]" },
];

const questions: SurveyQuestion[] = [
  { id: "Q01", group: "Hồ sơ & điều kiện", prompt: "Em thuộc nhóm tuổi nào?", type: "single", options: ["13–14", "15–16", "17"] },
  { id: "Q02", group: "Hồ sơ & điều kiện", prompt: "Em đang học lớp nào?", type: "single", options: ["Lớp 7", "Lớp 8", "Lớp 9", "Lớp 10", "Lớp 11", "Lớp 12", "Khác"] },
  { id: "Q03", group: "Hồ sơ & điều kiện", prompt: "Mức kinh nghiệm lập trình gần nhất với em là gì?", type: "single", options: ["Chưa từng học", "Đã học Scratch/lập trình khối", "Đã học Python dưới 3 tháng", "Đã học Python 3–12 tháng", "Đã học Python trên 1 năm", "Đã học ngôn ngữ khác"] },
  { id: "Q04", group: "Hồ sơ & điều kiện", prompt: "Mức độ độc lập cao nhất của em khi làm một chương trình là gì?", type: "single", options: ["Chưa từng hoàn thành", "Làm được khi hướng dẫn từng bước", "Làm được khi có vài gợi ý", "Gần như tự làm", "Hoàn toàn tự làm"] },
  { id: "Q05", group: "Hồ sơ & điều kiện", prompt: "Em đã sử dụng ChatGPT, Gemini hoặc công cụ GenAI tương tự ở mức nào?", type: "single", options: ["Chưa từng dùng", "Đã thử 1–2 lần", "Thỉnh thoảng dùng", "Thường xuyên dùng"] },
  { id: "Q06", group: "Hồ sơ & điều kiện", prompt: "Thiết bị chính em dùng để học là gì?", type: "single", options: ["Máy tính cá nhân", "Máy tính dùng chung", "Máy tính bảng", "Điện thoại", "Chưa có thiết bị phù hợp"] },
  { id: "Q07", group: "Hồ sơ & điều kiện", prompt: "Em đã cài đặt và chạy được Thonny chưa?", type: "single", options: ["Đã chạy được", "Đã cài nhưng đang lỗi", "Chưa cài", "Không biết Thonny là gì", "Cần người hướng dẫn"] },
  { id: "Q08", group: "Hồ sơ & điều kiện", prompt: "Kết nối Internet của em thường như thế nào?", type: "single", options: ["Ổn định", "Đôi khi gián đoạn", "Thường xuyên gián đoạn", "Chỉ có Internet ở một số thời điểm"] },
  { id: "Q09", group: "Hồ sơ & điều kiện", prompt: "Mỗi tuần em có thể dành bao nhiêu thời gian ngoài buổi học cho khóa này?", type: "single", options: ["Dưới 1 giờ", "1–2 giờ", "3–4 giờ", "Trên 4 giờ"] },
  { id: "Q10", group: "Mục tiêu & cách học", prompt: "Ba mục tiêu quan trọng nhất khiến em tham gia khóa học là gì?", type: "multiple", maxChoices: 3, options: ["Hiểu tư duy lập trình", "Học Python", "Chuẩn bị học AI", "Làm một dự án", "Tạo game/ứng dụng", "Định hướng nghề nghiệp", "Học cùng bạn bè"] },
  { id: "Q11", group: "Mục tiêu & cách học", prompt: "Cuối khóa, em muốn tự làm được sản phẩm nào nhất?", type: "multiple", maxChoices: 2, options: ["Chương trình tiện ích", "Trò chơi", "Hoạt họa/hình ảnh", "Ứng dụng có giao diện", "Sản phẩm có dùng GenAI", "Dự án khác"] },
  { id: "Q12", group: "Mục tiêu & cách học", prompt: "Ba chủ đề khiến em hứng thú nhất là gì?", type: "multiple", maxChoices: 3, options: ["Game", "Không gian", "Môi trường", "Âm nhạc", "Thể thao", "Nghệ thuật", "Khoa học", "Đời sống", "Công nghệ"] },
  { id: "Q13", group: "Mục tiêu & cách học", prompt: "Ba hình thức học giúp em dễ hiểu nhất là gì?", type: "multiple", maxChoices: 3, options: ["Video ngắn", "Thầy cô giải thích", "Bài đọc", "Ví dụ code", "Thực hành trực tiếp", "Trò chơi/thử thách", "Học cùng nhóm"] },
  { id: "Q14", group: "Mục tiêu & cách học", prompt: "Khi gặp bài khó, hai kiểu hỗ trợ nào em muốn nhận trước?", type: "multiple", maxChoices: 2, options: ["Ví dụ dễ hơn", "Video giải thích ngắn", "Gợi ý từng bước", "Hỏi trợ lý AI", "Hỏi giáo viên/trợ giảng", "Học cùng bạn"] },
  { id: "Q15", group: "Rủi ro & duy trì", prompt: "Những điều nào có thể khiến em khó hoàn thành khóa học?", type: "multiple", options: ["Thiếu thời gian", "Lịch học trùng", "Mạng/thiết bị", "Bài quá khó", "Bài quá dài", "Không biết hỏi ai", "Dễ mất động lực", "Chưa thấy mục tiêu phù hợp", "Không có trở ngại đáng kể"] },
  { id: "Q16", group: "Rủi ro & duy trì", prompt: "Khả năng em sẽ hoàn thành toàn bộ khóa học hiện ở mức nào?", type: "scale" },
  { id: "Q17", group: "Chẩn đoán năng lực", prompt: "Đoạn code nào nhập tuổi và tăng tuổi thêm 1 mà không gây lỗi kiểu dữ liệu?", type: "single", options: ["A. age = input(); print(age + 1)", "B. age = int(input()); print(age + 1)", "C. age = str(input()); print(age + 1)", "D. age = input(1); print(age)"] },
  { id: "Q18", group: "Chẩn đoán năng lực", prompt: "Điều kiện nào đúng để chương trình chấp nhận người dùng khi tuổi từ 13 đến 17, tính cả 13 và 17?", type: "single", options: ["A. age > 13 or age < 17", "B. age >= 13 and age <= 17", "C. age = 13 and 17", "D. age >= 13 or age <= 17"] },
  { id: "Q19", group: "Chẩn đoán năng lực", prompt: "Vì sao đoạn code sau có thể chạy mãi không dừng?", type: "single", code: "i = 0\nwhile i < 5:\n    print(i)", options: ["A. Thiếu print", "B. i không được cập nhật", "C. i phải là chuỗi", "D. while không dùng được với số"] },
  { id: "Q20", group: "Chẩn đoán năng lực", prompt: "Đoạn code sau in ra kết quả nào?", type: "single", code: "numbers = [2, 5, 8, 11]\ntotal = 0\n\nfor n in numbers:\n    if n % 2 == 0:\n        total = total + n\n\nprint(total)", options: ["A. 10", "B. 16", "C. 26", "D. 0"] },
];

type SurveyAnswers = Record<string, string | string[]>;

function hasAnswer(answer: string | string[] | undefined) {
  return Array.isArray(answer) ? answer.length > 0 : typeof answer === "string" && answer.length > 0;
}

function sanitizeSurveyAnswers(value: Record<string, string | string[]>) {
  const answers: SurveyAnswers = {};
  questions.forEach(question => {
    const answer = value[question.id];
    if (question.type === "multiple" && Array.isArray(answer)) {
      const selected = [...new Set(answer.filter(option => question.options?.includes(option)))];
      const validSelected = question.maxChoices ? selected.slice(0, question.maxChoices) : selected;
      if (validSelected.length > 0) answers[question.id] = validSelected;
      return;
    }
    if (question.type === "scale" && typeof answer === "string" && Number(answer) >= 0 && Number(answer) <= 10 && Number.isInteger(Number(answer))) {
      answers[question.id] = answer;
      return;
    }
    if (question.type === "single" && typeof answer === "string" && question.options?.includes(answer)) answers[question.id] = answer;
  });
  return answers;
}

function getFurthestAvailableGroup(answers: SurveyAnswers) {
  let furthestGroup = 0;
  for (let index = 0; index < surveyGroups.length - 1; index += 1) {
    const groupComplete = questions
      .filter(question => question.group === surveyGroups[index].title)
      .every(question => hasAnswer(answers[question.id]));
    if (!groupComplete) break;
    furthestGroup = index + 1;
  }
  return furthestGroup;
}

interface RecommendationResponse {
  statusCode: number;
  message: string;
  data?: unknown;
}

async function readError(response: Response, fallback: string) {
  try {
    const body = await response.json() as { error?: string; message?: string; detail?: string };
    return body.message ?? body.detail ?? body.error ?? fallback;
  } catch {
    return fallback;
  }
}

function formatSurveyLine(question: SurveyQuestion, answer: string | string[]) {
  const normalizedAnswer = Array.isArray(answer) ? answer.join(";") : answer;
  const codeBlock = (question.code ?? "").replace(/\n/g, "\\n");
  return `${question.id}|${question.prompt}|${codeBlock}|${normalizedAnswer}`;
}

function buildSurveyText(answers: SurveyAnswers) {
  return questions
    .map(question => {
      const answer = answers[question.id];
      if (typeof answer === "undefined") return null;
      return formatSurveyLine(question, answer);
    })
    .filter((line): line is string => Boolean(line))
    .join("\n");
}

function createFallbackRecommendation(learnerProfile: string): RecommendationData {
  return {
    learner_profile: learnerProfile,
    study_plan: [],
    recommended_projects: [],
    focus_topics: [],
  };
}

function getInitialSurveyDraft(userId?: string) {
  const storedProgress = userId ? readCourseProgress(userId) : undefined;
  const storedDraft = storedProgress?.surveyDraft;
  const answers = sanitizeSurveyAnswers(storedDraft?.answers ?? {});
  const furthestGroup = getFurthestAvailableGroup(answers);
  const activeGroup = Math.min(storedDraft?.activeGroup ?? 0, furthestGroup);
  const allQuestionsAnswered = questions.every(question => hasAnswer(answers[question.id]));
  return {
    answers,
    furthestGroup,
    activeGroup,
    isComplete: allQuestionsAnswered && (storedProgress?.surveyCompleted || storedDraft?.isComplete === true),
  };
}

export default function PreCourseSurvey({ onBack, onComplete, onNext, accessToken, userId }: { onBack: () => void; onComplete: (recommendation: RecommendationData) => void; onNext: () => void; accessToken?: string | null; userId?: string }) {
  const surveyPanelRef = useRef<HTMLElement>(null);
  const [initialDraft] = useState(() => getInitialSurveyDraft(userId));
  const [activeGroup, setActiveGroup] = useState(initialDraft.activeGroup);
  const [furthestGroup, setFurthestGroup] = useState(initialDraft.furthestGroup);
  const [answers, setAnswers] = useState<SurveyAnswers>(initialDraft.answers);
  const [isComplete, setIsComplete] = useState(initialDraft.isComplete);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState("");

  const currentGroup = surveyGroups[activeGroup];
  const currentQuestions = useMemo(() => questions.filter(question => question.group === currentGroup.title), [currentGroup.title]);
  const answeredCount = questions.filter(question => {
    const answer = answers[question.id];
    return hasAnswer(answer);
  }).length;
  const sectionComplete = currentQuestions.every(question => {
    const answer = answers[question.id];
    return hasAnswer(answer);
  });
  const progress = Math.round((answeredCount / questions.length) * 100);

  useEffect(() => {
    if (!userId) return;
    updateCourseProgress(userId, {
      surveyDraft: { answers, activeGroup, furthestGroup, isComplete, answeredCount, progress },
    });
  }, [activeGroup, answeredCount, answers, furthestGroup, isComplete, progress, userId]);

  const scrollSurveyToTop = () => {
    requestAnimationFrame(() => {
      surveyPanelRef.current?.scrollTo({ top: 0, behavior: "smooth" });
      window.scrollTo({ top: 0, behavior: "smooth" });
    });
  };

  const setSingleAnswer = (questionId: string, value: string) => {
    setAnswers(current => ({ ...current, [questionId]: value }));
  };

  const toggleMultipleAnswer = (question: SurveyQuestion, value: string) => {
    setAnswers(current => {
      const selected = Array.isArray(current[question.id]) ? current[question.id] as string[] : [];
      if (selected.includes(value)) return { ...current, [question.id]: selected.filter(item => item !== value) };
      if (question.maxChoices && selected.length >= question.maxChoices) return current;
      return { ...current, [question.id]: [...selected, value] };
    });
  };

  const submitRecommendation = async () => {
    const surveyText = buildSurveyText(answers);
    const response = await fetch(`${API_BASE_URL}/recommendations/generate`, {
      method: "POST",
      headers: {
        "Accept": "application/json",
        ...(accessToken ? { "Authorization": `Bearer ${accessToken}` } : {}),
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ surveyText }),
    });
    if (!response.ok) throw new Error(await readError(response, "Không thể tạo gợi ý học tập cá nhân hóa."));
    const result = await response.json() as RecommendationResponse;
    return sanitizeRecommendationData(result.data)
      ?? createFallbackRecommendation("Mình đã phân tích câu trả lời onboarding và sẽ đồng hành với lộ trình học phù hợp cho em.");
  };

  const continueSurvey = async () => {
    if (!sectionComplete) return;
    if (activeGroup === surveyGroups.length - 1) {
      setSubmitError("");
      setIsSubmitting(true);
      try {
        const recommendation = await submitRecommendation();
        if (userId) updateCourseProgress(userId, { surveyDraft: { answers, activeGroup, furthestGroup, isComplete: true, answeredCount, progress } });
        onComplete(recommendation);
      } catch (caughtError) {
        const fallbackRecommendation = createFallbackRecommendation("Mình đã ghi nhận câu trả lời onboarding của em và sẽ gợi ý lộ trình học phù hợp trong quá trình học.");
        setSubmitError(caughtError instanceof Error ? caughtError.message : "Không thể tạo gợi ý cá nhân hóa ngay lúc này.");
        if (userId) updateCourseProgress(userId, { surveyDraft: { answers, activeGroup, furthestGroup, isComplete: true, answeredCount, progress } });
        onComplete(fallbackRecommendation);
      } finally {
        setIsSubmitting(false);
        setIsComplete(true);
      }
      return;
    }
    const nextGroup = activeGroup + 1;
    setActiveGroup(nextGroup);
    setFurthestGroup(current => Math.max(current, nextGroup));
    scrollSurveyToTop();
  };

  if (isComplete) {
    return (
      <main className="survey-panel grid min-h-screen place-items-center p-6 max-[760px]:pb-24">
        <div className="w-full max-w-xl rounded-[32px] border border-white bg-white/90 p-8 text-center shadow-[0_24px_70px_#5e4d9820] backdrop-blur-xl sm:p-12">
          <span className="mx-auto grid size-20 place-items-center rounded-full bg-gradient-to-br from-[#6dd7c2] to-[#3fb5d5] text-4xl text-white shadow-[0_14px_30px_#42bfb742]"><CheckCircleFilled /></span>
          <span className="mt-7 block text-xs font-bold tracking-[.18em] text-[#2a9d73]">ĐÃ HOÀN THÀNH</span>
          <h1 className="mt-3 text-3xl font-semibold text-[#2f3a52]">Cảm ơn em đã chia sẻ!</h1>
          <p className="mx-auto mt-4 max-w-md text-sm leading-7 text-[#748099]">Câu trả lời sẽ giúp chúng tôi điều chỉnh nội dung, tốc độ và hình thức hỗ trợ phù hợp hơn với em.</p>
          <div className="mt-7 rounded-2xl bg-[#f6f4fc] p-4 text-sm font-semibold text-[#59657c]">Đã trả lời đầy đủ <strong className="text-[var(--purple)]">20/20 câu hỏi</strong></div>
          {submitError && <div className="mt-4 rounded-xl border border-[#ffd9df] bg-[#fff3f5] px-4 py-3 text-xs text-[#c14b72]">{submitError}</div>}
          <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
            <button className="rounded-full border border-[#ddd6ef] bg-white px-5 py-3 text-sm font-semibold text-[#657087] transition hover:border-[#bdaef0] hover:text-[var(--purple)]" type="button" onClick={onBack}><LeftOutlined /> Về trang khóa học</button>
            <button className="showcase-button showcase-button-primary flex items-center gap-2 font-semibold" type="button" onClick={onNext}>Tiếp theo: Bài 1 <RightOutlined /></button>
          </div>
        </div>
      </main>
    );
  }

  return (
    <main ref={surveyPanelRef} className="survey-panel min-w-0 overflow-y-auto p-6 max-[760px]:pb-24 sm:p-8">
      <div className="survey-layout mx-auto max-w-6xl">
        <header className="relative overflow-hidden rounded-[30px] border border-white bg-[linear-gradient(135deg,#ffffff_0%,#ffffff_55%,#f2edff_100%)] p-6 shadow-[0_18px_50px_#5b4e8315] sm:p-8">
          <div className="absolute -right-16 -top-20 size-64 rounded-full bg-[#bdaeff24] blur-2xl" aria-hidden="true" />
          <button className="relative mb-5 flex items-center gap-2 border-0 bg-transparent text-xs font-semibold text-[#6d7890] transition hover:text-[var(--purple)]" type="button" onClick={onBack}><LeftOutlined /> Quay lại khóa học</button>
          <div className="relative flex flex-wrap items-end justify-between gap-5">
            <div><span className="text-[11px] font-bold tracking-[.18em] text-[var(--purple)]">KHẢO SÁT TRƯỚC KHÓA HỌC</span><h1 className="mb-0 mt-2 text-3xl font-semibold text-[#2e3951]">Hiểu em hơn để đồng hành tốt hơn</h1><p className="mb-0 mt-3 max-w-2xl text-sm leading-6 text-[#748099]">Không có câu trả lời đúng hay sai. Hãy chọn đáp án gần nhất với trải nghiệm thật của em.</p></div>
            <div className="flex gap-3"><span className="flex items-center gap-2 rounded-full border border-[#e4def5] bg-white px-3 py-2 text-xs font-semibold text-[#68748c]"><ClockCircleOutlined className="text-[var(--purple)]" /> 10–12 phút</span><span className="flex items-center gap-2 rounded-full border border-[#e4def5] bg-white px-3 py-2 text-xs font-semibold text-[#68748c]"><SafetyCertificateOutlined className="text-[#2a9d73]" /> Bảo mật</span></div>
          </div>
          <div className="relative mt-7">
            <div className="mb-2 flex items-center justify-between text-xs text-[#667188]">
              <span>Tiến độ khảo sát</span><strong>{answeredCount}/20 câu · {progress}%</strong>
            </div>
            <div className="h-2 overflow-hidden rounded-full bg-[#ebe8f5]">
              <span className="block h-full rounded-full bg-gradient-to-r from-[#7657e6] via-[#a16be9] to-[#49c2d8] transition-[width] duration-500" style={{ width: `${progress}%` }} />
            </div>
          </div>
        </header>

        <div className="survey-layout-content mt-0 grid items-start gap-8">
          <aside className="survey-group-nav rounded-[22px] border border-white bg-white/80 p-2.5 shadow-[0_14px_40px_#5b4e8312] backdrop-blur-lg">
            {surveyGroups.map((group, index) => { const Icon = group.icon; const groupAnswered = questions.filter(question => question.group === group.title).every(question => { const answer = answers[question.id]; return Array.isArray(answer) ? answer.length > 0 : Boolean(answer); }); return <button className={`flex w-full items-center gap-2.5 rounded-xl p-2.5 text-left transition ${index === activeGroup ? "bg-[#f1edff] text-[var(--purple)]" : index <= furthestGroup ? "text-[#59657c] hover:bg-[#f8f7fc]" : "cursor-not-allowed text-[#a1a8b6]"}`} type="button" key={group.title} disabled={index > furthestGroup} onClick={() => setActiveGroup(index)}><span className={`grid size-9 shrink-0 place-items-center rounded-xl bg-gradient-to-br text-sm text-white ${group.color}`}><Icon /></span><span className="min-w-0 flex-1"><strong className="block text-[11px] leading-4">{index + 1}. {group.title}</strong><span className="mt-0.5 block text-[9px] opacity-65">{questions.filter(question => question.group === group.title).length} câu hỏi</span></span>{groupAnswered && <CheckCircleFilled className="text-xs text-[#2a9d73]" />}</button>; })}
          </aside>

          <section className="survey-question-content">
            <div className="space-y-4">
              {currentQuestions.map(question => {
                const answer = answers[question.id];
                const selectedValues = Array.isArray(answer) ? answer : [];
                return (
                  <fieldset className="mb-4 rounded-[20px] border border-white bg-white/90 p-4 shadow-[0_10px_30px_#5b4e830d]" key={question.id}>
                    <legend className="sr-only">{question.prompt}</legend>
                    <div className="mb-3.5 flex items-start gap-2.5">
                      <span className=" rounded-md bg-[var(--lavender)] px-2 py-1 text-[12px] font-extrabold text-[var(--purple)]">{question.id}</span>
                      <div className="min-w-0">
                        <h3 className="m-0 text-md font-semibold leading-5 text-[#3b465d]">{question.prompt}
                          <span className="text-[#e05f91]">*</span>
                        </h3>{question.type === "multiple" &&
                          <p className="mb-0  text-[15px] text-[#8791a4]">{question.maxChoices ? `Chọn tối đa ${question.maxChoices}` : "Có thể chọn nhiều đáp án"}{question.maxChoices ? ` · Đã chọn ${selectedValues.length}/${question.maxChoices}` : ""}</p>}
                      </div>
                    </div>
                    {question.code && <pre className="mb-3 overflow-x-auto rounded-xl border border-[#ddd8ed] bg-[#28243a] p-3 text-md leading-5 text-[#f3efff]"><code>{question.code}</code></pre>}
                    {question.type === "scale" ? (
                      <div>
                        <div className="grid grid-cols-6 gap-1.5 sm:grid-cols-11">
                          {Array.from({ length: 11 }, (_, value) =>
                            <button className={`survey-scale-option aspect-square rounded-lg border font-bold transition hover:-translate-y-0.5 ${answer === String(value) ? "border-[var(--purple)] bg-[var(--purple)] text-white shadow-sm shadow-[#7146ef24]" : "border-[#dedfea] bg-[#fbfbfe] text-[#657087] hover:border-[#bdaef0]"}`} type="button" key={value} onClick={() => setSingleAnswer(question.id, String(value))}>{value}
                            </button>)}
                        </div>
                        <div className="mt-2.5 flex justify-between text-[15px] text-[#8b94a5]"><span>0 · Chưa chắc sẽ tiếp tục</span><span>10 · Chắc chắn hoàn thành</span>
                        </div>
                      </div>
                    ) : (
                      <div className="grid gap-2 sm:grid-cols-2">{question.options?.map(option => {
                        const selected = question.type === "multiple" ? selectedValues.includes(option) : answer === option; const limitReached = question.type === "multiple" && Boolean(question.maxChoices && selectedValues.length >= question.maxChoices && !selected);
                        return <button className={`flex min-h-10 items-center gap-2.5 rounded-lg border px-3 py-2.5 text-left text-[14px] leading-4 transition ${selected ? "border-[#9f87ec] bg-[#f3efff] text-[#563aa8] shadow-[0_5px_14px_#7146ef10]" : limitReached ? "cursor-not-allowed border-[#e8e8ed] bg-[#f8f8fa] text-[#afb3bd]" : "border-[#e1e2ea] bg-[#fdfdff] text-[#59657c] hover:-translate-y-0.5 hover:border-[#c5b7ef] hover:bg-white"}`} type="button" key={option} disabled={limitReached} onClick={() => question.type === "multiple" ? toggleMultipleAnswer(question, option) : setSingleAnswer(question.id, option)}>
                          <span className={`grid size-4.5 shrink-0 place-items-center rounded-full border ${selected ? "border-[var(--purple)] bg-[var(--purple)] text-[8px] text-white" : "border-[#cfd2dc] bg-white"}`}>{selected && <CheckCircleFilled />}</span>
                          <span>{option}</span>
                        </button>;
                      })}</div>
                    )}
                  </fieldset>
                );
              })}
            </div>

            <div className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-[18px] border border-white bg-white/85 p-3 shadow-[0_9px_26px_#5b4e830e]">
              <button className="rounded-lg border border-[#dddfea] bg-white px-3.5 py-2 text-xs font-semibold text-[#657087] transition hover:border-[#c6b8ef] disabled:opacity-40" type="button" disabled={activeGroup === 0} onClick={() => { setActiveGroup(group => group - 1); scrollSurveyToTop(); }}><LeftOutlined /> Phần trước</button>
              {!sectionComplete && <span className="text-[10px] text-[#d46a89]">Vui lòng trả lời tất cả câu hỏi trong phần này</span>}
              <button className="showcase-button showcase-button-primary flex items-center gap-2 text-xs font-semibold disabled:cursor-not-allowed disabled:opacity-45" type="button" disabled={!sectionComplete || isSubmitting} onClick={() => void continueSurvey()}>{activeGroup === surveyGroups.length - 1 ? (isSubmitting ? "Đang tạo gợi ý..." : "Hoàn thành khảo sát") : "Tiếp tục"} <RightOutlined /></button>
            </div>
          </section>
        </div>
      </div>
    </main>
  );
}
