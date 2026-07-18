import { ArrowRightOutlined, CalendarOutlined, StarFilled } from "@ant-design/icons";
import Link from "next/link";
import type { Course } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

interface CourseCardProps {
  course: Course;
  href?: string;
  showProgress?: boolean;
  isAvailable?: boolean;
  onClick?: () => void;
}

export default function CourseCard({ course, href, showProgress = true, isAvailable = true, onClick }: CourseCardProps) {
  const className = `card-enter course-showcase-card course-showcase-${course.art} group relative block w-full min-w-0 overflow-hidden rounded-[24px] border border-white bg-white/95 p-2.5 text-left`;
  const content = (
    <>
      <span className="course-showcase-shine" aria-hidden="true" />
      <div className="course-showcase-art relative h-[178px] overflow-hidden rounded-[16px] bg-gradient-to-br from-white via-[#fdfcff] to-[#f5f3fb] max-[760px]:h-[205px]">
        <div className="course-showcase-artwork size-full transform-gpu"><CourseArtwork kind={course.art} /></div>
        <div className="absolute inset-x-0 bottom-0 h-20 bg-gradient-to-t from-[#30255255] to-transparent" aria-hidden="true" />
        <span className="absolute left-[13px] top-[13px] flex items-center gap-1.5 rounded-full border border-white/80 bg-white/85 px-3 py-1.5 text-[11px] font-bold text-[#7245e8] shadow-sm backdrop-blur-[8px]"><StarFilled aria-hidden="true" /> {course.category}</span>
        {showProgress && <span className="absolute bottom-3 right-3 rounded-full border border-white/70 bg-[#26203999] px-2.5 py-1 text-[10px] font-semibold text-white backdrop-blur-md">{!isAvailable ? "Sắp ra mắt" : course.progress > 0 ? "Đang thực hiện" : "Sẵn sàng"}</span>}
      </div>
      <div className="relative px-3 pb-3 pt-4">
        <h3 className="mb-2 line-clamp-2 min-h-[42px] text-[16px] font-semibold leading-[1.35] text-[#303a51]">{course.title}</h3>
        <p className="mb-4 flex items-center gap-2 text-xs text-[#7c879b]"><CalendarOutlined className="text-[#9a86d5]" aria-hidden="true" /> Hạn hoàn thành: {course.deadline}</p>
        {showProgress && (
          <>
            <div className="mb-2 flex items-center justify-between text-xs text-[#526079]">
              <span>Tiến độ khóa học</span>
              <strong className="text-[var(--purple)]">{course.progress}%</strong>
            </div>
            <div className="course-showcase-progress h-[7px] overflow-hidden rounded-full bg-[#ebe8ff]">
              <span className="block h-full rounded-full" style={{ width: `${Math.max(course.progress, 3)}%` }} />
            </div>
          </>
        )}
        <span className="course-showcase-arrow relative ml-auto mt-4 grid size-10 place-items-center rounded-full"><ArrowRightOutlined className="course-showcase-arrow-icon relative z-[2]" aria-hidden="true" /></span>
      </div>
    </>
  );

  if (onClick) {
    return <button className={className} type="button" onClick={onClick}>{content}</button>;
  }

  return <Link className={className} href={href ?? `/student/Courses?course=${course.id}`}>{content}</Link>;
}
