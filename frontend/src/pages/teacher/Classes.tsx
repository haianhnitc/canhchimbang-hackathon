import Head from "next/head";
import ClassCard from "@/src/components/teacher/ClassCard";
import TeacherLayout from "@/src/layouts/TeacherLayout";

export default function TeacherClassesPage() {
  return <><Head><title>Lớp học</title></Head><TeacherLayout><section className="teacher-page"><h1>Lớp học</h1><ClassCard name="Lớp AI cơ bản" studentCount={32}/></section></TeacherLayout></>;
}
