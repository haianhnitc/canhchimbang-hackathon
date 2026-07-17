import { useEffect } from "react";
import type { ReactNode } from "react";
import { useRouter } from "next/router";
import Loading from "@/src/components/shared/Loading";
import { getDashboardPath, useAuth } from "./AuthContext";
import type { UserRole } from "./AuthContext";

function getRequiredRole(pathname: string): UserRole | null {
  if (pathname.startsWith("/student")) return "student";
  if (pathname.startsWith("/teacher")) return "teacher";
  return null;
}

export default function AuthGuard({ children }: { children: ReactNode }) {
  const router = useRouter();
  const { user, isLoading } = useAuth();
  const requiredRole = getRequiredRole(router.pathname);
  const isLoginPage = router.pathname === "/login";
  const isRootPage = router.pathname === "/";

  useEffect(() => {
    if (!router.isReady || isLoading) return;

    if (isRootPage) {
      void router.replace(user ? getDashboardPath(user.role) : "/login");
      return;
    }

    if (isLoginPage && user) {
      void router.replace(getDashboardPath(user.role));
      return;
    }

    if (requiredRole && !user) {
      void router.replace("/login");
      return;
    }

    if (requiredRole && user && user.role !== requiredRole) {
      void router.replace(getDashboardPath(user.role));
    }
  }, [isLoading, isLoginPage, isRootPage, requiredRole, router, user]);

  const isRedirecting = isLoading
    || isRootPage
    || (isLoginPage && Boolean(user))
    || (Boolean(requiredRole) && (!user || user.role !== requiredRole));

  if (isRedirecting) return <Loading fullScreen label="Đang tải..." />;
  return children;
}
