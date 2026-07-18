import { BookOutlined, ClockCircleOutlined, DeleteOutlined, FileTextOutlined, HomeOutlined, PlusOutlined, RightOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { useState } from "react";
import CourseArtwork from "@/src/components/student/CourseArtwork";
import type { CourseOutlineItem, TeacherCourseSection } from "@/src/types/teacher";

interface TeacherCourseSidebarProps {
  sectionLabels: { home: string; live: string; content: string };
  outline: CourseOutlineItem[];
  selectedSection: TeacherCourseSection;
  onSelect: (section: TeacherCourseSection) => void;
  onRenameSection: (section: "home" | "live" | "content", title: string) => void;
  onAddLesson: () => void;
  onAddSection: (lessonId: string) => void;
  onDeleteOutline: (item: CourseOutlineItem, type: "lesson" | "section") => void;
  isOutlineLoading?: boolean;
  outlineError?: string;
}

interface OutlineTreeProps {
  items: CourseOutlineItem[];
  selectedSection: TeacherCourseSection;
  collapsedIds: Set<string>;
  level?: number;
  onSelect: (id: string) => void;
  onToggle: (id: string) => void;
  onAdd: (parentId: string) => void;
  onDelete: (item: CourseOutlineItem, type: "lesson" | "section") => void;
}

function OutlineTree({ items, selectedSection, collapsedIds, level = 0, onSelect, onToggle, onAdd, onDelete }: OutlineTreeProps) {
  return items.map(item => {
    const hasChildren = item.children.length > 0;
    const isCollapsed = collapsedIds.has(item.id);
    const isSelected = selectedSection === item.id;
    const isLesson = level === 0;
    return (
      <div className="relative" key={item.id}>
        <div
          className={`group flex min-h-11 items-center gap-2 rounded-xl border px-2 transition-all duration-200 ${isSelected ? "border-[#b9a5f1] bg-gradient-to-r from-[#eee9ff] to-[#f8f6ff] shadow-[0_7px_18px_#7146ef14]" : isLesson ? "border-[#e6e1f1] bg-white/80 hover:border-[#d3c7ee] hover:bg-white hover:shadow-[0_6px_16px_#5b4e830d]" : "border-transparent hover:border-[#e8e2f5] hover:bg-white/75"}`}
        >
          {hasChildren ? (
            <button className="grid size-7 shrink-0 place-items-center rounded-lg border-0 bg-transparent text-[#8b78bd] transition hover:bg-white hover:text-[var(--purple)]" type="button" onClick={() => onToggle(item.id)} aria-label={`${isCollapsed ? "Mở" : "Thu gọn"} ${item.title}`} aria-expanded={!isCollapsed}>
              <RightOutlined className={`text-[10px] transition-transform ${isCollapsed ? "" : "rotate-90"}`} />
            </button>
          ) : <span className="block w-1 shrink-0" aria-hidden="true" />}
          <span className={`grid size-8 shrink-0 place-items-center rounded-[10px] text-sm ${isLesson ? "bg-gradient-to-br from-[#795be2] to-[#a58cf2] text-white shadow-[0_4px_10px_#7146ef25]" : isSelected ? "bg-white text-[var(--purple)] shadow-sm" : "bg-[#f1eef8] text-[#8c7eaa]"}`} aria-hidden="true">{isLesson ? <BookOutlined /> : <FileTextOutlined />}</span>
          <button className="min-w-0 flex-1 border-0 bg-transparent py-2 text-left" type="button" onClick={() => onSelect(item.id)} title={item.title}>
            <strong className={`block truncate text-[12px] leading-[17px] ${isSelected ? "text-[#5f42c6]" : "text-[#4b576d]"}`}>{item.title || "Tiêu mục chưa đặt tên"}</strong>
            <span className="mt-0.5 block truncate text-[9px] leading-3 text-[#99a1b1]">{isLesson ? `${item.children.length} tiêu mục` : item.isSetupComplete === false ? "Chưa hoàn tất thiết lập" : "Nội dung bài học"}</span>
          </button>
          <div className={`flex shrink-0 items-center gap-0.5 transition-opacity max-[760px]:opacity-100 ${isSelected ? "opacity-100" : "opacity-0 group-hover:opacity-100 group-focus-within:opacity-100"}`}>
            {isLesson && <button className="grid size-7 place-items-center rounded-lg border-0 bg-white text-[var(--purple)] shadow-sm transition hover:-translate-y-0.5 hover:bg-[#f0ebff]" type="button" onClick={() => onAdd(item.id)} aria-label={`Thêm tiêu mục vào ${item.title}`} title="Thêm tiêu mục"><PlusOutlined className="text-[11px]" /></button>}
            <button className="grid size-7 place-items-center rounded-lg border-0 bg-transparent text-[#d85b75] transition hover:bg-[#fff0f3]" type="button" onClick={() => onDelete(item, isLesson ? "lesson" : "section")} aria-label={`Xóa ${isLesson ? "bài học" : "tiêu mục"} ${item.title}`} title="Xóa"><DeleteOutlined className="text-[11px]" /></button>
          </div>
        </div>
        {hasChildren && !isCollapsed && <div className="relative ml-[21px] space-y-1 border-l border-[#e2daf2] py-1 pl-2 before:absolute before:-left-px before:top-0 before:h-3 before:w-px before:bg-[#fbfbff]"><OutlineTree items={item.children} selectedSection={selectedSection} collapsedIds={collapsedIds} level={level + 1} onSelect={onSelect} onToggle={onToggle} onAdd={onAdd} onDelete={onDelete} /></div>}
      </div>
    );
  });
}

export default function TeacherCourseSidebar({ sectionLabels, outline, selectedSection, onSelect, onRenameSection, onAddLesson, onAddSection, onDeleteOutline, isOutlineLoading = false, outlineError }: TeacherCourseSidebarProps) {
  const [isContentOpen, setIsContentOpen] = useState(true);
  const [collapsedIds, setCollapsedIds] = useState<Set<string>>(() => new Set());

  const toggleOutline = (id: string) => {
    setCollapsedIds(current => {
      const next = new Set(current);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const sectionInput = (section: "home" | "live", icon: React.ReactNode) => (
    <div className={`flex items-center gap-2 rounded-xl px-2 transition ${selectedSection === section ? "bg-[var(--lavender)] text-[var(--purple)]" : "text-[#4d5870] hover:bg-[#f5f2ff]"}`}>
      <button className="grid size-9 shrink-0 place-items-center border-0 bg-transparent text-current" type="button" onClick={() => onSelect(section)} aria-label={`Chọn ${sectionLabels[section]}`}>{icon}</button>
      <input className="min-w-0 flex-1 border-0 bg-transparent py-3 text-[15px] font-normal text-current outline-none" value={sectionLabels[section]} onFocus={() => onSelect(section)} onChange={event => onRenameSection(section, event.target.value)} aria-label={`Tên mục ${sectionLabels[section]}`} />
    </div>
  );

  return (
    <aside className="teacher-course-sidebar h-screen overflow-y-auto border-r border-[#e3e5ef] bg-[#fbfbff] px-4 py-5 [scrollbar-width:thin] max-[760px]:h-auto max-[760px]:max-h-[48vh]">
      <div className="h-[112px] overflow-hidden rounded-t-xl border border-[#ececf7]"><CourseArtwork kind="news" compact /></div>
      <div className="flex h-11 items-center justify-between rounded-b-xl bg-gradient-to-r from-[#a98acc] to-[#9276d2] px-3 text-white"><span className="flex items-center gap-1.5 text-[11px]"><ClockCircleOutlined /> Bản nháp</span><strong className="text-sm">Đang chỉnh sửa</strong></div>
      <nav className="mt-5 space-y-1.5" aria-label="Cấu trúc khóa học">
        {sectionInput("home", <HomeOutlined />)}
        {sectionInput("live", <VideoCameraOutlined />)}
        <div className={`overflow-hidden rounded-2xl border transition ${selectedSection === "content" ? "border-[#cdbff2] bg-gradient-to-r from-[#f0ecff] to-[#f9f7ff] shadow-[0_7px_20px_#7146ef12]" : "border-[#e7e2f0] bg-white/75 hover:border-[#d8cdef]"}`}>
          <div className="flex items-center gap-2 px-2 py-1">
            <button className={`grid size-9 shrink-0 place-items-center rounded-xl border-0 transition ${selectedSection === "content" ? "bg-[var(--purple)] text-white shadow-[0_5px_12px_#7146ef28]" : "bg-[#f1eef8] text-[#6d617f]"}`} type="button" onClick={() => onSelect("content")} aria-label={`Chọn ${sectionLabels.content}`}><BookOutlined /></button>
            <div className="min-w-0 flex-1"><input className="block w-full border-0 bg-transparent pt-2 text-[14px] font-semibold text-[#465269] outline-none" value={sectionLabels.content} onFocus={() => onSelect("content")} onChange={event => onRenameSection("content", event.target.value)} aria-label="Tên mục nội dung" /><span className="block pb-2 text-[9px] text-[#969eae]">{outline.length} bài học</span></div>
            <button className="grid size-8 place-items-center rounded-[10px] border-0 bg-white text-[var(--purple)] shadow-[0_4px_12px_#5b4e8314] transition hover:-translate-y-0.5 hover:bg-[#eee9ff]" type="button" onClick={() => { setIsContentOpen(true); onAddLesson(); }} aria-label="Thêm bài học" title="Thêm bài học"><PlusOutlined /></button>
            <button className="grid size-8 shrink-0 place-items-center rounded-lg border-0 bg-transparent text-[#7b8599] transition hover:bg-white" type="button" onClick={() => setIsContentOpen(current => !current)} aria-label={`${isContentOpen ? "Thu gọn" : "Mở"} ${sectionLabels.content}`} aria-expanded={isContentOpen}>
              <RightOutlined className={`text-xs transition-transform ${isContentOpen ? "rotate-90" : ""}`} aria-hidden="true" />
            </button>
          </div>
        </div>
        {isContentOpen && (
          <div className="space-y-2 pt-2">
            {isOutlineLoading && <div className="rounded-xl border border-dashed border-[#ddd5ee] bg-white/60 px-3 py-4 text-center text-xs text-[#8490a5]">Đang tải bài học...</div>}
            {!isOutlineLoading && outlineError && <div className="rounded-xl border border-[#f2d5dc] bg-[#fff5f7] px-3 py-3 text-xs leading-5 text-[#d45778]">{outlineError}</div>}
            {!isOutlineLoading && !outlineError && outline.length === 0 && <div className="rounded-xl border border-dashed border-[#ddd5ee] bg-white/60 px-3 py-5 text-center"><BookOutlined className="text-xl text-[#b2a5cf]" /><strong className="mt-2 block text-xs text-[#647087]">Chưa có bài học</strong><button className="mt-2 border-0 bg-transparent text-[11px] font-semibold text-[var(--purple)]" type="button" onClick={onAddLesson}>+ Tạo bài học đầu tiên</button></div>}
            <OutlineTree items={outline} selectedSection={selectedSection} collapsedIds={collapsedIds} onSelect={onSelect} onToggle={toggleOutline} onAdd={onAddSection} onDelete={onDeleteOutline} />
          </div>
        )}
      </nav>
    </aside>
  );
}
