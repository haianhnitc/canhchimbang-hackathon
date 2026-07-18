import { ArrowLeftOutlined, CheckCircleFilled, ClockCircleOutlined, PlayCircleOutlined, VideoCameraOutlined } from "@ant-design/icons";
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

export default function VideoCreator({ sectionId, accessToken, onBack, onCompleted }: VideoCreatorProps) {
  const isMounted = useRef(true);
  const [durationMinutes, setDurationMinutes] = useState(2);
  const [requirement, setRequirement] = useState("");
  const [voice, setVoice] = useState("");
  const [plan, setPlan] = useState<VideoPlanResponse | null>(null);
  const [video, setVideo] = useState<GeneratedVideo | null>(null);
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
    return (
      <div className="space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[#ded5ff] bg-gradient-to-r from-[#f4f0ff] via-white to-[#eefaff] p-5 shadow-[0_14px_40px_#5b4e8312]">
          <div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">KỊCH BẢN VIDEO</span><h3 className="mb-0 mt-1.5 text-xl font-semibold text-[#354159]">Kiểm tra các segments trước khi tạo</h3></div>
          <div className="flex items-center gap-2 rounded-full bg-white px-4 py-2 text-xs font-semibold text-[#65718a] shadow-sm"><ClockCircleOutlined /> {plan.segments.length} segments · khoảng {totalDuration} giây</div>
        </div>

        {plan.segments.map((segment, index) => (
          <article className="overflow-hidden rounded-3xl border border-[#e2dcf5] bg-white/90 shadow-[0_14px_38px_#5b4e830e]" key={`${segment.index}-${index}`}>
            <div className="flex items-center gap-4 border-b border-[#efebf8] bg-[#faf8ff] px-5 py-4">
              <span className="grid size-10 shrink-0 place-items-center rounded-2xl bg-[var(--purple)] text-sm font-bold text-white shadow-md shadow-[#7146ef30]">{index + 1}</span>
              <Input className="font-semibold" value={segment.title} onChange={event => updateSegment(index, "title", event.target.value)} aria-label={`Tiêu đề segment ${index + 1}`} />
              <div className="flex shrink-0 items-center gap-2 text-xs text-[#7a859b]"><ClockCircleOutlined /><Input className="!w-20" type="number" min={0.1} step={0.1} value={segment.planned_duration_seconds} onChange={event => updateSegment(index, "planned_duration_seconds", Number(event.target.value))} aria-label={`Thời lượng segment ${index + 1}`} /> giây</div>
            </div>
            <div className="grid gap-5 p-5 md:grid-cols-2">
              <label><span className="mb-2 block text-xs font-semibold text-[#4d5870]">Lời thuyết minh</span><Input.TextArea value={segment.narration_script} onChange={event => updateSegment(index, "narration_script", event.target.value)} autoSize={{ minRows: 4, maxRows: 10 }} /></label>
              <label><span className="mb-2 block text-xs font-semibold text-[#4d5870]">Gợi ý hình ảnh</span><Input.TextArea value={segment.visual_notes} onChange={event => updateSegment(index, "visual_notes", event.target.value)} autoSize={{ minRows: 4, maxRows: 10 }} /></label>
            </div>
          </article>
        ))}

        {error && <Alert type="error" showIcon title={error} />}
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#e7e1f8] bg-white/80 p-4">
          <Button icon={<ArrowLeftOutlined />} onClick={() => setPlan(null)}>Chỉnh lại yêu cầu</Button>
          <Button type="primary" size="large" icon={<PlayCircleOutlined />} onClick={() => void generateVideo()}>Xác nhận và tạo video</Button>
        </div>
      </div>
    );
  }

  return (
    <div className="overflow-hidden rounded-3xl border border-[#ded5ff] bg-white/90 shadow-[0_18px_50px_#5b4e8315]">
      <div className="border-b border-[#ebe6fa] bg-gradient-to-r from-[#f3efff] via-white to-[#eef9ff] px-6 py-5">
        <button className="mb-4 flex items-center gap-2 border-0 bg-transparent text-xs font-semibold text-[#748099]" type="button" onClick={onBack}><ArrowLeftOutlined /> Quay lại</button>
        <div className="flex items-center gap-4"><span className="grid size-14 place-items-center rounded-2xl bg-gradient-to-br from-[#7864f4] to-[#56d1df] text-2xl text-white shadow-lg shadow-[#7146ef30]"><VideoCameraOutlined /></span><div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">AI VIDEO STUDIO</span><h3 className="mb-0 mt-1 text-xl font-semibold text-[#354159]">Tạo video bài giảng</h3></div></div>
      </div>
      <div className="space-y-6 p-6">
        <div>
          <div className="mb-2 flex items-center justify-between"><label className="text-sm font-semibold text-[#3f4b63]">Thời lượng video</label><span className="rounded-full bg-[var(--lavender)] px-3 py-1 text-xs font-bold text-[var(--purple)]">{durationMinutes} phút</span></div>
          <Slider min={1} max={4} step={1} marks={{ 1: "1 phút", 2: "2 phút", 3: "3 phút", 4: "4 phút" }} value={durationMinutes} onChange={setDurationMinutes} />
        </div>
        <label className="block"><span className="mb-2 block text-sm font-semibold text-[#3f4b63]">Yêu cầu cho video</span><Input.TextArea value={requirement} onChange={event => setRequirement(event.target.value)} placeholder="Ví dụ: Phong cách sinh động, giải thích bằng ví dụ thực tế, ưu tiên hình ảnh trực quan..." autoSize={{ minRows: 5, maxRows: 10 }} maxLength={2000} showCount /></label>
        <label className="block"><span className="mb-2 block text-sm font-semibold text-[#3f4b63]">Giọng đọc <span className="font-normal text-[#929bad]">(không bắt buộc)</span></span><Input value={voice} onChange={event => setVoice(event.target.value)} placeholder="Ví dụ: vi-VN-HoaiMyNeural" /></label>
        {error && <Alert type="error" showIcon title={error} />}
        <Button className="!h-12 !font-bold" type="primary" size="large" block icon={<PlayCircleOutlined />} onClick={() => void planVideo()}>Tạo kịch bản segments</Button>
      </div>
    </div>
  );
}
