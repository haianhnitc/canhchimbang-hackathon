import type { ReactNode } from "react";
import AppRail from "@/src/components/shared/AppRail";

interface StudentLayoutProps {
  children: ReactNode;
  className: string;
}

export default function StudentLayout({ children, className }: StudentLayoutProps) {
  return <div className={`grid min-h-screen w-full bg-[#f9f9ff] ${className}`}><AppRail />{children}</div>;
}
