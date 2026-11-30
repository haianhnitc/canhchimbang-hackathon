import { ArrowRightOutlined, PlusOutlined } from "@ant-design/icons";
import { Input, message, Modal } from "antd";
import { useState } from "react";
import CourseCard from "@/src/components/student/CourseCard";
import MascotIcon from "@/src/components/student/MascotIcon";
import { courses } from "@/src/data/student/mockData";
import { readCourseProgress } from "@/src/data/student/courseProgressStorage";
import { readVideoAnswers, VIDEO_COURSE_PATH, VIDEO_COURSE_TITLE, videoCourseProgress } from "@/src/data/student/videoCourse";
import StudentLayout from "@/src/layouts/StudentLayout";
import type { Course } from "@/src/types/student";

const teacherCourse: Course = {
  id: "cs101-python",
  category: "Khoa học máy tính",
  title: "2025 CS 101 - Nhập môn Khoa học Máy tính với Python",
  deadline: "Chưa thiết lập",
  progress: 0,
  art: "education",
};

const videoCourse: Course = {
  id: "python-video",
  category: "Khoa học máy tính",
  title: VIDEO_COURSE_TITLE,
  deadline: "Chưa thiết lập",
  progress: 0,
  art: "education",
};

interface CourseDashboardProps {
  name: string;
  role: "student" | "teacher";
  userId?: string;
}

export default function CourseDashboard({ name, role, userId }: CourseDashboardProps) {
  const [messageApi, messageContextHolder] = message.useMessage();
  const [isCreateCourseOpen, setIsCreateCourseOpen] = useState(false);
  const isTeacher = role === "teacher";
  const [savedCourseProgress] = useState(() => !isTeacher && userId ? readCourseProgress(userId).progress : null);
  const [videoProgress] = useState(() => !isTeacher && userId ? videoCourseProgress(readVideoAnswers(userId)) : 0);
  const homeHref = isTeacher ? "/teacher/Dashboard" : "/student/Dashboard";
  const displayedCourses = isTeacher
    ? [teacherCourse, ...courses]
    : [{ ...videoCourse, progress: videoProgress }, teacherCourse, ...courses].map(course => course.id === teacherCourse.id && savedCourseProgress !== null ? { ...course, progress: savedCourseProgress } : course);

  return (
    <StudentLayout homeHref={homeHref} className="h-dvh min-h-0 grid-cols-[82px_1fr] overflow-hidden py-3 pr-3.5 max-[760px]:grid-cols-1 max-[760px]:p-0">
      <main className="relative h-[calc(100dvh-24px)] min-h-0 overflow-y-auto rounded-[26px] border border-white bg-[radial-gradient(circle_at_20%_18%,#fff_0,transparent_29%),radial-gradient(circle_at_51%_82%,#f8d5ff_0,transparent_27%),radial-gradient(circle_at_88%_15%,#ebe4ff_0,transparent_39%),linear-gradient(145deg,#f9fbff_6%,#f7efff_50%,#fff2ef_100%)] shadow-[inset_0_0_0_1px_#ffffffbb] before:absolute before:right-[-80px] before:bottom-[-120px] before:left-[48%] before:h-[420px] before:bg-[radial-gradient(ellipse,#f0bffb66,transparent_68%)] before:blur-[20px] before:content-[''] max-[760px]:h-dvh max-[760px]:rounded-none">
        {messageContextHolder}
        <div className="relative z-[1] mx-auto w-[min(1100px,calc(100%-64px))] py-[68px] max-[1000px]:w-[calc(100%-42px)] max-[760px]:py-[38px] max-[760px]:pb-[95px]">
          <header className="teacher-welcome relative mb-[55px] flex items-center gap-2 max-[760px]:mb-[38px]">
            <span className="welcome-mascot mr-3 inline-grid size-[52px] shrink-0 -rotate-[8deg] place-items-center align-middle drop-shadow-[0_4px_5px_#895add33]"><MascotIcon /></span>
            <div>
              <h1 className="welcome-title text-3xl font-semibold text-gray-900">Xin chào, <span className="welcome-name">{name}!</span></h1>
              {isTeacher && <p className="welcome-subtitle mt-1 text-sm text-[#758098]">Sẵn sàng xây dựng trải nghiệm học tập mới hôm nay?</p>}
            </div>
          </header>

          <section aria-labelledby="my-courses">
            <div className="mb-[18px] flex flex-wrap items-end justify-between gap-4">
              <h2 id="my-courses" className="text-xl font-medium text-gray-900">{isTeacher ? "Khóa học đang quản lý" : "Khóa học của tôi"}</h2>
              <div className="flex items-center gap-3">
                <button className="showcase-button showcase-button-secondary flex cursor-pointer items-center gap-1.5 font-bold"><span>Xem tất cả</span> <ArrowRightOutlined className="showcase-button-icon" aria-hidden="true" /></button>
                {isTeacher && (
                  <button className="showcase-button showcase-button-primary flex cursor-pointer items-center gap-2 font-bold" type="button" onClick={() => setIsCreateCourseOpen(true)}>
                    <PlusOutlined className="showcase-button-icon" aria-hidden="true" /> <span>Tạo khóa học</span>
                  </button>
                )}
              </div>
            </div>
            <div className="grid grid-cols-3 gap-[25px] max-[1000px]:grid-cols-2 max-[760px]:grid-cols-1">
              {displayedCourses.map(course => {
                const isVideoCourse = course.id === videoCourse.id;
                const isAvailableCourse = isVideoCourse || course.id === teacherCourse.id;
                return (
                  <CourseCard
                    course={course}
                    href={isVideoCourse ? VIDEO_COURSE_PATH : isAvailableCourse ? isTeacher ? "/teacher/Courses" : "/student/Courses?course=cs101-python" : undefined}
                    showProgress={!isTeacher}
                    isAvailable={isAvailableCourse}
                    onClick={!isAvailableCourse
                      ? () => void messageApi.info(`“${course.title}” sắp ra mắt.`)
                      : undefined}
                    key={course.id}
                  />
                );
              })}
            </div>
          </section>
        </div>
      </main>

      {isTeacher && (
        <Modal title="Tạo khóa học mới" open={isCreateCourseOpen} okText="Tạo khóa học" cancelText="Hủy" onOk={() => setIsCreateCourseOpen(false)} onCancel={() => setIsCreateCourseOpen(false)}>
          <div className="space-y-4 py-3">
            <label className="block"><span className="mb-2 block text-sm font-semibold text-[#47536b]">Tên khóa học</span><Input size="large" placeholder="Ví dụ: AI cơ bản cho học sinh" /></label>
            <label className="block"><span className="mb-2 block text-sm font-semibold text-[#47536b]">Mô tả ngắn</span><Input.TextArea rows={4} placeholder="Mô tả nội dung chính của khóa học" /></label>
          </div>
        </Modal>
      )}
    </StudentLayout>
  );
}
