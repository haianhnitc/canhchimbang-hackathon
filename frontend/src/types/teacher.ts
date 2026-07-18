export interface CourseOutlineItem {
  id: string;
  title: string;
  children: CourseOutlineItem[];
  isSetupComplete?: boolean;
}

export type TeacherCourseSection = "home" | "live" | "content" | string;

export type CourseMaterialType = "summary" | "reading" | "video" | "slide" | "quiz";

export interface CourseMaterial {
  id: string;
  type: CourseMaterialType;
  title: string;
  content?: string;
}
