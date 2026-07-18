import {
  ArrowDownOutlined,
  ArrowLeftOutlined,
  ArrowUpOutlined,
  CheckCircleFilled,
  CloudDownloadOutlined,
  DeleteOutlined,
  FilePptOutlined,
  LayoutOutlined,
  PlusOutlined,
  ReloadOutlined,
  RocketOutlined,
} from "@ant-design/icons";
import { Alert, Button, Input, InputNumber, Select, Tag } from "antd";
import { useState } from "react";
import { API_BASE_URL } from "@/src/auth/AuthContext";
import Loading from "@/src/components/shared/Loading";

interface SlidePlaceholder {
  key: string;
  content: string[];
}

interface SlidePlanItem {
  layout_id: string;
  placeholders: SlidePlaceholder[];
}

interface SlidePlan {
  template_id: string;
  num_slides: number;
  num_slide_sections: number;
  slides: SlidePlanItem[];
}

export interface GeneratedSlide {
  id: string;
  sectionId: string;
  status: "PROCESSING" | "COMPLETED" | "FAILED";
  url: string | null;
  fileSizeBytes: number | null;
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
}

interface SlideCreatorProps {
  sectionId: string;
  sectionTitle: string;
  accessToken: string;
  onBack: () => void;
  onCompleted: (slide: GeneratedSlide) => void;
}

const styleOptions = [
  { value: "Hiện đại, rõ ràng, sử dụng ít chữ và ưu tiên ví dụ trực quan", label: "Hiện đại" },
  { value: "Tối giản, nhiều khoảng trắng, mỗi slide chỉ truyền tải một thông điệp", label: "Tối giản" },
  { value: "Học thuật, có cấu trúc chặt chẽ và thuật ngữ chính xác", label: "Học thuật" },
  { value: "Sinh động, gần gũi với học sinh và có nhiều tình huống minh họa", label: "Sinh động" },
  { value: "Kể chuyện, dẫn dắt nội dung theo hành trình từ vấn đề đến giải pháp", label: "Kể chuyện" },
];

async function readError(response: Response, fallback: string) {
  try {
    const body = await response.json() as { error?: string; message?: string; detail?: string };
    return body.message ?? body.detail ?? body.error ?? fallback;
  } catch {
    try {
      const text = await response.text();
      return text || fallback;
    } catch {
      return fallback;
    }
  }
}

