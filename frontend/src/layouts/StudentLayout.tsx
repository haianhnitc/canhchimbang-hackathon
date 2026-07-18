import type { ReactNode } from "react";
import AppRail from "@/src/components/shared/AppRail";

interface StudentLayoutProps {
  children: ReactNode;
  className: string;
  homeHref?: string;
}

export default function StudentLayout({ children, className, homeHref = "/student/Dashboard" }: StudentLayoutProps) {
  return <div className={`grid min-h-screen w-full bg-[#f9f9ff] ${className}`}><AppRail homeHref={homeHref} /><div className="rail-slot w-[82px] max-[760px]:hidden" aria-hidden="true" />{children}</div>;
}
