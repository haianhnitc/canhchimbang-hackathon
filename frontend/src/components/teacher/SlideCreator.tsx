import {
  ArrowLeftOutlined,
  CheckCircleFilled,
  CloudUploadOutlined,
  DeleteOutlined,
  DownOutlined,
  EditOutlined,
  ExportOutlined,
  EyeOutlined,
  FilePdfOutlined,
  FileTextOutlined,
  LockOutlined,
  PictureOutlined,
  PlusOutlined,
  ReloadOutlined,
  SaveOutlined,
  SafetyCertificateOutlined,
  UpOutlined,
} from "@ant-design/icons";
import { Input, Select } from "antd";
import { useState } from "react";

const steps = ["Thiết lập", "Dàn ý", "Nội dung Slide", "Chất lượng", "Xem trước & Xuất"];

const sourceOptions = [
  { id: "lms", title: "Nội dung LMS", description: "Dùng nội dung đã có trong khóa học", icon: FileTextOutlined, comingSoon: true },
  { id: "pdf", title: "PDF / Word", description: "Tải tài liệu từ thiết bị", icon: FilePdfOutlined, comingSoon: true },
  { id: "transcript", title: "Video transcript", description: "Dán nội dung transcript video", icon: CloudUploadOutlined, comingSoon: true },
  { id: "text", title: "Nhập văn bản", description: "Nhập hoặc dán nội dung trực tiếp", icon: EditOutlined, comingSoon: false },
];

const defaultOutline = [
  "Mở đầu và mục tiêu bài học",
  "Khái niệm cốt lõi",
  "Quy trình và ví dụ minh họa",
  "Bài tập áp dụng",
  "Tóm tắt và câu hỏi ôn tập",
];

const initialSlides = [
  { title: "Sức mạnh của GenAI", content: "Khám phá cách AI tạo sinh thay đổi quy trình sản xuất nội dung và truyền thông.", locked: false },
  { title: "Mục tiêu bài học", content: "Nhận diện các ứng dụng chính, đánh giá cơ hội và áp dụng GenAI có trách nhiệm.", locked: false },
  { title: "Khái niệm cốt lõi", content: "GenAI học từ dữ liệu để tạo văn bản, hình ảnh, âm thanh và nhiều loại nội dung mới.", locked: false },
];

interface SlideCreatorProps {
  lessonTitle: string;
  onBack: () => void;
  onSaveDraft: () => void;
}

