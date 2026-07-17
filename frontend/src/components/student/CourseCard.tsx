import Link from "next/link";
import type { Course } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

export default function CourseCard({ course }: { course: Course }) {
  return (
    <Link className="block min-w-0 cursor-pointer rounded-[20px] border border-white bg-white/80 p-2.5 shadow-[0_15px_38px_#55527d0c] transition-[transform,box-shadow] duration-[300ms] hover:-translate-y-1.5 hover:shadow-[0_20px_45px_#5f49b526]" href={`/student/Courses?course=${course.id}`}>
      <div className="relative h-[170px] overflow-hidden rounded-[13px] bg-gradient-to-br from-[#f8f8ff] to-[#eef0ff] max-[760px]:h-[195px]"><CourseArtwork kind={course.art} /><span className="absolute top-[13px] left-[13px] rounded-[7px] border border-[#ded4ff] bg-[#fbfaffde] px-[9px] py-[5px] text-xs font-bold text-[#7245e8] backdrop-blur-[5px]">✦ {course.category}</span></div>
      <div className="px-[9px] pt-[15px] pb-[3px]">
        <h3 className="mb-2.5 overflow-hidden text-[15px] leading-[1.35] text-ellipsis whitespace-nowrap">{course.title}</h3><p className="mb-[17px] text-sm text-[#748099]">Ngày hết hạn: {course.deadline}</p>
        <div className="flex items-center justify-between text-xs text-[#526079]">
          <span>Tiến độ: <b>{course.progress}%</b></span>
          <span className="mt-[-8px] grid size-[34px] place-items-center rounded-[10px] border border-[#d9dce7] bg-white text-xl text-[#3f4d66]">↗</span>
        </div>
        <div className="h-[7px] overflow-hidden rounded-full bg-[#ebe8ff]">
          <span className="block h-full rounded-full bg-gradient-to-r from-[#36d3e9] to-[#77e9ed]" style={{ width: `${Math.max(course.progress, 2)}%` }} />
        </div>
      </div>
    </Link>
  );
}
