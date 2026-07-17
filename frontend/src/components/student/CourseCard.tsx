import { ArrowUpOutlined, StarFilled } from "@ant-design/icons";
import Link from "next/link";
import type { Course } from "@/src/types/student";
import CourseArtwork from "./CourseArtwork";

export default function CourseCard({ course, href }: { course: Course; href?: string }) {
  return (
    <Link className="group block min-w-0 transform-gpu cursor-pointer rounded-[20px] border border-white bg-white/80 p-2.5 shadow-[0_15px_38px_#55527d0c] transition-[transform,box-shadow,border-color] duration-[650ms] ease-in-out will-change-transform hover:-translate-y-1 hover:border-white/80 hover:shadow-[0_18px_42px_#5f49b51f] motion-reduce:transform-none motion-reduce:transition-none" href={href ?? `/student/Courses?course=${course.id}`}>
      <div className="relative h-[170px] overflow-hidden rounded-[13px] bg-gradient-to-br from-[#f8f8ff] to-[#eef0ff] max-[760px]:h-[195px]"><div className="size-full transform-gpu transition-transform duration-700 ease-in-out group-hover:scale-[1.015] motion-reduce:transform-none motion-reduce:transition-none"><CourseArtwork kind={course.art} /></div><span className="absolute top-[13px] left-[13px] flex items-center gap-1.5 rounded-[7px] border border-[#ded4ff] bg-[#fbfaffde] px-[9px] py-[5px] text-xs font-bold text-[#7245e8] backdrop-blur-[5px]"><StarFilled aria-hidden="true" /> {course.category}</span></div>
      <div className="px-[9px] pt-[15px] pb-[3px]">
        <h3 className="mb-2.5 overflow-hidden text-[15px] leading-[1.35] text-ellipsis whitespace-nowrap">{course.title}</h3><p className="mb-[17px] text-sm text-[#748099]">Ngày hết hạn: {course.deadline}</p>
        <div className="flex items-center justify-between text-xs text-[#526079]">
          <span>Tiến độ: <b>{course.progress}%</b></span>
          <span className="mt-[-8px] grid size-[34px] transform-gpu place-items-center rounded-[10px] border border-[#d9dce7] bg-white text-base text-[#3f4d66] transition-[transform,color,border-color] duration-[650ms] ease-in-out group-hover:translate-x-0.5 group-hover:-translate-y-0.5 group-hover:border-[#c9c3ee] group-hover:text-[#6f55d8] motion-reduce:transform-none motion-reduce:transition-none"><ArrowUpOutlined className="rotate-45" aria-hidden="true" /></span>
        </div>
        <div className="h-[7px] overflow-hidden rounded-full bg-[#ebe8ff]">
          <span className="block h-full rounded-full bg-gradient-to-r from-[#36d3e9] to-[#77e9ed]" style={{ width: `${Math.max(course.progress, 2)}%` }} />
        </div>
      </div>
    </Link>
  );
}
