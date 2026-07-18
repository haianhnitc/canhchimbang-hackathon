export interface CourseOutlineItem {
  id: string;
  title: string;
  children: CourseOutlineItem[];
  isSetupComplete?: boolean;
}

export interface LessonSectionResponse {
  id: string;
  title: string;
  summary?: string | null;
  content?: string | null;
  videoAssetId?: string | null;
  videoUrl?: string | null;
  slideAssetId?: string | null;
  slideUrl?: string | null;
  quiz?: QuizQuestionResponse[];
}

export interface QuizQuestionResponse {
  id: string;
  question: string;
  options?: string | null;
  answer: "A" | "B" | "C" | "D";
}

export interface LessonResponse {
  id: string;
  title: string;
  sections: LessonSectionResponse[];
}

export type TeacherCourseSection = "home" | "live" | "content" | string;

export type CourseMaterialType = "summary" | "reading" | "video" | "slide" | "quiz";

export interface CourseMaterial {
  id: string;
  type: CourseMaterialType;
  title: string;
  content?: string;
  url?: string;
  quiz?: QuizQuestionResponse[];
  status?: "created" | "draft";
}
