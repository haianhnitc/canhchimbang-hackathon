import Head from "next/head";
import { useAuth } from "@/src/auth/AuthContext";
import CourseDashboard from "@/src/components/shared/CourseDashboard";

export default function StudentDashboardPage() {
  const { user } = useAuth();

  return <>
    <Head>
      <title>EduOne</title>
    </Head>
    <CourseDashboard name={user?.name ?? "Tuấn Hoàng"} role="student" userId={user?.id} />
  </>;
}
