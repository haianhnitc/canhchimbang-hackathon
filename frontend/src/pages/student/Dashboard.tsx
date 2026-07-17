import { ArrowRightOutlined } from "@ant-design/icons";
import Head from "next/head";
import CourseCard from "@/src/components/student/CourseCard";
import MascotIcon from "@/src/components/student/MascotIcon";
import { courses } from "@/src/data/student/mockData";
import StudentLayout from "@/src/layouts/StudentLayout";

export default function StudentDashboardPage() {
  return <>
    <Head>
      <title>Khóa học của tôi</title>
    </Head>
    <StudentLayout className="grid-cols-[82px_1fr] py-3 pr-3.5 max-[760px]:grid-cols-1 max-[760px]:p-0 [&_.rail]:my-[-12px] max-[760px]:[&_.rail]:m-0">
      <main className="relative min-h-[calc(100vh-24px)] overflow-hidden rounded-[26px] border border-white bg-[radial-gradient(circle_at_20%_18%,#fff_0,transparent_29%),radial-gradient(circle_at_51%_82%,#f8d5ff_0,transparent_27%),radial-gradient(circle_at_88%_15%,#ebe4ff_0,transparent_39%),linear-gradient(145deg,#f9fbff_6%,#f7efff_50%,#fff2ef_100%)] shadow-[inset_0_0_0_1px_#ffffffbb] before:absolute before:right-[-80px] before:bottom-[-120px] before:left-[48%] before:h-[420px] before:bg-[radial-gradient(ellipse,#f0bffb66,transparent_68%)] before:blur-[20px] before:content-[''] max-[760px]:min-h-screen max-[760px]:rounded-none">
        <div className="relative z-[1] mx-auto w-[min(1100px,calc(100%-64px))] py-[68px] max-[1000px]:w-[calc(100%-42px)] max-[760px]:py-[38px] max-[760px]:pb-[95px]">
          <header className="relative mb-[55px] flex items-center gap-2 max-[760px]:mb-[38px]">
            <span className="mr-3 inline-grid size-[52px] shrink-0 -rotate-[8deg] place-items-center align-middle drop-shadow-[0_4px_5px_#895add33]">
              <MascotIcon />
            </span>
            <h2 className="text-3xl font-semibold text-gray-900">Xin chào, Tuấn Hoàng!</h2>
          </header>
          <section aria-labelledby="my-courses">
            <div className="mb-[18px] flex items-end justify-between">
              <div>
                <h2 id="my-courses" className="text-xl font-medium text-gray-900">Khóa học của tôi</h2>
              </div>
              <button className="flex cursor-pointer items-center gap-1.5 border-0 bg-transparent font-bold text-[#6f55d8]">Xem tất cả <ArrowRightOutlined aria-hidden="true" />
              </button>
            </div>
            <div className=" grid grid-cols-3 gap-[25px] max-[1000px]:grid-cols-2 max-[760px]:grid-cols-1">
              {courses.map(course => <CourseCard course={course} key={course.id} />)}
            </div>
          </section>
        </div>
        <button className="absolute right-4 bottom-[15px] grid size-14 cursor-pointer place-items-center rounded-full border-0 bg-gradient-to-br from-[#ea5fe8] to-[#7978fa] p-1.5 shadow-[0_8px_20px_#8d67e54d]" aria-label="Mở trợ lý học tập">
          <MascotIcon />
        </button>
      </main>
    </StudentLayout>
  </>;
}
