import type { ReactNode } from "react";
import Link from "next/link";

export default function TeacherLayout({ children }: { children: ReactNode }) {
  return (
    <div className="teacher-layout">
      <aside className="teacher-navigation">
        <strong>Teacher Portal</strong>
        <Link href="/teacher/Dashboard">Tổng quan</Link>
        <Link href="/teacher/Courses">Khóa học</Link>
      </aside>
      <main>{children}</main>
    </div>
  );
}
