import { ArrowLeftOutlined, BookOutlined, CheckCircleFilled, FilePptOutlined, FileTextOutlined, PlusOutlined, QuestionCircleOutlined, ReadOutlined, RightOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { Alert, Input, Modal } from "antd";
import Head from "next/head";
import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import { API_BASE_URL, useAuth } from "@/src/auth/AuthContext";
import SlideCreator from "@/src/components/teacher/SlideCreator";
import type { GeneratedSlide } from "@/src/components/teacher/SlideCreator";
import TeacherCourseSidebar from "@/src/components/teacher/TeacherCourseSidebar";
import VideoCreator from "@/src/components/teacher/VideoCreator";
import type { GeneratedVideo } from "@/src/components/teacher/VideoCreator";
import SectionQuizCreator from "@/src/components/teacher/SectionQuizCreator";
import StudentLayout from "@/src/layouts/StudentLayout";
import type { CourseMaterial, CourseOutlineItem, LessonResponse, LessonSectionResponse, QuizQuestionResponse, TeacherCourseSection } from "@/src/types/teacher";

const materialOptions = [
  { type: "video" as const, title: "Video", description: "Tải lên hoặc tạo bài giảng video", icon: VideoCameraOutlined, colors: "from-[#7864f4] to-[#9c8cff]", shadow: "shadow-[#7864f42b]" },
  { type: "slide" as const, title: "Slide", description: "Tạo nội dung trình chiếu cho bài học", icon: FilePptOutlined, colors: "from-[#e868b5] to-[#f59ad0]", shadow: "shadow-[#e868b52b]" },
  { type: "quiz" as const, title: "Quiz", description: "Tạo câu hỏi và bài kiểm tra nhanh", icon: QuestionCircleOutlined, colors: "from-[#20bcd5] to-[#6edbe9]", shadow: "shadow-[#20bcd52b]" },
];

const textMaterialOptions = [
  {
    type: "summary" as const,
    title: "Summary",
    description: "Tạo bản tóm tắt các nội dung chính giúp học sinh ôn tập nhanh bài học.",
    prompt: "Nhập phần tóm tắt các ý chính của bài học để học sinh dễ dàng ôn tập.",
    placeholder: "Ví dụ: Trong bài học này, học sinh sẽ nắm được...",
    icon: FileTextOutlined,
    colors: "from-[#8b6ff0] to-[#5bb9e8]",
  },
  {
    type: "reading" as const,
    title: "Bài đọc",
    description: "Soạn nội dung bài đọc chi tiết để học sinh nghiên cứu trong bài học.",
    prompt: "Nhập nội dung bài đọc mà học sinh sẽ xem trong tiêu mục này.",
    placeholder: "Nhập tiêu đề, nội dung và các ý chính của bài đọc...",
    icon: ReadOutlined,
    colors: "from-[#e48a55] to-[#f0bd62]",
  },
];

type TextMaterialType = typeof textMaterialOptions[number]["type"];

interface OutlineSetupDraft {
  title: string;
  summary: string;
  reading: string;
}

interface DeleteOutlineTarget {
  id: string;
  title: string;
  type: "lesson" | "section";
}

function findOutlineItem(items: CourseOutlineItem[], id: string): CourseOutlineItem | null {
  for (const item of items) {
    if (item.id === id) return item;
    const child = findOutlineItem(item.children, id);
    if (child) return child;
  }
  return null;
}

function updateOutlineItem(items: CourseOutlineItem[], id: string, update: (item: CourseOutlineItem) => CourseOutlineItem): CourseOutlineItem[] {
  return items.map(item => item.id === id ? update(item) : { ...item, children: updateOutlineItem(item.children, id, update) });
}

function removeOutlineItem(items: CourseOutlineItem[], id: string): CourseOutlineItem[] {
  return items
    .filter(item => item.id !== id)
    .map(item => ({ ...item, children: removeOutlineItem(item.children, id) }));
}

function collectOutlineIds(item: CourseOutlineItem): string[] {
  return [item.id, ...item.children.flatMap(collectOutlineIds)];
}

async function readApiError(response: Response, fallback: string) {
  try {
    const body = await response.json() as { error?: string; message?: string };
    return body.message ?? body.error ?? fallback;
  } catch {
    return fallback;
  }
}

function MaterialCard({ material }: { material: CourseMaterial }) {
  const icon = material.type === "summary" ? <FileTextOutlined />
    : material.type === "reading" ? <ReadOutlined />
      : material.type === "video" ? <VideoCameraOutlined />
        : material.type === "slide" ? <FilePptOutlined />
          : <QuestionCircleOutlined />;

  return (
    <article className="flex items-start gap-3 rounded-2xl border border-white bg-white/75 p-4" key={material.id}>
      <span className="grid size-9 shrink-0 place-items-center rounded-xl bg-[var(--lavender)] text-[var(--purple)]">{icon}</span>
      <div className="min-w-0 flex-1">
        <span className="block text-sm font-semibold text-[#4d5870]">{material.title}</span>
        {material.content && <p className="mb-0 mt-2 whitespace-pre-wrap text-xs leading-5 text-[#7a859b]">{material.content}</p>}
        {material.url && (
          <a className="mt-3 inline-flex items-center gap-2 rounded-lg bg-[var(--lavender)] px-3 py-2 text-xs font-semibold text-[var(--purple)] transition hover:bg-[#e4dcff]" href={material.url} target="_blank" rel="noreferrer">
            {material.type === "video" ? <VideoCameraOutlined /> : <FilePptOutlined />}
            {material.type === "video" ? "Mở video" : "Mở slide"}
          </a>
        )}
        {material.quiz && material.quiz.length > 0 && (
          <div className="mt-3 space-y-2">
            {material.quiz.map((question, index) => (
              <details className="rounded-xl border border-[#ece7fa] bg-white/80 px-3 py-2" key={question.id}>
                <summary className="cursor-pointer text-xs font-semibold leading-5 text-[#4d5870]">Câu {index + 1}: {question.question}</summary>
                {question.options && <p className="mb-0 mt-2 whitespace-pre-wrap text-xs leading-5 text-[#7a859b]">{question.options}</p>}
                <p className="mb-0 mt-2 text-xs font-semibold text-[#2a9d73]">Đáp án: {question.answer}</p>
              </details>
            ))}
          </div>
        )}
      </div>
      <span className={`shrink-0 rounded-full px-3 py-1 text-[11px] font-semibold ${material.status === "created" ? "bg-[#eefbf6] text-[#2a9d73]" : "bg-[#fff7e8] text-[#b57922]"}`}>
        {material.status === "created" ? "Đã tạo" : "Bản nháp"}
      </span>
    </article>
  );
}

export default function TeacherCoursesPage() {
  const { accessToken, isLoading: isAuthLoading } = useAuth();
  const generatedId = useRef(0);
  const [sectionLabels, setSectionLabels] = useState({ home: "Trang chủ khóa học", live: "Phiên học trực tuyến", content: "Nội dung" });
  const [outline, setOutline] = useState<CourseOutlineItem[]>([]);
  const [isOutlineLoading, setIsOutlineLoading] = useState(true);
  const [outlineError, setOutlineError] = useState("");
  const [selectedSection, setSelectedSection] = useState<TeacherCourseSection>("home");
  const [materials, setMaterials] = useState<Record<string, CourseMaterial[]>>({});
  const [setupEditorType, setSetupEditorType] = useState<TextMaterialType | null>(null);
  const [outlineSetupDrafts, setOutlineSetupDrafts] = useState<Record<string, OutlineSetupDraft>>({});
  const [sectionDraftParents, setSectionDraftParents] = useState<Record<string, string>>({});
  const [slideCreatorOutlineId, setSlideCreatorOutlineId] = useState<string | null>(null);
  const [videoCreatorSectionId, setVideoCreatorSectionId] = useState<string | null>(null);
  const [quizCreatorSectionId, setQuizCreatorSectionId] = useState<string | null>(null);
  const [isCreateLessonOpen, setIsCreateLessonOpen] = useState(false);
  const [lessonTitle, setLessonTitle] = useState("");
  const [isCreatingLesson, setIsCreatingLesson] = useState(false);
  const [lessonCreateError, setLessonCreateError] = useState("");
  const [isCreatingSection, setIsCreatingSection] = useState(false);
  const [sectionCreateError, setSectionCreateError] = useState("");
  const [deleteTarget, setDeleteTarget] = useState<DeleteOutlineTarget | null>(null);
  const [isDeletingOutline, setIsDeletingOutline] = useState(false);
  const [deleteOutlineError, setDeleteOutlineError] = useState("");

  useEffect(() => {
    if (isAuthLoading) return;
    if (!accessToken) return;

    const controller = new AbortController();
    const loadLessons = async () => {
      setIsOutlineLoading(true);
      setOutlineError("");
      try {
        const response = await fetch(`${API_BASE_URL}/lessons`, {
          headers: {
            "Accept": "*/*",
            "Authorization": `Bearer ${accessToken}`,
          },
          signal: controller.signal,
        });
        if (!response.ok) {
          throw new Error(response.status === 401
            ? "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            : "Không thể tải danh sách bài học.");
        }

        const lessons = await response.json() as LessonResponse[];
        const loadedMaterials: Record<string, CourseMaterial[]> = {};
        lessons.forEach(lesson => {
          (lesson.sections ?? []).forEach(section => {
            const sectionMaterials: CourseMaterial[] = [];
            if (section.summary?.trim()) {
              sectionMaterials.push({ id: `${section.id}-summary`, type: "summary", title: "Summary", content: section.summary, status: "created" });
            }
            if (section.content?.trim()) {
              sectionMaterials.push({ id: `${section.id}-content`, type: "reading", title: "Nội dung", content: section.content, status: "created" });
            }
            if (section.videoUrl || section.videoAssetId) {
              sectionMaterials.push({
                id: section.videoAssetId ?? `${section.id}-video`,
                type: "video",
                title: "Video bài giảng",
                url: section.videoUrl ?? undefined,
                content: section.videoUrl ? undefined : "Video đang được xử lý.",
                status: "created",
              });
            }
            if (section.slideUrl || section.slideAssetId) {
              sectionMaterials.push({
                id: section.slideAssetId ?? `${section.id}-slide`,
                type: "slide",
                title: "Slide bài giảng",
                url: section.slideUrl ?? undefined,
                content: section.slideUrl ? undefined : "Slide đang được xử lý.",
                status: "created",
              });
            }
            if (section.quiz && section.quiz.length > 0) {
              sectionMaterials.push({
                id: `${section.id}-quiz`,
                type: "quiz",
                title: `Quiz (${section.quiz.length} câu hỏi)`,
                quiz: section.quiz,
                status: "created",
              });
            }
            loadedMaterials[section.id] = sectionMaterials;
          });
        });
        setOutline(lessons.map(lesson => ({
          id: lesson.id,
          title: lesson.title,
          isSetupComplete: true,
          children: (lesson.sections ?? []).map(section => ({
            id: section.id,
            title: section.title,
            isSetupComplete: true,
            children: [],
          })),
        })));
        setMaterials(loadedMaterials);
      } catch (error) {
        if (error instanceof DOMException && error.name === "AbortError") return;
        setOutlineError(error instanceof Error ? error.message : "Không thể tải danh sách bài học.");
      } finally {
        if (!controller.signal.aborted) setIsOutlineLoading(false);
      }
    };

    void loadLessons();
    return () => controller.abort();
  }, [accessToken, isAuthLoading]);

  const resolvedOutlineError = !isAuthLoading && !accessToken
    ? "Không tìm thấy access token để tải bài học."
    : outlineError;

  const selectedOutline = useMemo(() => findOutlineItem(outline, selectedSection), [outline, selectedSection]);

  const renameSection = (section: "home" | "live" | "content", title: string) => {
    setSectionLabels(current => ({ ...current, [section]: title }));
  };

  const openCreateLesson = () => {
    setLessonTitle("");
    setLessonCreateError("");
    setIsCreateLessonOpen(true);
  };

  const createLesson = async () => {
    const title = lessonTitle.trim();
    if (!title) {
      setLessonCreateError("Vui lòng nhập title của lesson.");
      return;
    }
    if (!accessToken) {
      setLessonCreateError("Không tìm thấy access token.");
      return;
    }

    setIsCreatingLesson(true);
    setLessonCreateError("");
    try {
      const response = await fetch(`${API_BASE_URL}/lessons`, {
        method: "POST",
        headers: {
          "Accept": "*/*",
          "Authorization": `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ title }),
      });
      if (!response.ok) throw new Error(await readApiError(response, "Không thể tạo lesson."));

      const lesson = await response.json() as LessonResponse;
      setOutline(current => [...current, {
        id: lesson.id,
        title: lesson.title,
        isSetupComplete: true,
        children: [],
      }]);
      setSelectedSection(lesson.id);
      setIsCreateLessonOpen(false);
      setLessonTitle("");
    } catch (error) {
      setLessonCreateError(error instanceof Error ? error.message : "Không thể tạo lesson.");
    } finally {
      setIsCreatingLesson(false);
    }
  };

  const addSectionDraft = (parentId: string) => {
    generatedId.current += 1;
    const newItem: CourseOutlineItem = { id: `new-section-${generatedId.current}`, title: "Section mới", children: [], isSetupComplete: false };
    setOutline(current => updateOutlineItem(current, parentId, item => ({ ...item, children: [...item.children, newItem] })));
    setOutlineSetupDrafts(current => ({
      ...current,
      [newItem.id]: { title: newItem.title, summary: "", reading: "" },
    }));
    setSectionDraftParents(current => ({ ...current, [newItem.id]: parentId }));
    setSectionCreateError("");
    setSetupEditorType(null);
    setSelectedSection(newItem.id);
  };

  const openDeleteOutline = (item: CourseOutlineItem, type: "lesson" | "section") => {
    setDeleteOutlineError("");
    setDeleteTarget({ id: item.id, title: item.title, type });
  };

  const deleteOutline = async () => {
    if (!deleteTarget) return;
    const targetItem = findOutlineItem(outline, deleteTarget.id);
    const deletedIds = targetItem ? collectOutlineIds(targetItem) : [deleteTarget.id];
    const isLocalDraft = deleteTarget.type === "section" && deleteTarget.id.startsWith("new-section-");

    if (!isLocalDraft && !accessToken) {
      setDeleteOutlineError("Không tìm thấy access token.");
      return;
    }

    setIsDeletingOutline(true);
    setDeleteOutlineError("");
    try {
      if (!isLocalDraft) {
        const path = deleteTarget.type === "lesson"
          ? `/lessons/${deleteTarget.id}`
          : `/sections/${deleteTarget.id}`;
        const response = await fetch(`${API_BASE_URL}${path}`, {
          method: "DELETE",
          headers: {
            "Accept": "*/*",
            "Authorization": `Bearer ${accessToken}`,
          },
        });
        if (!response.ok) throw new Error(await readApiError(response, `Không thể xóa ${deleteTarget.type}.`));
      }

      setOutline(current => removeOutlineItem(current, deleteTarget.id));
      setMaterials(current => {
        const next = { ...current };
        deletedIds.forEach(id => delete next[id]);
        return next;
      });
      setOutlineSetupDrafts(current => {
        const next = { ...current };
        deletedIds.forEach(id => delete next[id]);
        return next;
      });
      setSectionDraftParents(current => {
        const next = { ...current };
        deletedIds.forEach(id => delete next[id]);
        return next;
      });
      if (deletedIds.includes(selectedSection)) setSelectedSection("content");
      setDeleteTarget(null);
    } catch (error) {
      setDeleteOutlineError(error instanceof Error ? error.message : `Không thể xóa ${deleteTarget.type}.`);
    } finally {
      setIsDeletingOutline(false);
    }
  };

  const updateOutlineSetupDraft = (id: string, field: keyof OutlineSetupDraft, value: string) => {
    setOutlineSetupDrafts(current => ({
      ...current,
      [id]: { ...current[id], [field]: value },
    }));
    if (field === "title") {
      setOutline(current => updateOutlineItem(current, id, item => ({ ...item, title: value })));
    }
  };

  const completeOutlineSetup = async () => {
    if (!selectedOutline) return;
    const draft = outlineSetupDrafts[selectedOutline.id];
    const parentLessonId = sectionDraftParents[selectedOutline.id];
    const title = draft?.title.trim();
    const summary = draft?.summary.trim();
    const reading = draft?.reading.trim();
    if (!title || !summary || !reading || !parentLessonId) return;
    if (!accessToken) {
      setSectionCreateError("Không tìm thấy access token.");
      return;
    }

    setIsCreatingSection(true);
    setSectionCreateError("");
    try {
      const response = await fetch(`${API_BASE_URL}/lessons/${parentLessonId}/sections`, {
        method: "POST",
        headers: {
          "Accept": "*/*",
          "Authorization": `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ title, summary, content: reading }),
      });
      if (!response.ok) throw new Error(await readApiError(response, "Không thể tạo section."));

      const section = await response.json() as LessonSectionResponse;

      generatedId.current += 1;
      const summaryMaterial: CourseMaterial = { id: `summary-${generatedId.current}`, type: "summary", title: "Summary", content: summary, status: "created" };
      generatedId.current += 1;
      const readingMaterial: CourseMaterial = { id: `reading-${generatedId.current}`, type: "reading", title: "Nội dung", content: reading, status: "created" };

      setOutline(current => updateOutlineItem(current, selectedOutline.id, item => ({ ...item, id: section.id, title: section.title, isSetupComplete: true })));
      setMaterials(current => ({ ...current, [section.id]: [summaryMaterial, readingMaterial] }));
      setOutlineSetupDrafts(current => {
        const next = { ...current };
        delete next[selectedOutline.id];
        return next;
      });
      setSectionDraftParents(current => {
        const next = { ...current };
        delete next[selectedOutline.id];
        return next;
      });
      setSetupEditorType(null);
      setSelectedSection(section.id);
    } catch (error) {
      setSectionCreateError(error instanceof Error ? error.message : "Không thể tạo section.");
    } finally {
      setIsCreatingSection(false);
    }
  };

  const saveGeneratedVideo = (sectionId: string, video: GeneratedVideo) => {
    if (!video.url) return;
    const videoMaterial: CourseMaterial = {
      id: video.id,
      type: "video",
      title: "Video bài giảng",
      url: video.url,
      status: "created",
    };
    setMaterials(current => ({
      ...current,
      [sectionId]: [...(current[sectionId] ?? []).filter(material => material.type !== "video"), videoMaterial],
    }));
  };

  const saveGeneratedSlide = (sectionId: string, slide: GeneratedSlide) => {
    if (!slide.url) return;
    const slideMaterial: CourseMaterial = {
      id: slide.id,
      type: "slide",
      title: "Slide bài giảng",
      url: slide.url,
      status: "created",
    };
    setMaterials(current => ({
      ...current,
      [sectionId]: [...(current[sectionId] ?? []).filter(material => material.type !== "slide"), slideMaterial],
    }));
  };

  const saveSectionQuiz = (sectionId: string, questions: QuizQuestionResponse[]) => {
    setMaterials(current => {
      const materialsWithoutQuiz = (current[sectionId] ?? []).filter(material => material.type !== "quiz");
      if (questions.length === 0) return { ...current, [sectionId]: materialsWithoutQuiz };

      const quizMaterial: CourseMaterial = {
        id: `${sectionId}-quiz`,
        type: "quiz",
        title: `Quiz (${questions.length} câu hỏi)`,
        quiz: questions,
        status: "created",
      };
      return { ...current, [sectionId]: [...materialsWithoutQuiz, quizMaterial] };
    });
  };

  const toggleSetupEditor = (type: TextMaterialType) => {
    setSetupEditorType(current => current === type ? null : type);
  };

  const currentMaterials = selectedOutline ? materials[selectedOutline.id] ?? [] : [];
  const selectedOutlineHasChildren = Boolean(selectedOutline?.children.length);
  const selectedSetupDraft = selectedOutline ? outlineSetupDrafts[selectedOutline.id] : undefined;
  const isSelectedSetupValid = Boolean(selectedSetupDraft?.title.trim() && selectedSetupDraft.summary.trim() && selectedSetupDraft.reading.trim());

  return (
    <>
      <Head><title>EduOne</title></Head>
      <StudentLayout homeHref="/teacher/Dashboard" className="learning-frame">
        <TeacherCourseSidebar
          sectionLabels={sectionLabels}
          outline={outline}
          selectedSection={selectedSection}
          onSelect={setSelectedSection}
          onRenameSection={renameSection}
          onAddLesson={openCreateLesson}
          onAddSection={addSectionDraft}
          onDeleteOutline={openDeleteOutline}
          isOutlineLoading={isAuthLoading || (Boolean(accessToken) && isOutlineLoading)}
          outlineError={resolvedOutlineError}
        />
        <main className="overview-panel !p-0">
          <div className="sticky top-0 z-10 flex min-h-[72px] items-center justify-between border-b border-white/80 bg-white/70 px-7 backdrop-blur-xl">
            <div className="flex items-center gap-3">
              <Link className="grid size-10 place-items-center rounded-xl border border-[#e2ddf0] bg-white text-[#59657c] transition hover:border-[#cbbcff] hover:text-[var(--purple)]" href="/teacher/Dashboard" aria-label="Quay lại dashboard"><ArrowLeftOutlined /></Link>
              <div><p className="m-0 text-xs font-semibold text-[var(--purple)]">TRÌNH BIÊN TẬP KHÓA HỌC</p><h1 className="m-0 mt-1 text-lg font-semibold text-[#28324a]">Nhà báo 4.0</h1></div>
            </div>
            <span className="flex items-center gap-2 rounded-full bg-[#effcf7] px-3 py-1.5 text-xs font-semibold text-[#2a9d73]"><CheckCircleFilled /> Đã lưu bản nháp</span>
          </div>

          <div className="p-7 max-[760px]:p-4">
            {selectedSection === "home" && (
              <section className="mx-auto max-w-4xl">
                <div className="mb-7"><span className="text-xs font-bold tracking-wider text-[var(--purple)]">{sectionLabels.home.toUpperCase()}</span><h2 className="mt-2 text-2xl font-semibold text-[#28324a]">Chỉnh sửa trang giới thiệu khóa học</h2><p className="mt-2 text-sm text-[#748099]">Thông tin này sẽ xuất hiện ở trang tổng quan mà học sinh nhìn thấy.</p></div>
                <div className="space-y-5 rounded-3xl border border-white bg-white/80 p-6 shadow-[0_16px_45px_#5b4e8310]">
                  <label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Tên khóa học</span><Input size="large" defaultValue="Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI" /></label>
                  <label className="block"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Mô tả khóa học</span><Input.TextArea rows={5} defaultValue="Ứng dụng AI để phân tích đa phương tiện, tối ưu sản xuất nội dung và kiểm chứng thông tin." /></label>
                  <div className="grid gap-4 sm:grid-cols-2"><label><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Thời lượng</span><Input size="large" defaultValue="4 tuần" /></label><label><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Số bài học</span><Input size="large" defaultValue="5 bài học" /></label></div>
                </div>
              </section>
            )}

            {selectedSection === "live" && (
              <section className="mx-auto max-w-4xl">
                <div className="mb-7"><span className="text-xs font-bold tracking-wider text-[var(--purple)]">{sectionLabels.live.toUpperCase()}</span><h2 className="mt-2 text-2xl font-semibold text-[#28324a]">Thiết lập phiên học trực tuyến</h2><p className="mt-2 text-sm text-[#748099]">Cấu hình đường dẫn và lịch Office Hours cho học sinh.</p></div>
                <div className="grid gap-5 rounded-3xl border border-white bg-white/80 p-6 shadow-[0_16px_45px_#5b4e8310] sm:grid-cols-2">
                  <label className="sm:col-span-2"><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Đường dẫn phòng học</span><Input size="large" placeholder="https://meet.google.com/..." /></label>
                  <label><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Ngày tổ chức</span><Input size="large" type="date" /></label>
                  <label><span className="mb-2 block text-sm font-semibold text-[#4d5870]">Thời gian</span><Input size="large" type="time" /></label>
                </div>
              </section>
            )}

            {selectedSection === "content" && (
              <div className="grid min-h-[520px] place-items-center text-center"><div><BookOutlined className="text-5xl text-[#bbaee4]" /><h2 className="mt-5 text-xl font-semibold text-[#354159]">Chọn hoặc tạo một tiêu mục</h2><p className="mt-2 max-w-md text-sm leading-6 text-[#7a859b]">Nhấn dấu cộng bên cạnh “{sectionLabels.content}” để tạo tiêu mục mới, hoặc chọn một tiêu mục trong cây bên trái.</p></div></div>
            )}

            {selectedOutline && (
              <section className="mx-auto max-w-5xl">
                <div className="mb-7"><span className="text-xs font-bold tracking-wider text-[var(--purple)]">NỘI DUNG BÀI HỌC</span><h2 className="mt-2 text-2xl font-semibold text-[#28324a]">{selectedOutline.title || "Tiêu mục chưa đặt tên"}</h2><p className="mt-2 text-sm text-[#748099]">{selectedOutline.isSetupComplete === false ? "Hoàn thành thông tin bắt buộc trước khi sử dụng các công cụ sáng tạo." : selectedOutlineHasChildren ? "Chọn một tiêu mục con để tiếp tục chỉnh sửa." : "Chọn loại tài nguyên bạn muốn thêm vào tiêu mục này."}</p></div>

                {selectedOutline.isSetupComplete === false && selectedSetupDraft ? (
                  <div className="overflow-hidden rounded-3xl border border-[#ddd3ff] bg-white/90 shadow-[0_18px_50px_#5b4e8315]">
                    <div className="border-b border-[#ebe6fa] bg-gradient-to-r from-[#f3efff] via-white to-[#eef9ff] px-6 py-5">
                      <div className="flex flex-wrap items-center justify-between gap-4">
                        <div><span className="text-[11px] font-bold tracking-[0.16em] text-[var(--purple)]">THIẾT LẬP TIÊU MỤC MỚI</span><h3 className="mb-0 mt-1.5 text-xl font-semibold text-[#354159]">Chuẩn bị nội dung nền tảng</h3></div>
                        <div className="flex items-center gap-2 text-[11px] font-semibold text-[#68748d]"><span className="rounded-full bg-white px-3 py-1.5 shadow-sm">1. Tên</span><RightOutlined className="text-[9px] text-[#aaa0c3]" /><span className="rounded-full bg-white px-3 py-1.5 shadow-sm">2. Summary</span><RightOutlined className="text-[9px] text-[#aaa0c3]" /><span className="rounded-full bg-white px-3 py-1.5 shadow-sm">3. Bài đọc</span></div>
                      </div>
                    </div>
                    <div className="p-6">
                      <label className="block">
                        <span className="mb-2 block text-sm font-semibold text-[#3f4b63]">Tên tiêu mục <span className="text-[#e4588b]">*</span></span>
                        <Input size="large" value={selectedSetupDraft.title} onChange={event => updateOutlineSetupDraft(selectedOutline.id, "title", event.target.value)} placeholder="Nhập tên tiêu mục" maxLength={150} showCount />
                      </label>
                      <div className="mt-6 space-y-5">
                        {textMaterialOptions.map(option => {
                          const Icon = option.icon;
                          const isEditorOpen = setupEditorType === option.type;
                          const content = selectedSetupDraft[option.type];
                          const hasContent = Boolean(content.trim());
                          return (
                            <div key={option.type}>
                              <button
                                className="group flex w-full items-center gap-5 rounded-3xl border border-[#ddd3ff] bg-gradient-to-r from-[#f4f0ff] via-white to-[#eef9ff] p-5 text-left shadow-[0_14px_40px_#5b4e8312] transition duration-300 hover:-translate-y-1 hover:border-[#c7b6ff] hover:shadow-[0_20px_45px_#7146ef20] max-[520px]:items-start"
                                type="button"
                                onClick={() => toggleSetupEditor(option.type)}
                                aria-expanded={isEditorOpen}
                              >
                                <span className={`grid size-14 shrink-0 place-items-center rounded-2xl bg-gradient-to-br ${option.colors} text-2xl text-white shadow-lg shadow-[#7864f42b]`}><Icon /></span>
                                <span className="min-w-0 flex-1">
                                  <strong className="block text-lg text-[#354159]">Tạo {option.title} <span className="text-[#e4588b]">*</span></strong>
                                  <span className="mt-1.5 block text-sm leading-6 text-[#6f7b93]">{option.description}</span>
                                </span>
                                <span className={`flex shrink-0 items-center gap-1.5 rounded-full px-4 py-2 text-xs font-bold shadow-sm max-[520px]:hidden ${hasContent ? "bg-[#eefbf6] text-[#2a9d73]" : "bg-white text-[var(--purple)]"}`}>{hasContent ? <><CheckCircleFilled /> Đã nhập</> : <><PlusOutlined /> Nhập nội dung</>}</span>
                              </button>
                              {isEditorOpen && (
                                <div className="mt-3 rounded-3xl border border-[#ddd3ff] bg-white p-5 shadow-[0_14px_40px_#5b4e8310]">
                                  <label htmlFor={`setup-${option.type}-content`} className="mb-2 block text-sm font-semibold text-[#354159]">Nội dung {option.title}</label>
                                  <p className="mb-4 mt-0 text-xs leading-5 text-[#7a859b]">{option.prompt}</p>
                                  <Input.TextArea
                                    id={`setup-${option.type}-content`}
                                    value={content}
                                    onChange={event => updateOutlineSetupDraft(selectedOutline.id, option.type, event.target.value)}
                                    placeholder={option.placeholder}
                                    autoSize={{ minRows: option.type === "summary" ? 5 : 7, maxRows: option.type === "summary" ? 10 : 14 }}
                                    maxLength={option.type === "summary" ? 5000 : 10000}
                                    showCount
                                    autoFocus
                                  />
                                  <div className="mt-5 flex justify-end">
                                    <button className="rounded-xl bg-[var(--purple)] px-5 py-2.5 text-sm font-semibold text-white shadow-md shadow-[#7146ef2b] transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-45 disabled:hover:translate-y-0" type="button" onClick={() => setSetupEditorType(null)} disabled={!hasContent}>Xong {option.title}</button>
                                  </div>
                                </div>
                              )}
                            </div>
                          );
                        })}
                      </div>
                      {sectionCreateError && <Alert className="mt-5" type="error" showIcon title={sectionCreateError} />}
                      <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-[#efecf7] pt-5">
                        <span className="text-xs text-[#8791a5]">Cần hoàn thành đủ ba trường có dấu <span className="font-bold text-[#e4588b]">*</span></span>
                        <button className="flex items-center gap-2 rounded-xl bg-[var(--purple)] px-5 py-3 text-sm font-semibold text-white shadow-lg shadow-[#7146ef2b] transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-45 disabled:hover:translate-y-0" type="button" onClick={() => void completeOutlineSetup()} disabled={!isSelectedSetupValid || isCreatingSection}>{isCreatingSection ? "Đang tạo section..." : "Hoàn tất và mở công cụ"} {!isCreatingSection && <RightOutlined className="text-xs" />}</button>
                      </div>
                    </div>
                  </div>
                ) : quizCreatorSectionId === selectedOutline.id ? (
                  <SectionQuizCreator
                    sectionId={selectedOutline.id}
                    sectionTitle={selectedOutline.title}
                    accessToken={accessToken ?? ""}
                    onBack={() => setQuizCreatorSectionId(null)}
                    onChanged={questions => saveSectionQuiz(selectedOutline.id, questions)}
                  />
                ) : videoCreatorSectionId === selectedOutline.id ? (
                  <VideoCreator
                    sectionId={selectedOutline.id}
                    accessToken={accessToken ?? ""}
                    onBack={() => setVideoCreatorSectionId(null)}
                    onCompleted={video => saveGeneratedVideo(selectedOutline.id, video)}
                  />
                ) : slideCreatorOutlineId === selectedOutline.id ? (
                  <SlideCreator
                    sectionId={selectedOutline.id}
                    sectionTitle={selectedOutline.title}
                    accessToken={accessToken ?? ""}
                    onBack={() => setSlideCreatorOutlineId(null)}
                    onCompleted={slide => saveGeneratedSlide(selectedOutline.id, slide)}
                  />
                ) : selectedOutlineHasChildren ? (
                  <div>
                    <div className="mb-4 flex items-center justify-between"><h3 className="m-0 text-base font-semibold text-[#354159]">Các tiêu mục con</h3><span className="rounded-full bg-[var(--lavender)] px-3 py-1 text-xs font-semibold text-[var(--purple)]">{selectedOutline.children.length} tiêu mục</span></div>
                    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                      {selectedOutline.children.map(child => <button className="group flex min-h-[112px] items-center gap-4 rounded-2xl border border-white bg-white/85 p-4 text-left shadow-[0_12px_35px_#5b4e8310] transition duration-300 hover:-translate-y-0.5 hover:border-[#d5c8ff]" type="button" key={child.id} onClick={() => setSelectedSection(child.id)}><span className="grid size-11 shrink-0 place-items-center rounded-xl bg-[var(--lavender)] text-lg text-[var(--purple)]"><BookOutlined /></span><span className="min-w-0 flex-1"><strong className="line-clamp-2 block text-sm leading-5 text-[#3f4b63]">{child.title}</strong><span className="mt-1 block text-xs text-[#8a94a7]">{child.children.length > 0 ? `${child.children.length} tiêu mục con` : "Có thể thêm tài nguyên"}</span></span><RightOutlined className="text-xs text-[#9c91bb] transition-transform group-hover:translate-x-1" /></button>)}
                    </div>
                  </div>
                ) : (
                  <>
                    <div className="mb-4 flex items-end justify-between gap-4">
                      <div>
                        <span className="text-[11px] font-bold tracking-[0.18em] text-[var(--purple)]">CÔNG CỤ SÁNG TẠO NỔI BẬT</span>
                        <h3 className="mb-0 mt-1.5 text-lg font-semibold text-[#354159]">Biến nội dung thành trải nghiệm học tập</h3>
                      </div>
                      <span className="hidden text-xs text-[#8791a5] sm:block">Chọn một công cụ để bắt đầu</span>
                    </div>
                    <div className="featured-material-grid grid gap-5 md:grid-cols-3">
                      {materialOptions.map(option => {
                        const Icon = option.icon;
                        return (
                          <button className={`featured-material-card featured-material-${option.type} group relative overflow-hidden rounded-3xl border border-white bg-white/90 p-5 text-left`} type="button" key={option.type} onClick={() => {
                            if (option.type === "video") setVideoCreatorSectionId(selectedOutline.id);
                            else if (option.type === "slide") setSlideCreatorOutlineId(selectedOutline.id);
                            else setQuizCreatorSectionId(selectedOutline.id);
                          }}>
                            <span className="featured-material-shine" aria-hidden="true" />
                            <span className="featured-material-badge"><span aria-hidden="true" /> Nổi bật</span>
                            <span className={`featured-material-icon grid size-12 place-items-center rounded-2xl bg-gradient-to-br ${option.colors} text-xl text-white shadow-lg ${option.shadow}`}><Icon /></span>
                            <strong className="relative mt-5 block text-base text-[#354159]">Tạo {option.title}</strong>
                            <span className="relative mt-2 block text-xs leading-5 text-[#7a859b]">{option.description}</span>
                            <span className="featured-material-action relative mt-4 flex items-center gap-1.5 text-xs font-bold text-[var(--purple)]"><PlusOutlined /> Khám phá ngay</span>
                          </button>
                        );
                      })}
                    </div>
                    {currentMaterials.length > 0 && <div className="mt-8"><h3 className="mb-4 text-base font-semibold text-[#354159]">Tài nguyên trong tiêu mục</h3><div className="space-y-3">{currentMaterials.map(material => <MaterialCard material={material} key={material.id} />)}</div></div>}
                  </>
                )}
              </section>
            )}
          </div>
        </main>
      </StudentLayout>
      <Modal
        title="Tạo lesson mới"
        open={isCreateLessonOpen}
        okText="Tạo lesson"
        cancelText="Hủy"
        confirmLoading={isCreatingLesson}
        okButtonProps={{ disabled: !lessonTitle.trim() }}
        onOk={() => void createLesson()}
        onCancel={() => {
          if (isCreatingLesson) return;
          setIsCreateLessonOpen(false);
          setLessonCreateError("");
        }}
      >
        <div className="space-y-4 py-3">
          <label className="block">
            <span className="mb-2 block text-sm font-semibold text-[#47536b]">Title lesson</span>
            <Input size="large" value={lessonTitle} onChange={event => setLessonTitle(event.target.value)} placeholder="Nhập title của lesson" maxLength={150} showCount autoFocus onPressEnter={() => void createLesson()} />
          </label>
          {lessonCreateError && <Alert type="error" showIcon title={lessonCreateError} />}
        </div>
      </Modal>
      <Modal
        title={`Xóa ${deleteTarget?.type === "lesson" ? "lesson" : "section"}`}
        open={Boolean(deleteTarget)}
        okText="Xóa"
        cancelText="Hủy"
        confirmLoading={isDeletingOutline}
        okButtonProps={{ danger: true }}
        onOk={() => void deleteOutline()}
        onCancel={() => {
          if (isDeletingOutline) return;
          setDeleteTarget(null);
          setDeleteOutlineError("");
        }}
      >
        <div className="space-y-4 py-2">
          <p className="m-0 text-sm leading-6 text-[#5f6b82]">
            Bạn có chắc muốn xóa <strong className="text-[#354159]">{deleteTarget?.title}</strong>?
            {deleteTarget?.type === "lesson" && " Tất cả section thuộc lesson này cũng sẽ bị xóa."}
          </p>
          {deleteOutlineError && <Alert type="error" showIcon title={deleteOutlineError} />}
        </div>
      </Modal>
    </>
  );
}
