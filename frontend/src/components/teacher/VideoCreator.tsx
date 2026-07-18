import { ArrowLeftOutlined, CheckCircleFilled, ClockCircleOutlined, EditOutlined, PictureOutlined, PlayCircleOutlined, SoundOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { Alert, Button, Input, Slider } from "antd";
import { useEffect, useRef, useState } from "react";
import { API_BASE_URL } from "@/src/auth/AuthContext";
import Loading from "@/src/components/shared/Loading";

export interface VideoSegment {
  index: number;
  title: string;
  narration_script: string;
  visual_notes: string;
  planned_duration_seconds: number;
}

interface VideoPlanResponse {
  statusCode: number;
  message: string;
  title: string;
  segments: VideoSegment[];
}

export interface GeneratedVideo {
  id: string;
  status: "PROCESSING" | "COMPLETED" | "FAILED";
  url: string | null;
  durationSeconds: number | null;
  errorMessage: string | null;
}

interface VideoCreatorProps {
  sectionId: string;
  sectionTitle: string;
  accessToken: string;
  onBack: () => void;
  onCompleted: (video: GeneratedVideo) => void;
}

async function readError(response: Response, fallback: string) {
  try {
    const body = await response.json() as { error?: string; message?: string };
    return body.message ?? body.error ?? fallback;
  } catch {
    return fallback;
  }
}

function logVideoApi(event: string, details: Record<string, unknown>) {
  console.info(`[VideoCreator] ${event}`, details);
}

function logVideoApiError(event: string, details: Record<string, unknown>) {
  console.error(`[VideoCreator] ${event}`, details);
}

export default function VideoCreator({ sectionId, sectionTitle, accessToken, onBack, onCompleted }: VideoCreatorProps) {
  const isMounted = useRef(true);
  const [durationMinutes, setDurationMinutes] = useState(2);
  const [requirement, setRequirement] = useState("");
  const [voice, setVoice] = useState("");
  const [plan, setPlan] = useState<VideoPlanResponse | null>(null);
  const [video, setVideo] = useState<GeneratedVideo | null>(null);
  const [activeSegment, setActiveSegment] = useState(0);
  const [isPlanning, setIsPlanning] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => () => {
    isMounted.current = false;
  }, []);

  const planVideo = async () => {
    setIsPlanning(true);
    setError("");
    try {
      const payload = {
        sectionId,
        durationMinutes,
        requirement: requirement.trim() || null,
      };
      logVideoApi("POST /video-generation/plan - request", { payload });
      const response = await fetch(`${API_BASE_URL}/video-generation/plan`, {
        method: "POST",
        headers: {
          "Accept": "*/*",
          "Authorization": `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
      });
      logVideoApi("POST /video-generation/plan - response", {
        status: response.status,
        statusText: response.statusText,
        requestId: response.headers.get("X-Request-Id"),
      });
      if (!response.ok) {
        const message = await readError(response, "Không thể lập kế hoạch video.");
        logVideoApiError("POST /video-generation/plan - failed", { status: response.status, message });
        throw new Error(message);
      }

      const result = await response.json() as VideoPlanResponse;
      logVideoApi("POST /video-generation/plan - data", { result });
      if (!result.segments?.length) throw new Error("Backend không trả về segment nào.");
      setPlan(result);
      setActiveSegment(0);
    } catch (caughtError) {
      logVideoApiError("Plan exception", { error: caughtError });
      setError(caughtError instanceof Error ? caughtError.message : "Không thể lập kế hoạch video.");
    } finally {
      setIsPlanning(false);
    }
  };

  const updateSegment = <K extends keyof VideoSegment>(index: number, field: K, value: VideoSegment[K]) => {
    setPlan(current => current ? {
      ...current,
      segments: current.segments.map((segment, segmentIndex) => segmentIndex === index ? { ...segment, [field]: value } : segment),
    } : current);
  };

  const pollVideo = async (id: string) => {
    for (let attempt = 0; attempt < 150 && isMounted.current; attempt += 1) {
      await new Promise(resolve => window.setTimeout(resolve, 4000));
      if (!isMounted.current) return;

      const response = await fetch(`${API_BASE_URL}/video-generation/${id}`, {
        headers: {
          "Accept": "*/*",
          "Authorization": `Bearer ${accessToken}`,
        },
      });
      logVideoApi(`GET /video-generation/${id} - response`, {
        attempt: attempt + 1,
        status: response.status,
        statusText: response.statusText,
        requestId: response.headers.get("X-Request-Id"),
      });
      if (!response.ok) {
        const message = await readError(response, "Không thể kiểm tra trạng thái video.");
        logVideoApiError(`GET /video-generation/${id} - failed`, { attempt: attempt + 1, status: response.status, message });
        throw new Error(message);
      }

      const result = await response.json() as GeneratedVideo;
      logVideoApi(`GET /video-generation/${id} - data`, { attempt: attempt + 1, result });
      setVideo(result);
      if (result.status === "COMPLETED") {
        setIsGenerating(false);
        onCompleted(result);
        return;
      }
      if (result.status === "FAILED") {
        throw new Error(result.errorMessage || "Tạo video thất bại.");
      }
    }
    if (isMounted.current) throw new Error("Quá thời gian chờ tạo video. Vui lòng kiểm tra lại sau.");
  };

  const generateVideo = async () => {
    if (!plan?.segments.length) return;
    setIsGenerating(true);
    setError("");
    try {
      const payload = {
        sectionId,
        segments: plan.segments,
        voice: voice.trim() || null,
      };
      logVideoApi("POST /video-generation/generate - request", { payload });
      const response = await fetch(`${API_BASE_URL}/video-generation/generate`, {
        method: "POST",
        headers: {
          "Accept": "*/*",
          "Authorization": `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
      });
      logVideoApi("POST /video-generation/generate - response", {
        status: response.status,
        statusText: response.statusText,
        requestId: response.headers.get("X-Request-Id"),
      });
      if (!response.ok) {
        const message = await readError(response, "Không thể bắt đầu tạo video.");
        logVideoApiError("POST /video-generation/generate - failed", { status: response.status, message });
        throw new Error(message);
      }

      const result = await response.json() as GeneratedVideo;
      logVideoApi("POST /video-generation/generate - data", { result });
      setVideo(result);
      if (result.status === "COMPLETED") {
        setIsGenerating(false);
        onCompleted(result);
        return;
      }
      if (result.status === "FAILED") throw new Error(result.errorMessage || "Tạo video thất bại.");
      await pollVideo(result.id);
    } catch (caughtError) {
      if (!isMounted.current) return;
      logVideoApiError("Generate exception", { error: caughtError });
      setIsGenerating(false);
      setError(caughtError instanceof Error ? caughtError.message : "Không thể tạo video.");
    }
  };

  if (isPlanning) {
    return (
      <div className="grid min-h-[460px] place-items-center rounded-3xl border border-[#ded5ff] bg-white/80 p-8 text-center shadow-[0_18px_50px_#5b4e8312]">
        <div><Loading size="lg" label="AI đang xây dựng kịch bản video..." /><p className="mt-5 text-sm text-[#7a859b]">Đang phân tích nội dung section và phân chia timeline phù hợp.</p></div>
      </div>
    );
  }

  if (isGenerating) {
    return (
      <div className="relative grid min-h-[500px] place-items-center overflow-hidden rounded-3xl border border-[#ded5ff] bg-gradient-to-br from-[#f5f1ff] via-white to-[#eefaff] p-8 text-center shadow-[0_18px_50px_#5b4e8315]">
        <div className="absolute inset-x-0 bottom-0 h-2 overflow-hidden bg-[#e9e3ff]"><span className="block h-full w-1/3 animate-pulse rounded-full bg-gradient-to-r from-[#7146ef] to-[#4fd7e8]" /></div>
        <div className="relative z-10 max-w-lg">
          <span className="mx-auto mb-6 grid size-20 place-items-center rounded-3xl bg-gradient-to-br from-[#7864f4] to-[#54cde1] text-4xl text-white shadow-xl shadow-[#7146ef35]"><VideoCameraOutlined /></span>
          <Loading size="lg" label="Đang render video..." className="mx-auto" />
          <h3 className="mt-7 text-xl font-semibold text-[#354159]">Video của bạn đang được sản xuất</h3>
          <p className="mt-3 text-sm leading-6 text-[#748099]">Quá trình dựng hình, lồng tiếng và tải video có thể mất vài phút. Trang sẽ tự động cập nhật khi hoàn tất.</p>
          {video?.id && <p className="mt-4 text-xs text-[#9a91b4]">Mã tác vụ: {video.id}</p>}
          {error && <Alert className="mt-5 text-left" type="error" showIcon title={error} />}
        </div>
      </div>
    );
  }

  if (video?.status === "COMPLETED" && video.url) {
    return (
      <div className="overflow-hidden rounded-3xl border border-[#d9d0ff] bg-white/90 shadow-[0_20px_55px_#5b4e8318]">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#ebe7f7] bg-gradient-to-r from-[#f2eeff] to-[#effcff] px-6 py-5">
          <div><span className="flex items-center gap-2 text-xs font-bold text-[#2a9d73]"><CheckCircleFilled /> HOÀN TẤT</span><h3 className="mb-0 mt-1.5 text-xl font-semibold text-[#354159]">Video bài giảng đã sẵn sàng</h3></div>
          <Button icon={<ArrowLeftOutlined />} onClick={onBack}>Quay lại công cụ</Button>
        </div>
        <div className="p-6">
          <video className="aspect-video w-full rounded-2xl bg-black shadow-lg" controls preload="metadata" src={video.url}>Trình duyệt không hỗ trợ phát video.</video>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 text-xs text-[#748099]">
            <span>{video.durationSeconds ? `Thời lượng: ${Math.round(video.durationSeconds)} giây` : "Video đã được lưu vào section"}</span>
            <a className="font-semibold text-[var(--purple)] hover:underline" href={video.url} target="_blank" rel="noreferrer">Mở video trong tab mới</a>
          </div>
        </div>
      </div>
    );
  }

  if (plan) {
    const totalDuration = Math.round(plan.segments.reduce((total, segment) => total + (segment.planned_duration_seconds || 0), 0));
    const currentSegment = plan.segments[activeSegment];
    const isPlanValid = plan.segments.every(segment => segment.title.trim() && segment.narration_script.trim() && segment.planned_duration_seconds > 0);
    return (
      <div className="space-y-5">
        <div className="overflow-hidden rounded-3xl border border-[#ded5ff] bg-white/90 shadow-[0_18px_50px_#5b4e8312]">
          <div className="flex flex-wrap items-center justify-between gap-4 bg-gradient-to-r from-[#f3efff] via-white to-[#eefaff] px-6 py-5">
            <div className="flex items-center gap-3">
              <button className="grid size-10 cursor-pointer place-items-center rounded-xl border border-[#ded7f3] bg-white text-[#6855b7] shadow-sm transition hover:-translate-y-0.5 hover:border-[#c8b9f2]" type="button" onClick={() => setPlan(null)} aria-label="Quay lại thiết lập"><ArrowLeftOutlined /></button>
              <span className="grid size-12 place-items-center rounded-2xl bg-gradient-to-br from-[#7864f4] to-[#56d1df] text-xl text-white shadow-lg shadow-[#7146ef2b]"><VideoCameraOutlined /></span>
              <div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">AI VIDEO STUDIO</span><h3 className="mb-0 mt-1 text-xl font-semibold text-[#354159]">Duyệt kịch bản video</h3></div>
            </div>
            <div className="flex items-center gap-2 text-[11px] font-semibold text-[#68748d]"><span className="rounded-full bg-[#eefbf6] px-3 py-1.5 text-[#2a9d73]"><CheckCircleFilled /> Thiết lập</span><span className="rounded-full bg-[var(--purple)] px-3 py-1.5 text-white">2. Duyệt kịch bản</span></div>
          </div>
          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#ebe6fa] px-6 py-4">
            <div><strong className="block text-sm text-[#3e4960]">{plan.title || sectionTitle}</strong><span className="mt-1 block text-xs text-[#8791a5]">Chọn từng cảnh để kiểm tra lời đọc và hướng dẫn hình ảnh.</span></div>
            <div className="flex items-center gap-2 rounded-full bg-[#f5f2fc] px-4 py-2 text-xs font-semibold text-[#65718a]"><ClockCircleOutlined /> {plan.segments.length} cảnh · khoảng {totalDuration} giây</div>
          </div>
        </div>

        <div className="grid min-h-[520px] gap-5 lg:grid-cols-[280px_minmax(0,1fr)]">
          <aside className="h-fit rounded-3xl border border-[#e1daf5] bg-[#f8f6fd] p-3 lg:sticky lg:top-24">
            <div className="mb-3 flex items-center justify-between px-2"><span className="text-xs font-bold tracking-wider text-[#71658e]">TIMELINE CÁC CẢNH</span><span className="rounded-full bg-white px-2.5 py-1 text-[10px] font-bold text-[var(--purple)] shadow-sm">{plan.segments.length} cảnh</span></div>
            <div className="max-h-[560px] space-y-2 overflow-y-auto pr-1">
              {plan.segments.map((segment, index) => {
                const isComplete = Boolean(segment.title.trim() && segment.narration_script.trim() && segment.planned_duration_seconds > 0);
                return <button className={`group w-full rounded-2xl border p-3 text-left transition ${activeSegment === index ? "border-[#a891ed] bg-white shadow-[0_8px_22px_#7146ef18]" : "border-transparent hover:border-[#ddd4f7] hover:bg-white/70"}`} type="button" key={`${segment.index}-${index}`} onClick={() => setActiveSegment(index)}><span className="flex items-center justify-between"><span className="text-[10px] font-bold text-[var(--purple)]">CẢNH {index + 1}</span><span className={`size-2 rounded-full ${isComplete ? "bg-[#45c69b]" : "bg-[#e9a0af]"}`} /></span><strong className="mt-1.5 line-clamp-2 block text-xs leading-5 text-[#536078]">{segment.title || "Cảnh chưa có tiêu đề"}</strong><span className="mt-1 flex items-center gap-1 text-[10px] text-[#9a93ab]"><ClockCircleOutlined /> {segment.planned_duration_seconds || 0} giây</span></button>;
              })}
            </div>
          </aside>

          <section className="overflow-hidden rounded-3xl border border-[#dfd8f4] bg-white shadow-[0_16px_45px_#5b4e8310]">
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#ebe7f5] bg-[#fbfaff] px-5 py-4"><div><span className="text-[10px] font-bold tracking-wider text-[var(--purple)]">CẢNH {activeSegment + 1}</span><h4 className="mb-0 mt-1 text-base font-semibold text-[#354159]">Chỉnh sửa nội dung cảnh</h4></div><span className="flex items-center gap-1.5 rounded-full bg-white px-3 py-1.5 text-xs font-semibold text-[#74688f] shadow-sm"><EditOutlined /> Có thể chỉnh sửa</span></div>
            <div className="space-y-5 p-5">
              <div className="grid gap-4 sm:grid-cols-[minmax(0,1fr)_150px]">
                <label><span className="mb-2 block text-xs font-bold uppercase tracking-wide text-[#665a80]">Tiêu đề cảnh <span className="text-[#e4588b]">*</span></span><Input size="large" value={currentSegment.title} onChange={event => updateSegment(activeSegment, "title", event.target.value)} placeholder="Nhập tiêu đề cảnh" /></label>
                <label><span className="mb-2 block text-xs font-bold uppercase tracking-wide text-[#665a80]">Thời lượng <span className="text-[#e4588b]">*</span></span><Input size="large" type="number" min={0.1} step={0.1} suffix="giây" value={currentSegment.planned_duration_seconds} onChange={event => updateSegment(activeSegment, "planned_duration_seconds", Number(event.target.value))} /></label>
              </div>
              <label className="block"><span className="mb-2 flex items-center gap-2 text-xs font-bold uppercase tracking-wide text-[#665a80]"><span className="grid size-7 place-items-center rounded-lg bg-[#eee9ff] text-[var(--purple)]"><SoundOutlined /></span>Lời thuyết minh <span className="text-[#e4588b]">*</span></span><Input.TextArea value={currentSegment.narration_script} onChange={event => updateSegment(activeSegment, "narration_script", event.target.value)} autoSize={{ minRows: 6, maxRows: 12 }} placeholder="Nội dung AI sẽ đọc trong cảnh này..." showCount maxLength={3000} /></label>
              <label className="block"><span className="mb-2 flex items-center gap-2 text-xs font-bold uppercase tracking-wide text-[#665a80]"><span className="grid size-7 place-items-center rounded-lg bg-[#e9f9fc] text-[#2aa9c0]"><PictureOutlined /></span>Hướng dẫn hình ảnh</span><Input.TextArea value={currentSegment.visual_notes} onChange={event => updateSegment(activeSegment, "visual_notes", event.target.value)} autoSize={{ minRows: 4, maxRows: 10 }} placeholder="Mô tả hình ảnh, chuyển động hoặc chữ xuất hiện trên màn hình..." showCount maxLength={2000} /></label>
              <div className="rounded-2xl border border-dashed border-[#d7cdf4] bg-[#faf8ff] px-4 py-3 text-xs leading-5 text-[#776d8f]">Thời lượng toàn video sẽ tự cập nhật khi bạn thay đổi thời lượng của từng cảnh.</div>
            </div>
          </section>
        </div>

        {error && <Alert type="error" showIcon title={error} />}
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#e7e1f8] bg-white/90 p-4 shadow-[0_10px_30px_#5b4e830a]">
          <div className="flex flex-wrap items-center gap-3"><button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={() => setPlan(null)}><ArrowLeftOutlined className="showcase-button-icon" />Chỉnh lại thiết lập</button>{!isPlanValid && <span className="text-xs text-[#d45778]">Hãy điền đủ tiêu đề, lời đọc và thời lượng.</span>}</div>
          <button className="showcase-button showcase-button-primary flex cursor-pointer items-center justify-center gap-2 font-bold disabled:cursor-not-allowed disabled:opacity-45 disabled:hover:translate-y-0" type="button" disabled={!isPlanValid} onClick={() => void generateVideo()}><PlayCircleOutlined className="showcase-button-icon" />Xác nhận và render video</button>
        </div>
      </div>
    );
  }

  return (
    <div className="overflow-hidden rounded-3xl border border-[#ded5ff] bg-white/90 shadow-[0_18px_50px_#5b4e8315]">
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#ebe6fa] bg-gradient-to-r from-[#f3efff] via-white to-[#eef9ff] px-6 py-5">
        <div className="flex items-center gap-3">
          <button className="grid size-10 cursor-pointer place-items-center rounded-xl border border-[#ded7f3] bg-white text-[#6855b7] shadow-sm transition hover:-translate-y-0.5 hover:border-[#c8b9f2]" type="button" onClick={onBack} aria-label="Quay lại"><ArrowLeftOutlined /></button>
          <span className="grid size-12 place-items-center rounded-2xl bg-gradient-to-br from-[#7864f4] to-[#56d1df] text-xl text-white shadow-lg shadow-[#7146ef30]"><VideoCameraOutlined /></span>
          <div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">AI VIDEO STUDIO</span><h3 className="mb-0 mt-1 text-xl font-semibold text-[#354159]">Tạo video cho {sectionTitle}</h3></div>
        </div>
        <div className="flex items-center gap-2 text-[11px] font-semibold text-[#68748d]"><span className="rounded-full bg-[var(--purple)] px-3 py-1.5 text-white">1. Thiết lập</span><span className="rounded-full bg-white px-3 py-1.5 shadow-sm">2. Duyệt kịch bản</span></div>
      </div>
      <div className="grid gap-7 p-6 lg:grid-cols-[minmax(0,1fr)_300px]">
        <section>
          <h4 className="m-0 text-lg font-semibold text-[#354159]">Thiết lập video bài giảng</h4>
          <p className="mt-2 text-sm leading-6 text-[#7a859b]">AI sẽ đọc nội dung tiêu mục, xây dựng kịch bản theo từng cảnh để bạn duyệt trước khi render.</p>
          {error && <Alert className="mt-5" type="error" showIcon title={error} closable onClose={() => setError("")} />}
          <div className="mt-6 space-y-6">
            <div className="rounded-2xl border border-[#e7e1f8] bg-[#fbfaff] p-5">
              <div className="mb-4 flex items-center justify-between"><div><span className="block text-sm font-semibold text-[#3f4b63]">Thời lượng mong muốn</span><span className="mt-1 block text-xs text-[#8a94a7]">AI sẽ tự phân bổ thời gian cho từng cảnh.</span></div><span className="rounded-full bg-[var(--lavender)] px-3 py-1.5 text-xs font-bold text-[var(--purple)]">{durationMinutes} phút</span></div>
              <div className="px-2 pb-2"><Slider min={1} max={4} step={1} marks={{ 1: "1 phút", 2: "2 phút", 3: "3 phút", 4: "4 phút" }} value={durationMinutes} onChange={setDurationMinutes} /></div>
            </div>
            <label className="block"><span className="mb-2 block text-sm font-semibold text-[#3f4b63]">Phong cách và yêu cầu <span className="font-normal text-[#929bad]">(không bắt buộc)</span></span><Input.TextArea value={requirement} onChange={event => setRequirement(event.target.value)} placeholder="Ví dụ: Giải thích sinh động, dùng ví dụ thực tế, hình ảnh tối giản và phù hợp với học sinh..." autoSize={{ minRows: 6, maxRows: 10 }} maxLength={2000} showCount /></label>
            <label className="block"><span className="mb-2 flex items-center gap-2 text-sm font-semibold text-[#3f4b63]"><SoundOutlined className="text-[var(--purple)]" />Giọng đọc <span className="font-normal text-[#929bad]">(không bắt buộc)</span></span><Input size="large" value={voice} onChange={event => setVoice(event.target.value)} placeholder="Để trống để dùng giọng đọc mặc định" /><span className="mt-2 block text-xs text-[#929bad]">Có thể nhập mã giọng, ví dụ: vi-VN-HoaiMyNeural.</span></label>
            <button className="showcase-button showcase-button-primary flex h-12 w-full cursor-pointer items-center justify-center gap-2 font-bold" type="button" onClick={() => void planVideo()}><PlayCircleOutlined className="showcase-button-icon" />Tạo kịch bản video</button>
          </div>
        </section>

        <aside className="h-fit overflow-hidden rounded-3xl bg-gradient-to-br from-[#6850d5] via-[#7864e7] to-[#41b8d0] p-6 text-white shadow-xl shadow-[#7146ef24]">
          <VideoCameraOutlined className="text-4xl" />
          <h4 className="mb-0 mt-5 text-lg font-semibold">Quy trình tạo video</h4>
          <p className="mt-2 text-xs leading-5 text-white/70">Bạn luôn được duyệt nội dung trước khi hệ thống bắt đầu render.</p>
          <div className="mt-6 space-y-5">{[{ step: "01", title: "AI lập kịch bản", text: "Phân tích bài học và chia nội dung thành từng cảnh." }, { step: "02", title: "Bạn kiểm duyệt", text: "Sửa lời đọc, hình ảnh và thời lượng cho từng cảnh." }, { step: "03", title: "Render video", text: "Dựng hình, lồng tiếng và lưu video vào tiêu mục." }].map(item => <div className="flex gap-3" key={item.step}><span className="grid size-8 shrink-0 place-items-center rounded-xl bg-white/15 text-[10px] font-bold">{item.step}</span><div><strong className="block text-sm">{item.title}</strong><span className="mt-1 block text-xs leading-5 text-white/70">{item.text}</span></div></div>)}</div>
          <div className="mt-7 rounded-2xl border border-white/15 bg-white/10 p-4"><span className="text-[10px] font-bold uppercase tracking-[.16em] text-white/60">Thiết lập hiện tại</span><div className="mt-3 flex items-center justify-between text-xs"><span>Thời lượng</span><strong>{durationMinutes} phút</strong></div><div className="mt-2 flex items-center justify-between text-xs"><span>Giọng đọc</span><strong>{voice.trim() ? "Tùy chỉnh" : "Mặc định"}</strong></div></div>
        </aside>
      </div>
    </div>
  );
}
