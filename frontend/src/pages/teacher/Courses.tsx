import { ArrowLeftOutlined, BookOutlined, CheckCircleFilled, FilePptOutlined, PlusOutlined, QuestionCircleOutlined, RightOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { Input } from "antd";
import Head from "next/head";
import Link from "next/link";
import { useMemo, useRef, useState } from "react";
import TeacherCourseSidebar from "@/src/components/teacher/TeacherCourseSidebar";
import StudentLayout from "@/src/layouts/StudentLayout";
import type { CourseMaterial, CourseMaterialType, CourseOutlineItem, TeacherCourseSection } from "@/src/types/teacher";

const initialOutline: CourseOutlineItem[] = [
  { id: "introduction", title: "Giới thiệu chung về khóa học", children: [] },
  { id: "survey", title: "Khảo sát trước khóa học", children: [] },
  {
    id: "lesson-1",
    title: "Bài 1. Sức mạnh của GenAI",
    children: [
      { id: "lesson-1-1", title: "1.1. AI và xu hướng truyền thông", children: [] },
      { id: "lesson-1-2", title: "1.2. Ứng dụng AI trong công việc", children: [] },
    ],
  },
];

const materialOptions = [
  { type: "video" as const, title: "Video", description: "Tải lên hoặc tạo bài giảng video", icon: VideoCameraOutlined, colors: "from-[#7864f4] to-[#9c8cff]", shadow: "shadow-[#7864f42b]" },
  { type: "slide" as const, title: "Slide", description: "Tạo nội dung trình chiếu cho bài học", icon: FilePptOutlined, colors: "from-[#e868b5] to-[#f59ad0]", shadow: "shadow-[#e868b52b]" },
  { type: "quiz" as const, title: "Quiz", description: "Tạo câu hỏi và bài kiểm tra nhanh", icon: QuestionCircleOutlined, colors: "from-[#20bcd5] to-[#6edbe9]", shadow: "shadow-[#20bcd52b]" },
];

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

export default function TeacherCoursesPage() {
  const generatedId = useRef(0);
  const [sectionLabels, setSectionLabels] = useState({ home: "Trang chủ khóa học", live: "Phiên học trực tuyến", content: "Nội dung" });
  const [outline, setOutline] = useState<CourseOutlineItem[]>(initialOutline);
  const [selectedSection, setSelectedSection] = useState<TeacherCourseSection>("home");
  const [materials, setMaterials] = useState<Record<string, CourseMaterial[]>>({});

  const selectedOutline = useMemo(() => findOutlineItem(outline, selectedSection), [outline, selectedSection]);

  const renameSection = (section: "home" | "live" | "content", title: string) => {
    setSectionLabels(current => ({ ...current, [section]: title }));
  };

  const renameOutline = (id: string, title: string) => {
    setOutline(current => updateOutlineItem(current, id, item => ({ ...item, title })));
  };

  const addOutline = (parentId: string | null) => {
    generatedId.current += 1;
    const newItem: CourseOutlineItem = { id: `new-item-${generatedId.current}`, title: "Tiêu mục mới", children: [] };
    setOutline(current => parentId
      ? updateOutlineItem(current, parentId, item => ({ ...item, children: [...item.children, newItem] }))
      : [...current, newItem]);
    setSelectedSection(newItem.id);
  };

  const addMaterial = (type: CourseMaterialType, title: string) => {
    if (!selectedOutline) return;
    generatedId.current += 1;
    const newMaterial: CourseMaterial = { id: `${type}-${generatedId.current}`, type, title: `${title} mới` };
    setMaterials(current => ({ ...current, [selectedOutline.id]: [...(current[selectedOutline.id] ?? []), newMaterial] }));
  };

  const currentMaterials = selectedOutline ? materials[selectedOutline.id] ?? [] : [];
  const selectedOutlineHasChildren = Boolean(selectedOutline?.children.length);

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
          onRenameOutline={renameOutline}
          onAddOutline={addOutline}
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
                <div className="mb-7"><span className="text-xs font-bold tracking-wider text-[var(--purple)]">NỘI DUNG BÀI HỌC</span><h2 className="mt-2 text-2xl font-semibold text-[#28324a]">{selectedOutline.title}</h2><p className="mt-2 text-sm text-[#748099]">{selectedOutlineHasChildren ? "Chọn một tiêu mục con để tiếp tục chỉnh sửa." : "Chọn loại tài nguyên bạn muốn thêm vào tiêu mục này."}</p></div>

                {selectedOutlineHasChildren ? (
                  <div>
                    <div className="mb-4 flex items-center justify-between"><h3 className="m-0 text-base font-semibold text-[#354159]">Các tiêu mục con</h3><span className="rounded-full bg-[var(--lavender)] px-3 py-1 text-xs font-semibold text-[var(--purple)]">{selectedOutline.children.length} tiêu mục</span></div>
                    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                      {selectedOutline.children.map(child => <button className="group flex min-h-[112px] items-center gap-4 rounded-2xl border border-white bg-white/85 p-4 text-left shadow-[0_12px_35px_#5b4e8310] transition duration-300 hover:-translate-y-0.5 hover:border-[#d5c8ff]" type="button" key={child.id} onClick={() => setSelectedSection(child.id)}><span className="grid size-11 shrink-0 place-items-center rounded-xl bg-[var(--lavender)] text-lg text-[var(--purple)]"><BookOutlined /></span><span className="min-w-0 flex-1"><strong className="line-clamp-2 block text-sm leading-5 text-[#3f4b63]">{child.title}</strong><span className="mt-1 block text-xs text-[#8a94a7]">{child.children.length > 0 ? `${child.children.length} tiêu mục con` : "Có thể thêm tài nguyên"}</span></span><RightOutlined className="text-xs text-[#9c91bb] transition-transform group-hover:translate-x-1" /></button>)}
                    </div>
                  </div>
                ) : (
                  <>
                    <div className="grid gap-5 md:grid-cols-3">
                      {materialOptions.map(option => {
                        const Icon = option.icon;
                        return <button className="group rounded-3xl border border-white bg-white/85 p-5 text-left shadow-[0_14px_40px_#5b4e8310] transition duration-300 hover:-translate-y-1 hover:border-[#d9ceff] hover:shadow-[0_20px_45px_#7146ef1c]" type="button" key={option.type} onClick={() => addMaterial(option.type, option.title)}><span className={`grid size-12 place-items-center rounded-2xl bg-gradient-to-br ${option.colors} text-xl text-white shadow-lg ${option.shadow}`}><Icon /></span><strong className="mt-5 block text-base text-[#354159]">Tạo {option.title}</strong><span className="mt-2 block text-xs leading-5 text-[#7a859b]">{option.description}</span><span className="mt-4 flex items-center gap-1.5 text-xs font-bold text-[var(--purple)]"><PlusOutlined /> Thêm mới</span></button>;
                      })}
                    </div>
                    {currentMaterials.length > 0 && <div className="mt-8"><h3 className="mb-4 text-base font-semibold text-[#354159]">Tài nguyên trong tiêu mục</h3><div className="space-y-3">{currentMaterials.map(material => <div className="flex items-center gap-3 rounded-2xl border border-white bg-white/75 p-4" key={material.id}><span className="grid size-9 place-items-center rounded-xl bg-[var(--lavender)] text-[var(--purple)]">{material.type === "video" ? <VideoCameraOutlined /> : material.type === "slide" ? <FilePptOutlined /> : <QuestionCircleOutlined />}</span><span className="text-sm font-semibold text-[#4d5870]">{material.title}</span><span className="ml-auto rounded-full bg-[#eefbf6] px-3 py-1 text-[11px] font-semibold text-[#2a9d73]">Bản nháp</span></div>)}</div></div>}
                  </>
                )}
              </section>
            )}
          </div>
        </main>
      </StudentLayout>
    </>
  );
}
