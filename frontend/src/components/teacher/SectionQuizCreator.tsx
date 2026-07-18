import { ArrowLeftOutlined, CheckCircleFilled, DeleteOutlined, QuestionCircleOutlined, ReloadOutlined, ThunderboltOutlined } from "@ant-design/icons";
import { Alert, Input, InputNumber, Modal, Progress, Switch, Tag } from "antd";
import { useCallback, useEffect, useRef, useState } from "react";
import { API_BASE_URL } from "@/src/auth/AuthContext";
import Loading from "@/src/components/shared/Loading";
import type { QuizQuestionResponse } from "@/src/types/teacher";

interface SectionQuizCreatorProps {
  sectionId: string;
  sectionTitle: string;
  accessToken: string;
  onBack: () => void;
  onChanged: (questions: QuizQuestionResponse[]) => void;
}

async function readError(response: Response, fallback: string) {
  try {
    const body = await response.json() as { error?: string; message?: string };
    return body.message ?? body.error ?? fallback;
  } catch {
    return fallback;
  }
}

function QuizQuestionCard({ question, index }: { question: QuizQuestionResponse; index: number }) {
  const options = question.options?.split(/\s*\/\s*/).filter(Boolean) ?? [];
  return (
    <article className="overflow-hidden rounded-3xl border border-[#e4def5] bg-white/90 shadow-[0_12px_38px_#5b4e830d]">
      <div className="flex items-start gap-4 border-b border-[#efebf8] bg-gradient-to-r from-[#faf8ff] to-white px-5 py-4">
        <span className="grid size-10 shrink-0 place-items-center rounded-2xl bg-gradient-to-br from-[#20bcd5] to-[#7864f4] text-sm font-bold text-white shadow-md">{index + 1}</span>
        <p className="m-0 flex-1 text-sm font-semibold leading-6 text-[#354159]">{question.question}</p>
        <Tag color="purple">Trắc nghiệm</Tag>
      </div>
      <div className="grid gap-3 p-5 sm:grid-cols-2">
        {options.map((option, optionIndex) => {
          const letter = option.trim().charAt(0).toUpperCase();
          const isCorrect = letter === question.answer;
          return (
            <div className={`flex items-start gap-2 rounded-2xl border px-4 py-3 text-xs leading-5 ${isCorrect ? "border-[#93ddc1] bg-[#eefbf6] text-[#257e61]" : "border-[#ebe7f4] bg-[#faf9fd] text-[#657087]"}`} key={`${question.id}-${optionIndex}`}>
              {isCorrect && <CheckCircleFilled className="mt-0.5 shrink-0" />}
              <span>{option}</span>
            </div>
          );
        })}
      </div>
      <div className="flex justify-end border-t border-[#f0edf7] px-5 py-3"><span className="rounded-full bg-[#eefbf6] px-3 py-1 text-[11px] font-semibold text-[#2a9d73]">Đáp án: {question.answer}</span></div>
    </article>
  );
}

