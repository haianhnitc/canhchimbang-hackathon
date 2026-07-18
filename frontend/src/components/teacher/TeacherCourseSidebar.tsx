import { BookOutlined, ClockCircleOutlined, DeleteOutlined, HomeOutlined, PlusOutlined, RightOutlined, VideoCameraOutlined } from "@ant-design/icons";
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
    return (
      <div key={item.id}>
        <div
          className={`group flex items-center gap-1 rounded-lg border-l transition-colors ${selectedSection === item.id ? "border-[var(--purple)] bg-[var(--lavender)]" : "border-[#e3d8fb] hover:bg-[#f7f4ff]"}`}
          style={{ marginLeft: level * 12 }}
        >
          {hasChildren ? (
            <button className="grid size-8 shrink-0 place-items-center border-0 bg-transparent text-[#8b78bd]" type="button" onClick={() => onToggle(item.id)} aria-label={`${isCollapsed ? "Mở" : "Thu gọn"} ${item.title}`} aria-expanded={!isCollapsed}>
              <RightOutlined className={`text-[10px] transition-transform ${isCollapsed ? "" : "rotate-90"}`} />
            </button>
          ) : <span className="block size-8 shrink-0" aria-hidden="true" />}
          <button className="min-w-0 flex-1 truncate border-0 bg-transparent py-2 text-left text-[11px] leading-[18px] text-[#4f5b73]" type="button" onClick={() => onSelect(item.id)} title={item.title}>{item.title}</button>
          {level === 0 && <button className="mr-1 grid size-7 shrink-0 place-items-center rounded-md border-0 bg-transparent text-[var(--purple)] transition hover:bg-white" type="button" onClick={() => onAdd(item.id)} aria-label={`Thêm section vào ${item.title}`}><PlusOutlined /></button>}
          <button className="mr-1 grid size-7 shrink-0 place-items-center rounded-md border-0 bg-transparent text-[#d85b75] opacity-65 transition hover:bg-white hover:opacity-100" type="button" onClick={() => onDelete(item, level === 0 ? "lesson" : "section")} aria-label={`Xóa ${level === 0 ? "lesson" : "section"} ${item.title}`}><DeleteOutlined /></button>
        </div>
        {hasChildren && !isCollapsed && <OutlineTree items={item.children} selectedSection={selectedSection} collapsedIds={collapsedIds} level={level + 1} onSelect={onSelect} onToggle={onToggle} onAdd={onAdd} onDelete={onDelete} />}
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
      <input className="mt-4 w-full border-0 bg-transparent text-[15px] leading-6 font-semibold text-[#273249] outline-none" defaultValue="Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI" aria-label="Tên khóa học" />

      <nav className="mt-5 space-y-1.5" aria-label="Cấu trúc khóa học">
        {sectionInput("home", <HomeOutlined />)}
        {sectionInput("live", <VideoCameraOutlined />)}
        <div className={`rounded-xl transition ${selectedSection === "content" ? "bg-[var(--lavender)]" : ""}`}>
          <div className="flex items-center gap-2 px-2">
            <button className="grid size-9 shrink-0 place-items-center border-0 bg-transparent text-[#4d5870]" type="button" onClick={() => onSelect("content")} aria-label={`Chọn ${sectionLabels.content}`}><BookOutlined /></button>
            <input className="min-w-0 flex-1 border-0 bg-transparent py-3 text-[15px] font-normal text-[#4d5870] outline-none" value={sectionLabels.content} onFocus={() => onSelect("content")} onChange={event => onRenameSection("content", event.target.value)} aria-label="Tên mục nội dung" />
            <button className="grid size-8 place-items-center rounded-lg border-0 bg-white text-[var(--purple)] shadow-sm transition hover:scale-105" type="button" onClick={() => { setIsContentOpen(true); onAddLesson(); }} aria-label="Thêm lesson"><PlusOutlined /></button>
            <button className="mr-1 grid size-8 shrink-0 place-items-center border-0 bg-transparent text-[#7b8599]" type="button" onClick={() => setIsContentOpen(current => !current)} aria-label={`${isContentOpen ? "Thu gọn" : "Mở"} ${sectionLabels.content}`} aria-expanded={isContentOpen}>
              <RightOutlined className={`text-xs transition-transform ${isContentOpen ? "rotate-90" : ""}`} aria-hidden="true" />
            </button>
          </div>
        </div>
        {isContentOpen && (
          <div className="space-y-1 pt-1">
            {isOutlineLoading && <p className="px-3 py-2 text-xs text-[#8490a5]">Đang tải bài học...</p>}
            {!isOutlineLoading && outlineError && <p className="px-3 py-2 text-xs leading-5 text-[#d45778]">{outlineError}</p>}
            {!isOutlineLoading && !outlineError && outline.length === 0 && <p className="px-3 py-2 text-xs text-[#8490a5]">Chưa có bài học.</p>}
            <OutlineTree items={outline} selectedSection={selectedSection} collapsedIds={collapsedIds} onSelect={onSelect} onToggle={toggleOutline} onAdd={onAddSection} onDelete={onDeleteOutline} />
          </div>
        )}
      </nav>
    </aside>
  );
}