export default function SlideCreator({ lessonTitle, onBack, onSaveDraft }: SlideCreatorProps) {
  const [currentStep, setCurrentStep] = useState(0);
  const [sourceType, setSourceType] = useState("text");
  const [sourceText, setSourceText] = useState("");
  const [slideCount, setSlideCount] = useState("12");
  const [style, setStyle] = useState("Hiện đại");
  const [outline, setOutline] = useState(defaultOutline);
  const [slides, setSlides] = useState(initialSlides);
  const [activeSlide, setActiveSlide] = useState(0);
  const [draftSaved, setDraftSaved] = useState(false);
  const [qualityChecked, setQualityChecked] = useState(false);
  const [notice, setNotice] = useState("");

  const selectSource = (id: string) => {
    setSourceType(id);
  };

  const moveOutline = (index: number, direction: -1 | 1) => {
    const target = index + direction;
    if (target < 0 || target >= outline.length) return;
    setOutline(current => {
      const next = [...current];
      [next[index], next[target]] = [next[target], next[index]];
      return next;
    });
  };

  const updateSlide = (field: "title" | "content", value: string) => {
    setSlides(current => current.map((slide, index) => index === activeSlide ? { ...slide, [field]: value } : slide));
  };

  const saveDraft = () => {
    if (!draftSaved) onSaveDraft();
    setDraftSaved(true);
    setNotice("Đã lưu bản nháp Slide");
  };

  const exportSlide = (format: string) => {
    setNotice(format === "LMS" ? "Slide đã sẵn sàng để xuất bản lên LMS" : `Đang chuẩn bị file ${format}`);
  };

  return (
    <div className="overflow-hidden rounded-3xl border border-[#dfd8f5] bg-white/90 shadow-[0_20px_55px_#5b4e8318]">
      <div className="border-b border-[#e9e4f5] bg-gradient-to-r from-[#f3efff] via-white to-[#eef9ff] px-6 py-5">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <button className="grid size-10 place-items-center rounded-xl border border-[#ddd5ef] bg-white text-[#657087] transition hover:border-[#baa8f4] hover:text-[var(--purple)]" type="button" onClick={onBack} aria-label="Quay lại danh sách công cụ"><ArrowLeftOutlined /></button>
            <div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">BẮT ĐẦU TẠO SLIDE</span><h3 className="mb-0 mt-1 text-xl font-semibold text-[#303b53]">Tạo Slide</h3><p className="mb-0 mt-1 text-xs text-[#7d879b]">{lessonTitle}</p></div>
          </div>
          <button className="flex items-center gap-2 rounded-xl border border-[#d9d2eb] bg-white px-4 py-2.5 text-sm font-semibold text-[#59657c] transition hover:border-[#bcaaf3] hover:text-[var(--purple)]" type="button" onClick={saveDraft}><SaveOutlined /> {draftSaved ? "Đã lưu bản nháp" : "Lưu bản nháp"}</button>
        </div>
      </div>

      <div className="overflow-x-auto border-b border-[#ebe7f4] bg-[#fcfbff] px-6 py-4">
        <div className="flex min-w-[760px] items-center">
          {steps.map((step, index) => (
            <div className="flex flex-1 items-center last:flex-none" key={step}>
              <button className={`flex items-center gap-2 border-0 bg-transparent text-xs font-semibold ${index === currentStep ? "text-[var(--purple)]" : index < currentStep ? "text-[#2a9d73]" : "text-[#9aa2b2]"}`} type="button" onClick={() => index <= currentStep && setCurrentStep(index)}>
                <span className={`grid size-7 place-items-center rounded-full ${index === currentStep ? "bg-[var(--purple)] text-white shadow-md shadow-[#7146ef35]" : index < currentStep ? "bg-[#e9faf3] text-[#2a9d73]" : "bg-[#eceef4]"}`}>{index < currentStep ? <CheckCircleFilled /> : index + 1}</span>{step}
              </button>
              {index < steps.length - 1 && <span className={`mx-3 h-px flex-1 ${index < currentStep ? "bg-[#8fd9be]" : "bg-[#dddfea]"}`} />}
            </div>
          ))}
        </div>
      </div>

      <div className="p-6 max-[640px]:p-4">
        {currentStep === 0 && (
          <section>
            <div className="mb-5"><h4 className="m-0 text-lg font-semibold text-[#354159]">Thiết lập Slide</h4><p className="mt-2 text-sm text-[#7a859b]">Chọn nguồn nội dung và thiết lập yêu cầu để AI tạo dàn ý phù hợp.</p></div>
            <h5 className="mb-3 text-sm font-semibold text-[#4d5870]">Chọn tài liệu nguồn</h5>
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              {sourceOptions.map(option => { const Icon = option.icon; return <button className={`relative rounded-2xl border p-4 text-left transition ${option.comingSoon ? "cursor-not-allowed border-[#e5e6ec] bg-[#f6f6f9] opacity-70" : sourceType === option.id ? "border-[#9d83ee] bg-[#f4f0ff] shadow-[0_10px_25px_#7146ef18] hover:-translate-y-0.5" : "border-[#e3e5ed] bg-white hover:-translate-y-0.5 hover:border-[#cdbff5]"}`} type="button" key={option.id} onClick={() => selectSource(option.id)} disabled={option.comingSoon}>{option.comingSoon && <span className="absolute right-3 top-3 rounded-full bg-[#ececf2] px-2 py-1 text-[9px] font-bold uppercase tracking-wide text-[#858c9b]">Sắp ra mắt</span>}<Icon className={`text-xl ${option.comingSoon ? "text-[#a9aeba]" : "text-[var(--purple)]"}`} /><strong className="mt-3 block text-sm text-[#414d65]">{option.title}</strong><span className="mt-1 block text-xs leading-5 text-[#838da0]">{option.description}</span></button>; })}
            </div>
            <div className="mt-5 rounded-2xl border border-dashed border-[#cfc4ed] bg-[#faf8ff] p-5">
              <Input.TextArea value={sourceText} onChange={event => setSourceText(event.target.value)} placeholder="Nhập hoặc dán nội dung nguồn tại đây..." autoSize={{ minRows: 5, maxRows: 10 }} showCount maxLength={20000} />
            </div>
            <div className="mt-5 grid gap-5 rounded-2xl border border-[#ebe7f4] bg-[#fcfbff] p-5 sm:grid-cols-2">
              <label><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Số Slide</span><Input size="large" type="number" min={5} max={50} value={slideCount} onChange={event => setSlideCount(event.target.value)} /></label>
              <label><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Phong cách</span><Select className="w-full" size="large" value={style} onChange={setStyle} options={["Hiện đại", "Tối giản", "Học thuật", "Kể chuyện", "Sinh động"].map(value => ({ value, label: value }))} /></label>
            </div>
          </section>
        )}

        {currentStep === 1 && (
          <section>
            <div className="mb-5 flex flex-wrap items-center justify-between gap-3"><div><h4 className="m-0 text-lg font-semibold text-[#354159]">Kiểm tra dàn ý AI tạo</h4><p className="mt-2 text-sm text-[#7a859b]">Thêm mục, xóa, di chuyển hoặc tạo lại trước khi xác nhận.</p></div><button className="rounded-xl border border-[#d9d2eb] bg-white px-4 py-2.5 text-sm font-semibold text-[var(--purple)]" type="button" onClick={() => setOutline([...defaultOutline].reverse())}><ReloadOutlined /> Tạo lại</button></div>
            <div className="space-y-3">{outline.map((item, index) => <div className="flex items-center gap-3 rounded-2xl border border-[#e4e2ec] bg-white p-3" key={`${item}-${index}`}><span className="grid size-8 shrink-0 place-items-center rounded-lg bg-[var(--lavender)] text-xs font-bold text-[var(--purple)]">{index + 1}</span><Input className="min-w-0 flex-1" variant="borderless" value={item} onChange={event => setOutline(current => current.map((value, itemIndex) => itemIndex === index ? event.target.value : value))} /><button className="text-[#8b93a4] disabled:opacity-25" type="button" disabled={index === 0} onClick={() => moveOutline(index, -1)} aria-label="Di chuyển lên"><UpOutlined /></button><button className="text-[#8b93a4] disabled:opacity-25" type="button" disabled={index === outline.length - 1} onClick={() => moveOutline(index, 1)} aria-label="Di chuyển xuống"><DownOutlined /></button><button className="text-[#d9657e]" type="button" onClick={() => setOutline(current => current.filter((_, itemIndex) => itemIndex !== index))} aria-label="Xóa mục"><DeleteOutlined /></button></div>)}</div>
            <button className="mt-4 flex w-full items-center justify-center gap-2 rounded-xl border border-dashed border-[#cfc4ed] bg-[#faf8ff] py-3 text-sm font-semibold text-[var(--purple)]" type="button" onClick={() => setOutline(current => [...current, "Mục mới"])}><PlusOutlined /> Thêm mục</button>
          </section>
        )}

        {currentStep === 2 && (
          <section>
            <div className="mb-5"><h4 className="m-0 text-lg font-semibold text-[#354159]">Chỉnh nội dung từng Slide</h4><p className="mt-2 text-sm text-[#7a859b]">Viết lại, rút gọn, thêm ví dụ, tạo hình hoặc khóa nội dung.</p></div>
            <div className="grid min-h-[430px] gap-4 lg:grid-cols-[220px_1fr]">
              <div className="space-y-2 rounded-2xl bg-[#f5f2fb] p-3">{slides.map((slide, index) => <button className={`w-full rounded-xl p-3 text-left transition ${activeSlide === index ? "bg-white shadow-sm ring-1 ring-[#cabcf2]" : "hover:bg-white/70"}`} type="button" key={`${slide.title}-${index}`} onClick={() => setActiveSlide(index)}><span className="text-[10px] font-bold text-[var(--purple)]">SLIDE {index + 1}</span><strong className="mt-1 line-clamp-2 block text-xs leading-5 text-[#536078]">{slide.title}</strong></button>)}</div>
              <div className="rounded-2xl border border-[#e4e1ed] bg-white p-5">
                <div className="mb-4 flex flex-wrap gap-2"><button className="rounded-lg bg-[#f3efff] px-3 py-2 text-xs font-semibold text-[var(--purple)]" type="button" onClick={() => updateSlide("content", `Phiên bản viết lại: ${slides[activeSlide].content}`)}><ReloadOutlined /> Viết lại</button><button className="rounded-lg bg-[#f3efff] px-3 py-2 text-xs font-semibold text-[var(--purple)]" type="button" onClick={() => updateSlide("content", slides[activeSlide].content.split(".")[0])}>Rút gọn</button><button className="rounded-lg bg-[#f3efff] px-3 py-2 text-xs font-semibold text-[var(--purple)]" type="button" onClick={() => updateSlide("content", `${slides[activeSlide].content}\n\nVí dụ: Ứng dụng vào một tình huống thực tế.`)}>Thêm ví dụ</button><button className="rounded-lg bg-[#fff2f7] px-3 py-2 text-xs font-semibold text-[#d45c91]" type="button"><PictureOutlined /> Tạo hình</button><button className="rounded-lg bg-[#eefbf6] px-3 py-2 text-xs font-semibold text-[#2a9d73]" type="button" onClick={() => setSlides(current => current.map((slide, index) => index === activeSlide ? { ...slide, locked: !slide.locked } : slide))}><LockOutlined /> {slides[activeSlide].locked ? "Đã khóa" : "Khóa nội dung"}</button></div>
                <Input value={slides[activeSlide].title} onChange={event => updateSlide("title", event.target.value)} size="large" className="mb-4 font-semibold" disabled={slides[activeSlide].locked} />
                <Input.TextArea value={slides[activeSlide].content} onChange={event => updateSlide("content", event.target.value)} autoSize={{ minRows: 10, maxRows: 18 }} disabled={slides[activeSlide].locked} />
                <div className="mt-4 flex justify-end"><button className="rounded-xl bg-[var(--purple)] px-5 py-2.5 text-sm font-semibold text-white" type="button" onClick={() => setNotice(`Đã lưu chỉnh sửa Slide ${activeSlide + 1}`)}><SaveOutlined /> Lưu chỉnh sửa</button></div>
              </div>
            </div>
          </section>
        )}

        {currentStep === 3 && (
          <section>
            <div className="mb-5"><h4 className="m-0 text-lg font-semibold text-[#354159]">Kiểm tra chất lượng</h4><p className="mt-2 text-sm text-[#7a859b]">Kiểm tra lỗi nội dung, code, nguồn và accessibility trước khi xuất bản.</p></div>
            <div className="grid gap-4 sm:grid-cols-2">{["Nội dung và chính tả", "Code và công thức", "Trích dẫn nguồn", "Accessibility"].map((item, index) => <div className="flex items-center gap-4 rounded-2xl border border-[#e5e3ec] bg-white p-5" key={item}><span className={`grid size-11 place-items-center rounded-xl text-lg ${qualityChecked ? "bg-[#eafaf4] text-[#2a9d73]" : "bg-[#f0edf8] text-[#8c7daf]"}`}>{qualityChecked ? <CheckCircleFilled /> : <SafetyCertificateOutlined />}</span><span className="flex-1"><strong className="block text-sm text-[#4c5870]">{item}</strong><span className="mt-1 block text-xs text-[#8791a5]">{qualityChecked ? index === 2 ? "2 nguồn đã được xác minh" : "Không phát hiện lỗi" : "Chưa kiểm tra"}</span></span></div>)}</div>
            <div className="mt-5 flex justify-end"><button className="rounded-xl bg-[var(--purple)] px-5 py-3 text-sm font-semibold text-white shadow-md shadow-[#7146ef2b]" type="button" onClick={() => setQualityChecked(true)}><SafetyCertificateOutlined /> {qualityChecked ? "Kiểm tra lại" : "Bắt đầu kiểm tra"}</button></div>
          </section>
        )}

        {currentStep === 4 && (
          <section>
            <div className="mb-5"><h4 className="m-0 text-lg font-semibold text-[#354159]">Xem trước và xuất bản</h4><p className="mt-2 text-sm text-[#7a859b]">Xem toàn bộ Slide như học sinh trước khi xuất bản hoặc xuất file.</p></div>
            <div className="overflow-hidden rounded-3xl bg-gradient-to-br from-[#6f52d9] via-[#8567e9] to-[#4faed8] p-8 text-white shadow-[0_22px_50px_#6547c735] sm:p-12"><span className="text-xs font-bold tracking-[.2em] text-white/70">SLIDE 1 / {slides.length}</span><h5 className="mt-6 max-w-2xl text-3xl font-semibold leading-tight">{slides[0].title}</h5><p className="mt-4 max-w-2xl text-base leading-7 text-white/85">{slides[0].content}</p><div className="mt-10 flex gap-2"><span className="h-1.5 w-8 rounded-full bg-white" />{slides.slice(1).map((_, index) => <span className="h-1.5 w-3 rounded-full bg-white/35" key={index} />)}</div></div>
            <button className="mt-4 flex items-center gap-2 text-sm font-semibold text-[var(--purple)]" type="button"><EyeOutlined /> Xem trước toàn màn hình</button>
            <div className="mt-8 border-t border-[#ebe7f4] pt-6"><h5 className="m-0 text-base font-semibold text-[#3f4b63]">Xuất bản hoặc xuất file</h5><div className="mt-4 grid gap-3 sm:grid-cols-3"><button className="rounded-xl bg-[var(--purple)] px-4 py-3 text-sm font-semibold text-white shadow-md shadow-[#7146ef2b]" type="button" onClick={() => exportSlide("LMS")}><CheckCircleFilled /> Xuất bản lên LMS</button><button className="rounded-xl border border-[#d9d2eb] bg-white px-4 py-3 text-sm font-semibold text-[#59657c]" type="button" onClick={() => exportSlide("PPTX")}><ExportOutlined /> Xuất PPTX</button><button className="rounded-xl border border-[#d9d2eb] bg-white px-4 py-3 text-sm font-semibold text-[#59657c]" type="button" onClick={() => exportSlide("PDF")}><ExportOutlined /> Xuất PDF</button></div></div>
          </section>
        )}

        <div className="mt-8 flex flex-wrap items-center justify-between gap-3 border-t border-[#ebe7f4] pt-5">
          <span className="text-xs font-medium text-[#2a9d73]">{notice}</span>
          <div className="ml-auto flex gap-3"><button className="rounded-xl border border-[#d9d2eb] bg-white px-4 py-2.5 text-sm font-semibold text-[#657087] disabled:opacity-40" type="button" disabled={currentStep === 0} onClick={() => setCurrentStep(step => step - 1)}>Quay lại</button>{currentStep < steps.length - 1 && <button className="rounded-xl bg-[var(--purple)] px-5 py-2.5 text-sm font-semibold text-white shadow-md shadow-[#7146ef2b] disabled:cursor-not-allowed disabled:opacity-45" type="button" disabled={currentStep === 0 && !sourceText.trim()} onClick={() => setCurrentStep(step => step + 1)}>{currentStep === 0 ? "Tạo dàn ý" : currentStep === 1 ? "Xác nhận dàn ý" : currentStep === 2 ? "Lưu và kiểm tra" : "Tiếp tục"}</button>}</div>
        </div>
      </div>
    </div>
  );
}