function formatBytes(bytes: number | null) {
  if (!bytes) return "Tệp PPTX đã được lưu vào section";
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function getSlideTitle(slide: SlidePlanItem, index: number) {
  const title = slide.placeholders.find(item => /title|heading/i.test(item.key))?.content?.find(Boolean);
  return title || `Slide ${index + 1}`;
}

function countSlideSections(slides: SlidePlanItem[]) {
  return slides.filter(slide => slide.layout_id === "section_header").length;
}

function normalizeSlidePlan(rawPlan: SlidePlan) {
  const slideCount = rawPlan.slides?.length ?? 0;
  const sectionCount = countSlideSections(rawPlan.slides ?? []);
  return {
    ...rawPlan,
    num_slides: rawPlan.num_slides ?? slideCount,
    num_slide_sections: rawPlan.num_slide_sections ?? Math.max(1, sectionCount),
  };
}

export default function SlideCreator({ sectionId, sectionTitle, accessToken, onBack, onCompleted }: SlideCreatorProps) {
  const [numSlides, setNumSlides] = useState(6);
  const [numSlideSections, setNumSlideSections] = useState(1);
  const [stylePrompt, setStylePrompt] = useState(styleOptions[0].value);
  const [customStyle, setCustomStyle] = useState("");
  const [plan, setPlan] = useState<SlidePlan | null>(null);
  const [activeSlide, setActiveSlide] = useState(0);
  const [generatedSlide, setGeneratedSlide] = useState<GeneratedSlide | null>(null);
  const [isPlanning, setIsPlanning] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [error, setError] = useState("");

  const createPlan = async () => {
    setIsPlanning(true);
    setError("");
    try {
      const response = await fetch(`${API_BASE_URL}/slide-generation/plan`, {
        method: "POST",
        headers: {
          "Accept": "application/json",
          "Authorization": `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          sectionId,
          numSlides,
          numSlideSections,
          stylePrompt: customStyle.trim() ? `${stylePrompt}. Yêu cầu bổ sung: ${customStyle.trim()}` : stylePrompt,
          templateId: "lesson_default",
        }),
      });
      if (!response.ok) throw new Error(await readError(response, "Không thể tạo kế hoạch slide."));

      const result = await response.json() as SlidePlan;
      if (!result.slides?.length) throw new Error("Backend không trả về slide nào trong kế hoạch.");
      setPlan(normalizeSlidePlan(result));
      setActiveSlide(0);
      setGeneratedSlide(null);
    } catch (caughtError) {
      setError(caughtError instanceof Error ? caughtError.message : "Không thể tạo kế hoạch slide.");
    } finally {
      setIsPlanning(false);
    }
  };

  const updatePlaceholder = (placeholderIndex: number, content: string) => {
    setPlan(current => current ? {
      ...current,
      slides: current.slides.map((slide, slideIndex) => slideIndex === activeSlide ? {
        ...slide,
        placeholders: slide.placeholders.map((placeholder, index) => index === placeholderIndex
          ? { ...placeholder, content: content.split("\n") }
          : placeholder),
      } : slide),
    } : null);
  };

  const moveSlide = (from: number, direction: -1 | 1) => {
    if (!plan) return;
    const to = from + direction;
    if (to < 0 || to >= plan.slides.length) return;
    setPlan(current => {
      if (!current) return current;
      const slides = [...current.slides];
      [slides[from], slides[to]] = [slides[to], slides[from]];
      return { ...current, slides };
    });
    setActiveSlide(to);
  };

  const deleteSlide = (index: number) => {
    if (!plan || plan.slides.length === 1) return;
    setPlan(current => current ? { ...current, slides: current.slides.filter((_, slideIndex) => slideIndex !== index) } : null);
    setActiveSlide(current => Math.max(0, Math.min(current > index ? current - 1 : current, plan.slides.length - 2)));
  };

  const generateSlide = async () => {
    if (!plan?.slides.length) return;
    setIsGenerating(true);
    setError("");
    try {
      const normalizedPlan = normalizeSlidePlan(plan);
      const response = await fetch(`${API_BASE_URL}/slide-generation/generate`, {
        method: "POST",
        headers: {
          "Accept": "application/json",
          "Authorization": `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ sectionId, plan: normalizedPlan }),
      });
      if (!response.ok) throw new Error(await readError(response, "Không thể tạo file slide."));

      const result = await response.json() as GeneratedSlide;
      if (result.status === "FAILED") throw new Error(result.errorMessage || "Tạo slide thất bại.");
      if (!result.url) throw new Error("Backend đã xử lý nhưng không trả về đường dẫn slide.");
      setGeneratedSlide(result);
      onCompleted(result);
    } catch (caughtError) {
      setError(caughtError instanceof Error ? caughtError.message : "Không thể tạo file slide.");
    } finally {
      setIsGenerating(false);
    }
  };

  if (isPlanning) {
    return (
      <div className="relative grid min-h-[480px] place-items-center overflow-hidden rounded-3xl border border-[#ddd4fa] bg-gradient-to-br from-[#f6f2ff] via-white to-[#fff0f8] p-8 text-center shadow-[0_18px_50px_#5b4e8315]">
        <div className="max-w-lg"><span className="mx-auto mb-6 grid size-20 place-items-center rounded-3xl bg-gradient-to-br from-[#7864f4] to-[#e868b5] text-4xl text-white shadow-xl"><LayoutOutlined /></span><Loading size="lg" label="AI đang xây dựng kế hoạch slide..." /><h3 className="mt-7 text-xl font-semibold text-[#354159]">Đang thiết kế mạch nội dung</h3><p className="mt-3 text-sm leading-6 text-[#748099]">AI đang đọc nội dung “{sectionTitle}”, chọn bố cục và phân bổ thông tin cho từng slide.</p></div>
      </div>
    );
  }

  if (isGenerating) {
    return (
      <div className="relative grid min-h-[500px] place-items-center overflow-hidden rounded-3xl border border-[#ddd4fa] bg-gradient-to-br from-[#f4f0ff] via-white to-[#fff0f8] p-8 text-center shadow-[0_18px_50px_#5b4e8315]">
        <div className="absolute inset-x-0 bottom-0 h-2 overflow-hidden bg-[#ece6ff]"><span className="block h-full w-2/5 animate-pulse rounded-full bg-gradient-to-r from-[#7864f4] to-[#e868b5]" /></div>
        <div className="max-w-lg"><span className="mx-auto mb-6 grid size-20 place-items-center rounded-3xl bg-gradient-to-br from-[#7864f4] to-[#e868b5] text-4xl text-white shadow-xl"><FilePptOutlined /></span><Loading size="lg" label="Đang render file PowerPoint..." /><h3 className="mt-7 text-xl font-semibold text-[#354159]">Slide sắp sẵn sàng</h3><p className="mt-3 text-sm leading-6 text-[#748099]">Hệ thống đang dựng {plan?.slides.length} slide, áp dụng template và tải file lên kho lưu trữ. Vui lòng giữ trang này mở.</p></div>
      </div>
    );
  }

  if (generatedSlide?.url) {
    return (
      <div className="overflow-hidden rounded-3xl border border-[#d9d0ff] bg-white/90 shadow-[0_20px_55px_#5b4e8318]">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#ebe7f7] bg-gradient-to-r from-[#f2eeff] to-[#fff0f8] px-6 py-5"><div><span className="flex items-center gap-2 text-xs font-bold text-[#2a9d73]"><CheckCircleFilled /> HOÀN TẤT</span><h3 className="mb-0 mt-1.5 text-xl font-semibold text-[#354159]">Slide bài giảng đã sẵn sàng</h3></div><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={onBack}><ArrowLeftOutlined className="showcase-button-icon" />Quay lại công cụ</button></div>
        <div className="grid gap-6 p-6 md:grid-cols-[220px_1fr]">
          <div className="grid aspect-[4/3] place-items-center rounded-3xl bg-gradient-to-br from-[#6f52d9] via-[#8a68ed] to-[#e868b5] text-white shadow-xl"><div className="text-center"><FilePptOutlined className="text-6xl" /><strong className="mt-4 block text-lg">PowerPoint</strong><span className="mt-1 block text-xs text-white/75">{plan?.slides.length ?? numSlides} slides</span></div></div>
          <div className="flex flex-col justify-center"><h4 className="m-0 text-lg font-semibold text-[#354159]">{sectionTitle}</h4><p className="mt-3 text-sm leading-6 text-[#748099]">File đã được liên kết với section và có thể mở hoặc tải xuống để tiếp tục chỉnh sửa trong PowerPoint.</p><div className="mt-2 flex flex-wrap gap-2"><Tag color="purple">{formatBytes(generatedSlide.fileSizeBytes)}</Tag><Tag color="green">{generatedSlide.status}</Tag></div><div className="mt-6 flex flex-wrap gap-3"><a className="showcase-button showcase-button-primary flex cursor-pointer items-center gap-2 font-bold" href={generatedSlide.url} target="_blank" rel="noreferrer"><CloudDownloadOutlined className="showcase-button-icon" />Mở / Tải Slide</a><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={() => setGeneratedSlide(null)}><ReloadOutlined className="showcase-button-icon" />Tạo lại</button></div></div>
        </div>
      </div>
    );
  }

  if (plan) {
    const currentSlide = plan.slides[activeSlide];
    return (
      <div className="space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[#ded5ff] bg-gradient-to-r from-[#f4f0ff] via-white to-[#fff1f8] p-5 shadow-[0_14px_40px_#5b4e8312]"><div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">SLIDE STORYBOARD</span><h3 className="mb-0 mt-1.5 text-xl font-semibold text-[#354159]">Kiểm tra và chỉnh sửa kế hoạch</h3></div><div className="flex flex-wrap gap-2"><Tag color="purple">{plan.slides.length} slides</Tag></div></div>

        {error && <Alert type="error" showIcon title={error} closable onClose={() => setError("")} />}

        <div className="grid min-h-[520px] gap-5 lg:grid-cols-[270px_1fr]">
          <aside className="h-fit rounded-3xl border border-[#e1daf5] bg-[#f8f6fd] p-3 lg:sticky lg:top-24">
            <div className="mb-3 flex items-center justify-between px-2"><span className="text-xs font-bold tracking-wider text-[#71658e]">DANH SÁCH SLIDE</span><Button type="text" size="small" icon={<ReloadOutlined />} onClick={() => void createPlan()} aria-label="Tạo lại kế hoạch" /></div>
            <div className="max-h-[560px] space-y-2 overflow-y-auto pr-1">{plan.slides.map((slide, index) => <button className={`group w-full rounded-2xl border p-3 text-left transition ${activeSlide === index ? "border-[#a891ed] bg-white shadow-[0_8px_22px_#7146ef18]" : "border-transparent hover:border-[#ddd4f7] hover:bg-white/70"}`} type="button" key={`${slide.layout_id}-${index}`} onClick={() => setActiveSlide(index)}><span className="flex items-center justify-between"><span className="text-[10px] font-bold text-[var(--purple)]">SLIDE {index + 1}</span><LayoutOutlined className="text-[#aca2c3]" /></span><strong className="mt-1.5 line-clamp-2 block text-xs leading-5 text-[#536078]">{getSlideTitle(slide, index)}</strong><span className="mt-1 block truncate text-[10px] text-[#9a93ab]">{slide.layout_id}</span></button>)}</div>
          </aside>

          <section className="overflow-hidden rounded-3xl border border-[#dfd8f4] bg-white shadow-[0_16px_45px_#5b4e8310]">
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#ebe7f5] bg-[#fbfaff] px-5 py-4"><div><span className="text-[10px] font-bold tracking-wider text-[var(--purple)]">SLIDE {activeSlide + 1}</span><h4 className="mb-0 mt-1 text-base font-semibold text-[#354159]">{getSlideTitle(currentSlide, activeSlide)}</h4></div><div className="flex gap-1"><Button type="text" icon={<ArrowUpOutlined />} disabled={activeSlide === 0} onClick={() => moveSlide(activeSlide, -1)} aria-label="Di chuyển slide lên" /><Button type="text" icon={<ArrowDownOutlined />} disabled={activeSlide === plan.slides.length - 1} onClick={() => moveSlide(activeSlide, 1)} aria-label="Di chuyển slide xuống" /><Button type="text" danger icon={<DeleteOutlined />} disabled={plan.slides.length === 1} onClick={() => deleteSlide(activeSlide)} aria-label="Xóa slide" /></div></div>
            <div className="space-y-5 p-5">
              <div className="rounded-2xl bg-gradient-to-br from-[#6f52d9] via-[#8668e9] to-[#d967ae] p-6 text-white shadow-lg"><span className="text-[10px] font-bold tracking-[.18em] text-white/65">BỐ CỤC</span><strong className="mt-2 block text-lg">{currentSlide.layout_id}</strong><p className="mb-0 mt-2 text-xs leading-5 text-white/75">Nội dung dưới đây sẽ được đặt vào các vùng tương ứng của template PowerPoint.</p></div>
              {currentSlide.placeholders?.length ? currentSlide.placeholders.map((placeholder, index) => <label className="block" key={`${placeholder.key}-${index}`}><span className="mb-2 flex items-center gap-2 text-xs font-bold uppercase tracking-wide text-[#665a80]"><span className="grid size-6 place-items-center rounded-lg bg-[var(--lavender)] text-[10px] text-[var(--purple)]">{index + 1}</span>{placeholder.key}</span><Input.TextArea value={(placeholder.content ?? []).join("\n")} onChange={event => updatePlaceholder(index, event.target.value)} autoSize={{ minRows: placeholder.content?.length > 2 ? 5 : 3, maxRows: 12 }} placeholder={`Nhập nội dung cho ${placeholder.key}...`} /></label>) : <Alert type="info" showIcon title="Layout này không có placeholder văn bản để chỉnh sửa." />}
              <div className="rounded-2xl border border-dashed border-[#d7cdf4] bg-[#faf8ff] px-4 py-3 text-xs leading-5 text-[#776d8f]"><PlusOutlined className="mr-2 text-[var(--purple)]" />Mỗi dòng trong ô nội dung sẽ trở thành một đoạn hoặc bullet riêng trên slide.</div>
            </div>
          </section>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#e1daf5] bg-white/90 p-4"><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={() => setPlan(null)}><ArrowLeftOutlined className="showcase-button-icon" />Đổi thiết lập</button><button className="showcase-button showcase-button-primary flex h-12 cursor-pointer items-center justify-center gap-2 px-7 font-bold" type="button" onClick={() => void generateSlide()}><RocketOutlined className="showcase-button-icon" />Xác nhận & Tạo PowerPoint</button></div>
      </div>
    );
  }

  return (
    <div className="overflow-hidden rounded-3xl border border-[#dfd8f5] bg-white/90 shadow-[0_20px_55px_#5b4e8318]">
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#e9e4f5] bg-gradient-to-r from-[#f3efff] via-white to-[#fff0f8] px-6 py-5"><div className="flex items-center gap-3"><Button icon={<ArrowLeftOutlined />} onClick={onBack} aria-label="Quay lại" /><span className="grid size-12 place-items-center rounded-2xl bg-gradient-to-br from-[#7864f4] to-[#e868b5] text-xl text-white shadow-lg"><FilePptOutlined /></span><div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">AI SLIDE STUDIO</span><h3 className="mb-0 mt-1 text-xl font-semibold text-[#303b53]">Tạo Slide cho {sectionTitle}</h3></div></div><Tag color="purple">2 bước</Tag></div>
      <div className="grid gap-7 p-6 lg:grid-cols-[1fr_300px]">
        <section><h4 className="m-0 text-lg font-semibold text-[#354159]">Thiết lập bài trình chiếu</h4><p className="mt-2 text-sm leading-6 text-[#7a859b]">Backend tự lấy summary/content của section. Bạn chỉ cần chọn số lượng slide, số chương và phong cách thể hiện.</p>{error && <Alert className="mt-5" type="error" showIcon title={error} closable onClose={() => setError("")} />}<div className="mt-6 space-y-6"><label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Số lượng slide</span><InputNumber className="!w-full" size="large" min={6} max={20} value={numSlides} onChange={value => setNumSlides(value ?? 6)} /></label><label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Số chương (num_slide_sections)</span><InputNumber className="!w-full" size="large" min={1} max={10} value={numSlideSections} onChange={value => setNumSlideSections(value ?? 1)} /></label><label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Phong cách trình bày</span><Select className="w-full" size="large" value={stylePrompt} options={styleOptions} onChange={setStylePrompt} /></label><label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Yêu cầu bổ sung <span className="font-normal text-[#9aa2b2]">(không bắt buộc)</span></span><Input.TextArea value={customStyle} onChange={event => setCustomStyle(event.target.value)} placeholder="Ví dụ: Màu sắc trẻ trung, tập trung vào ví dụ Python, hạn chế đoạn văn dài..." autoSize={{ minRows: 5, maxRows: 10 }} maxLength={1000} showCount /></label><button className="showcase-button showcase-button-primary flex h-12 w-full cursor-pointer items-center justify-center gap-2 font-bold" type="button" onClick={() => void createPlan()}><RocketOutlined className="showcase-button-icon" />Tạo kế hoạch Slide</button></div></section>
        <aside className="h-fit rounded-3xl bg-gradient-to-br from-[#6f52d9] via-[#8567e9] to-[#d967ae] p-6 text-white shadow-xl shadow-[#7146ef24]"><FilePptOutlined className="text-4xl" /><h4 className="mb-0 mt-5 text-lg font-semibold">Quy trình thông minh</h4><div className="mt-5 space-y-5">{[{ step: "01", title: "AI lập kế hoạch", text: "Phân tích nội dung và chọn layout phù hợp." }, { step: "02", title: "Bạn kiểm duyệt", text: "Chỉnh tiêu đề, bullet và thứ tự từng slide." }, { step: "03", title: "Xuất PowerPoint", text: "Render và lưu file trực tiếp vào section." }].map(item => <div className="flex gap-3" key={item.step}><span className="grid size-8 shrink-0 place-items-center rounded-xl bg-white/15 text-[10px] font-bold">{item.step}</span><div><strong className="block text-sm">{item.title}</strong><span className="mt-1 block text-xs leading-5 text-white/70">{item.text}</span></div></div>)}</div></aside>
      </div>
    </div>
  );
}
