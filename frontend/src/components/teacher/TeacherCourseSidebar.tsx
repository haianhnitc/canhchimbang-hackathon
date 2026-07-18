import { BookOutlined, ClockCircleOutlined, EditOutlined, HomeOutlined, PlusOutlined, RightOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { useState } from "react";
import CourseArtwork from "@/src/components/student/CourseArtwork";
import type { CourseOutlineItem, TeacherCourseSection } from "@/src/types/teacher";

interface TeacherCourseSidebarProps {
  sectionLabels: { home: string; live: string; content: string };
  outline: CourseOutlineItem[];
  selectedSection: TeacherCourseSection;
  onSelect: (section: TeacherCourseSection) => void;
  onRenameSection: (section: "home" | "live" | "content", title: string) => void;
  onRenameOutline: (id: string, title: string) => void;
  onAddOutline: (parentId: string | null) => void;
}

interface OutlineTreeProps {
  items: CourseOutlineItem[];
  selectedSection: TeacherCourseSection;
  level?: number;
  onSelect: (id: string) => void;
  onRename: (id: string, title: string) => void;
  onAdd: (parentId: string) => void;
}

function OutlineTree({ items, selectedSection, level = 0, onSelect, onRename, onAdd }: OutlineTreeProps) {
  return items.map(item => (
    <div key={item.id}>
      <div
        className={`group flex items-center gap-1 rounded-lg border-l transition-colors ${selectedSection === item.id ? "border-[var(--purple)] bg-[var(--lavender)]" : "border-[#e3d8fb] hover:bg-[#f7f4ff]"}`}
        style={{ marginLeft: level * 12 }}
      >
        <button className="grid size-8 shrink-0 place-items-center border-0 bg-transparent text-[#8b78bd]" type="button" onClick={() => onSelect(item.id)} aria-label={`Chọn ${item.title}`}><RightOutlined className="text-[10px]" /></button>
        <input className="min-w-0 flex-1 border-0 bg-transparent py-2 text-xs leading-5 text-[#4f5b73] outline-none" value={item.title} onFocus={() => onSelect(item.id)} onChange={event => onRename(item.id, event.target.value)} aria-label="Tên tiêu mục" />
        <EditOutlined className="text-[11px] text-[#b0a5c9] opacity-0 transition-opacity group-hover:opacity-100" aria-hidden="true" />
        <button className="mr-1 grid size-7 shrink-0 place-items-center rounded-md border-0 bg-transparent text-[var(--purple)] transition hover:bg-white" type="button" onClick={() => onAdd(item.id)} aria-label={`Thêm tiêu mục con vào ${item.title}`}><PlusOutlined /></button>
      </div>
      {item.children.length > 0 && <OutlineTree items={item.children} selectedSection={selectedSection} level={level + 1} onSelect={onSelect} onRename={onRename} onAdd={onAdd} />}
    </div>
  ));
}

export default function TeacherCourseSidebar({ sectionLabels, outline, selectedSection, onSelect, onRenameSection, onRenameOutline, onAddOutline }: TeacherCourseSidebarProps) {
  const [isContentOpen, setIsContentOpen] = useState(true);

  const sectionInput = (section: "home" | "live", icon: React.ReactNode) => (
    <div className={`flex items-center gap-2 rounded-xl px-2 transition ${selectedSection === section ? "bg-[var(--lavender)] text-[var(--purple)]" : "text-[#4d5870] hover:bg-[#f5f2ff]"}`}>
      <button className="grid size-9 shrink-0 place-items-center border-0 bg-transparent text-current" type="button" onClick={() => onSelect(section)} aria-label={`Chọn ${sectionLabels[section]}`}>{icon}</button>
      <input className="min-w-0 flex-1 border-0 bg-transparent py-3 text-sm font-normal text-current outline-none" value={sectionLabels[section]} onFocus={() => onSelect(section)} onChange={event => onRenameSection(section, event.target.value)} aria-label={`Tên mục ${sectionLabels[section]}`} />
      <EditOutlined className="mr-2 text-xs opacity-45" aria-hidden="true" />
    </div>
  );

  return (
    <aside className="teacher-course-sidebar h-screen overflow-y-auto border-r border-[#e3e5ef] bg-[#fbfbff] px-4 py-5 [scrollbar-width:thin] max-[760px]:h-auto max-[760px]:max-h-[48vh]">
      <div className="h-[112px] overflow-hidden rounded-t-xl border border-[#ececf7]"><CourseArtwork kind="news" compact /></div>
      <div className="flex h-11 items-center justify-between rounded-b-xl bg-gradient-to-r from-[#a98acc] to-[#9276d2] px-3 text-white"><span className="flex items-center gap-1.5 text-[11px]"><ClockCircleOutlined /> Bản nháp</span><strong className="text-sm">Đang chỉnh sửa</strong></div>
      <input className="mt-4 w-full border-0 bg-transparent text-sm leading-6 font-semibold text-[#273249] outline-none" defaultValue="Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI" aria-label="Tên khóa học" />
      <p className="mt-1 text-xs text-[#8490a5]">Chỉnh sửa cấu trúc khóa học</p>

      <nav className="mt-5 space-y-1.5" aria-label="Cấu trúc khóa học">
        {sectionInput("home", <HomeOutlined />)}
        {sectionInput("live", <VideoCameraOutlined />)}
        <div className={`rounded-xl transition ${selectedSection === "content" ? "bg-[var(--lavender)]" : ""}`}>
          <div className="flex items-center gap-2 px-2">
            <button className="grid size-9 shrink-0 place-items-center border-0 bg-transparent text-[#4d5870]" type="button" onClick={() => { onSelect("content"); setIsContentOpen(current => !current); }} aria-label="Đóng mở nội dung"><BookOutlined /></button>
            <input className="min-w-0 flex-1 border-0 bg-transparent py-3 text-sm font-normal text-[#4d5870] outline-none" value={sectionLabels.content} onFocus={() => onSelect("content")} onChange={event => onRenameSection("content", event.target.value)} aria-label="Tên mục nội dung" />
            <button className="grid size-8 place-items-center rounded-lg border-0 bg-white text-[var(--purple)] shadow-sm transition hover:scale-105" type="button" onClick={() => { setIsContentOpen(true); onAddOutline(null); }} aria-label="Thêm tiêu mục nội dung"><PlusOutlined /></button>
            <RightOutlined className={`mr-1 text-xs text-[#7b8599] transition-transform ${isContentOpen ? "rotate-90" : ""}`} aria-hidden="true" />
          </div>
        </div>
        {isContentOpen && <div className="space-y-1 pt-1"><OutlineTree items={outline} selectedSection={selectedSection} onSelect={onSelect} onRename={onRenameOutline} onAdd={onAddOutline} /></div>}
      </nav>
    </aside>
  );
}
