export interface CourseHomePresentation {
  badge: string;
  title: string;
  description: string;
  learningOutcomes: string[];
}

export interface CourseLiveSessionPresentation {
  id: string;
  title: string;
  date: string;
  videoUrl: string;
  quizUrl: string;
}

export interface CourseLivePresentation {
  title: string;
  introduction: string;
  requirements: string[];
  sessions: CourseLiveSessionPresentation[];
}

export interface CoursePresentation {
  home: CourseHomePresentation;
  live: CourseLivePresentation;
}

const STORAGE_KEY = "eduone-course-presentation:cs101-python";

export const DEFAULT_COURSE_PRESENTATION: CoursePresentation = {
  home: {
    badge: "LỘ TRÌNH HỌC TẬP CÁ NHÂN",
    title: "2025 CS 101 - Nhập môn Khoa học Máy tính với Python",
    description: "Học tư duy máy tính, làm chủ Python và xây dựng dự án đầu tiên của bạn.",
    learningOutcomes: [
      "Hiểu nền tảng Khoa học Máy tính và tư duy tính toán.",
      "Viết và chạy chương trình Python cơ bản.",
      "Sử dụng biến, kiểu dữ liệu và các phép toán.",
      "Vận dụng điều kiện, vòng lặp và cấu trúc dữ liệu.",
      "Hoàn thiện dự án lập trình cá nhân cuối khóa.",
    ],
  },
  live: {
    title: "Phiên học trực tuyến (Office Hours)",
    introduction: "Chào mừng bạn đến với các Phiên học trực tuyến (Office Hours) thuộc chương trình AI for Impact:",
    requirements: [
      "Hoàn thành ít nhất 1 bài quiz của một buổi học trực tuyến để đáp ứng tiêu chí Phiên học trực tuyến — một trong 4 điều kiện bắt buộc để nhận chứng nhận.",
      "Thưởng giờ học: Mỗi quiz hoàn thành được cộng thêm 4 giờ học vào thời gian tích lũy. Hoàn thành 2 quiz = +8 giờ tổng cộng.",
    ],
    sessions: [
      { id: "live-1", date: "2026-04-12", title: "Unlocking AI", videoUrl: "", quizUrl: "" },
      { id: "live-2", date: "2026-05-10", title: "AI Essentials for Everyone – AI cho người mới bắt đầu", videoUrl: "", quizUrl: "" },
      { id: "live-3", date: "2026-05-17", title: "Advanced: AI-Driven Reporting – Phân tích và viết báo cáo với GenAI", videoUrl: "", quizUrl: "" },
      { id: "live-4", date: "2026-05-24", title: "AI & Automation – Workflow & AI Agents", videoUrl: "", quizUrl: "" },
      { id: "live-5", date: "2026-05-31", title: "AI Game Lab – Tạo game học tập và thu thập dữ liệu", videoUrl: "", quizUrl: "" },
    ],
  },
};

function stringValue(value: unknown, fallback: string) {
  return typeof value === "string" ? value : fallback;
}

function stringList(value: unknown, fallback: string[]) {
  return Array.isArray(value) && value.every(item => typeof item === "string") ? value : fallback;
}

export function readCoursePresentation(): CoursePresentation {
  try {
    const parsed = JSON.parse(window.localStorage.getItem(STORAGE_KEY) ?? "null") as Partial<CoursePresentation> | null;
    if (!parsed?.home || !parsed.live) return structuredClone(DEFAULT_COURSE_PRESENTATION);
    return {
      home: {
        badge: stringValue(parsed.home.badge, DEFAULT_COURSE_PRESENTATION.home.badge),
        title: stringValue(parsed.home.title, DEFAULT_COURSE_PRESENTATION.home.title),
        description: stringValue(parsed.home.description, DEFAULT_COURSE_PRESENTATION.home.description),
        learningOutcomes: stringList(parsed.home.learningOutcomes, DEFAULT_COURSE_PRESENTATION.home.learningOutcomes),
      },
      live: {
        title: stringValue(parsed.live.title, DEFAULT_COURSE_PRESENTATION.live.title),
        introduction: stringValue(parsed.live.introduction, DEFAULT_COURSE_PRESENTATION.live.introduction),
        requirements: stringList(parsed.live.requirements, DEFAULT_COURSE_PRESENTATION.live.requirements),
        sessions: Array.isArray(parsed.live.sessions) ? parsed.live.sessions.flatMap((session, index) => {
          if (!session || typeof session !== "object") return [];
          const value = session as Partial<CourseLiveSessionPresentation>;
          return [{
            id: stringValue(value.id, `live-${index + 1}`),
            title: stringValue(value.title, ""),
            date: stringValue(value.date, ""),
            videoUrl: stringValue(value.videoUrl, ""),
            quizUrl: stringValue(value.quizUrl, ""),
          }];
        }) : DEFAULT_COURSE_PRESENTATION.live.sessions,
      },
    };
  } catch {
    return structuredClone(DEFAULT_COURSE_PRESENTATION);
  }
}

export function saveCoursePresentation(presentation: CoursePresentation) {
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(presentation));
    return true;
  } catch {
    return false;
  }
}
