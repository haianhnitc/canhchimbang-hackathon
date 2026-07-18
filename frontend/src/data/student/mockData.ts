import type { Chapter, Course } from "@/src/types/student";
import { cs101CourseOutline } from "./courseOutline";

export const courses: Course[] = [
  { id: "news", category: "Nhà báo", title: "Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI", deadline: "14/08/2026, 11:29", progress: 5, art: "news" },
  { id: "health", category: "Y tế", title: "Bác sĩ thời AI: Ứng dụng AI trong y tế", deadline: "14/08/2026, 13:42", progress: 0, art: "health" },
  { id: "education", category: "Giáo viên", title: "Giáo dục thời AI: Quản trị và sáng tạo", deadline: "14/08/2026, 13:41", progress: 0, art: "education" },
];

export const lessonNavigation = [
  "Giới thiệu chung về khóa học",
  "Khảo sát. Khảo sát trước khóa học",
  ...cs101CourseOutline.map(lesson => lesson.lessonTitle),
];

export const courseGoals = [
  { label: "Hoàn thành bài học", status: "pending" },
  { label: "Làm khảo sát", status: "pending" },
  { label: "Phiên học trực tuyến (Office Hours)", status: "pending" },
  { label: "Tích lũy 10 giờ học", status: "pending" },
] as const;

export const chapters: Chapter[] = [
  { tag: "Khảo sát", title: "Khảo sát trước khóa học", complete: true, items: ["Khảo sát trước khóa học"] },
  ...cs101CourseOutline.map((lesson, index) => ({
    tag: `Bài ${index + 1}`,
    title: lesson.lessonTitle,
    items: lesson.sectionTitles,
    locked: index > 0,
  })),
];

export const learningOutcomes = [
  "Hiểu đúng & dùng AI an toàn, có trách nhiệm.",
  "Làm chủ kỹ năng đặt câu lệnh để nghiên cứu và kiểm chứng thông tin.",
  "Xử lý đa phương tiện: hình ảnh, video, transcript.",
  "Phân tích và tổng hợp thông tin đa chiều.",
  "Tự động hoá quy trình làm việc báo chí với AI Agent.",
] as const;