export default function SectionQuizCreator({ sectionId, sectionTitle, accessToken, onBack, onChanged }: SectionQuizCreatorProps) {
  const onChangedRef = useRef(onChanged);
  const [questions, setQuestions] = useState<QuizQuestionResponse[]>([]);
  const [numQuestions, setNumQuestions] = useState(5);
  const [customDifficulty, setCustomDifficulty] = useState(false);
  const [easy, setEasy] = useState(2);
  const [medium, setMedium] = useState(2);
  const [hard, setHard] = useState(1);
  const [requirement, setRequirement] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isGenerating, setIsGenerating] = useState(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    onChangedRef.current = onChanged;
  }, [onChanged]);

  const request = useCallback(async <T,>(path: string, init?: RequestInit): Promise<T> => {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...init,
      headers: {
        "Accept": "application/json",
        "Authorization": `Bearer ${accessToken}`,
        ...(init?.body ? { "Content-Type": "application/json" } : {}),
      },
    });
    if (!response.ok) throw new Error(await readError(response, "Yêu cầu quiz không thành công."));
    if (response.status === 204) return undefined as T;
    return response.json() as Promise<T>;
  }, [accessToken]);

  const loadQuestions = useCallback(async () => {
    setIsLoading(true);
    setError("");
    try {
      const result = await request<QuizQuestionResponse[]>(`/sections/${sectionId}/questions`);
      setQuestions(result);
      onChangedRef.current(result);
    } catch (caughtError) {
      setError(caughtError instanceof Error ? caughtError.message : "Không thể tải quiz.");
    } finally {
      setIsLoading(false);
    }
  }, [request, sectionId]);

  useEffect(() => {
    let isActive = true;
    request<QuizQuestionResponse[]>(`/sections/${sectionId}/questions`)
      .then(result => {
        if (!isActive) return;
        setQuestions(result);
        onChangedRef.current(result);
      })
      .catch(caughtError => {
        if (!isActive) return;
        setError(caughtError instanceof Error ? caughtError.message : "Không thể tải quiz.");
      })
      .finally(() => {
        if (isActive) setIsLoading(false);
      });

    return () => {
      isActive = false;
    };
  }, [request, sectionId]);

  const generateQuiz = async () => {
    if (customDifficulty && easy + medium + hard !== numQuestions) {
      setError(`Tổng độ khó hiện là ${easy + medium + hard}, phải bằng ${numQuestions} câu.`);
      return;
    }
    setIsGenerating(true);
    setError("");
    try {
      const result = await request<QuizQuestionResponse[]>(`/sections/${sectionId}/questions/generate`, {
        method: "POST",
        body: JSON.stringify({
          numQuestions,
          easy: customDifficulty ? easy : null,
          medium: customDifficulty ? medium : null,
          hard: customDifficulty ? hard : null,
          requirement: requirement.trim() || null,
        }),
      });
      setQuestions(result);
      onChanged(result);
    } catch (caughtError) {
      setError(caughtError instanceof Error ? caughtError.message : "Không thể tạo quiz.");
    } finally {
      setIsGenerating(false);
    }
  };

  const deleteQuiz = async () => {
    setIsDeleting(true);
    setError("");
    try {
      await request<void>(`/sections/${sectionId}/questions`, { method: "DELETE" });
      setQuestions([]);
      onChanged([]);
      setIsDeleteOpen(false);
    } catch (caughtError) {
      setError(caughtError instanceof Error ? caughtError.message : "Không thể xóa quiz.");
    } finally {
      setIsDeleting(false);
    }
  };

  if (isLoading) return <div className="grid min-h-[440px] place-items-center rounded-3xl bg-white/80"><Loading size="lg" label="Đang tải quiz của section..." /></div>;

  if (isGenerating) {
    return (
      <div className="relative grid min-h-[500px] place-items-center overflow-hidden rounded-3xl border border-[#dcd4f7] bg-gradient-to-br from-[#f4f0ff] via-white to-[#eefdff] p-8 text-center shadow-[0_18px_50px_#5b4e8315]">
        <div className="max-w-lg"><span className="mx-auto mb-6 grid size-20 place-items-center rounded-3xl bg-gradient-to-br from-[#20bcd5] to-[#7864f4] text-4xl text-white shadow-xl"><ThunderboltOutlined /></span><Loading size="lg" label="AI đang tạo câu hỏi..." className="mx-auto" /><h3 className="mt-7 text-xl font-semibold text-[#354159]">Đang xây dựng quiz cho “{sectionTitle}”</h3><p className="mt-3 text-sm leading-6 text-[#748099]">AI đang đọc nội dung bài học, cân bằng độ khó và kiểm tra đáp án. Quá trình này có thể mất một lúc.</p><Progress className="mt-6" percent={75} showInfo={false} status="active" strokeColor={{ "0%": "#20bcd5", "100%": "#7864f4" }} /></div>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[#dfd7fa] bg-gradient-to-r from-[#f4f0ff] via-white to-[#effcff] p-5 shadow-[0_14px_42px_#5b4e8312]">
        <div className="flex items-center gap-4"><span className="grid size-14 place-items-center rounded-2xl bg-gradient-to-br from-[#20bcd5] to-[#7864f4] text-2xl text-white shadow-lg"><QuestionCircleOutlined /></span><div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">AI QUIZ STUDIO</span><h3 className="mb-0 mt-1 text-xl font-semibold text-[#354159]">Quiz cho {sectionTitle}</h3></div></div>
        <div className="flex flex-wrap gap-2"><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={() => void loadQuestions()}><ReloadOutlined className="showcase-button-icon" />Tải lại</button><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={onBack}><ArrowLeftOutlined className="showcase-button-icon" />Quay lại</button></div>
      </div>

      {error && <Alert type="error" showIcon title={error} closable onClose={() => setError("")} />}

      <section className="grid gap-5 lg:grid-cols-[1fr_340px]">
        <div className="space-y-4">
          {questions.length > 0 ? questions.map((question, index) => <QuizQuestionCard question={question} index={index} key={question.id} />) : <div className="grid min-h-[300px] place-items-center rounded-3xl border border-dashed border-[#d8cef7] bg-white/70 p-8 text-center"><div><QuestionCircleOutlined className="text-5xl text-[#b4a5df]" /><h4 className="mt-5 text-lg font-semibold text-[#354159]">Section chưa có quiz</h4><p className="mt-2 text-sm text-[#7a859b]">Thiết lập số câu và yêu cầu bên cạnh để bắt đầu.</p></div></div>}
        </div>

        <aside className="h-fit space-y-5 rounded-3xl border border-[#ded5ff] bg-white/90 p-5 shadow-[0_16px_45px_#5b4e8310] lg:sticky lg:top-24">
          <div><span className="text-[11px] font-bold tracking-wider text-[var(--purple)]">CẤU HÌNH QUIZ</span><h4 className="mb-0 mt-1 text-base font-semibold text-[#354159]">{questions.length ? "Tạo lại bộ câu hỏi" : "Tạo bộ câu hỏi mới"}</h4></div>
          <div className="flex items-center justify-between"><span className="text-sm font-semibold text-[#4d5870]">Số câu hỏi</span><InputNumber min={1} max={20} value={numQuestions} onChange={value => setNumQuestions(value ?? 5)} /></div>
          <div className="flex items-center justify-between"><span className="text-sm font-semibold text-[#4d5870]">Tự chia độ khó</span><Switch checked={customDifficulty} onChange={setCustomDifficulty} /></div>
          {customDifficulty && <div className="grid grid-cols-3 gap-2">{([{ label: "Dễ", value: easy, setter: setEasy }, { label: "Vừa", value: medium, setter: setMedium }, { label: "Khó", value: hard, setter: setHard }]).map(item => <label className="text-center" key={item.label}><span className="mb-1 block text-xs font-semibold text-[#68748d]">{item.label}</span><InputNumber className="w-full" min={0} max={20} value={item.value} onChange={value => item.setter(value ?? 0)} /></label>)}</div>}
          {customDifficulty && <div className={`rounded-xl px-3 py-2 text-xs font-semibold ${easy + medium + hard === numQuestions ? "bg-[#eefbf6] text-[#2a9d73]" : "bg-[#fff1f3] text-[#d45778]"}`}>Tổng: {easy + medium + hard}/{numQuestions} câu</div>}
          <label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Yêu cầu thêm</span><Input.TextArea value={requirement} onChange={event => setRequirement(event.target.value)} placeholder="Ví dụ: Tập trung vào khái niệm Python cơ bản, câu hỏi ngắn gọn..." autoSize={{ minRows: 5, maxRows: 10 }} maxLength={1500} showCount /></label>
          <button className="showcase-button showcase-button-primary flex h-12 w-full cursor-pointer items-center justify-center gap-2 font-bold" type="button" onClick={() => void generateQuiz()}><ThunderboltOutlined className="showcase-button-icon" />{questions.length ? "Tạo lại Quiz" : "Tạo Quiz bằng AI"}</button>
          {questions.length > 0 && <button className="showcase-button showcase-button-danger flex w-full cursor-pointer items-center justify-center gap-2 font-bold" type="button" onClick={() => setIsDeleteOpen(true)}><DeleteOutlined className="showcase-button-icon" />Xóa toàn bộ Quiz</button>}
        </aside>
      </section>

      <Modal title="Xóa toàn bộ Quiz" open={isDeleteOpen} okText="Xóa Quiz" cancelText="Hủy" okButtonProps={{ danger: true }} confirmLoading={isDeleting} onOk={() => void deleteQuiz()} onCancel={() => { if (!isDeleting) setIsDeleteOpen(false); }}><p className="text-sm leading-6 text-[#5f6b82]">Bạn có chắc muốn xóa tất cả <strong>{questions.length} câu hỏi</strong> của section “{sectionTitle}”? Thao tác này không thể hoàn tác.</p></Modal>
    </div>
  );
}
