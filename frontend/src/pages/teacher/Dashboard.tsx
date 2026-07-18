import Head from "next/head";
import { useAuth } from "@/src/auth/AuthContext";
import CourseDashboard from "@/src/components/shared/CourseDashboard";

export default function TeacherDashboardPage() {
  const { user } = useAuth();
  return <><Head><title>EduOne</title></Head><CourseDashboard name={user?.name ?? "Minh Anh"} role="teacher" /></>;
}
