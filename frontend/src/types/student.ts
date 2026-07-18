export type CourseView = "overview" | "live" | "content" | "survey";
export type CourseArtKind = "news" | "health" | "education";

export interface Course {
  id: string;
  category: string;
  title: string;
  deadline: string;
  progress: number;
  art: CourseArtKind;
}

export interface Chapter {
  tag: string;
  title: string;
  items: string[];
  complete?: boolean;
  locked?: boolean;
}
