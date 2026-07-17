import Head from "next/head";
import TeacherLayout from "@/src/layouts/TeacherLayout";

export default function TeacherDashboardPage() {
  return <><Head><title>Tổng quan giáo viên</title></Head><TeacherLayout><section className="teacher-page"><h1>Tổng quan giáo viên</h1><p>Khu vực quản lý lớp học đang được chuẩn bị.</p></section></TeacherLayout></>;
}
