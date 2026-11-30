import videoLessons from "./videoLessons.json";
import type { VideoAnswers, VideoLesson } from "@/src/types/videoLesson";

export const VIDEO_LESSONS: VideoLesson[] = videoLessons;
export const VIDEO_COURSE_TITLE = "Python cơ bản qua video";
export const VIDEO_COURSE_PATH = "/student/VideoCourse";

const storageKey = (userId: string) => `eduone-video-answers:${userId}`;

export function readVideoAnswers(userId: string): VideoAnswers {
  try {
    return JSON.parse(window.localStorage.getItem(storageKey(userId)) ?? "{}") as VideoAnswers;
  } catch {
    return {};
  }
}

export function saveVideoAnswers(userId: string, answers: VideoAnswers) {
  try {
    window.localStorage.setItem(storageKey(userId), JSON.stringify(answers));
  } catch {
    // Trình duyệt chặn lưu thì chỉ giữ trong phiên hiện tại.
  }
}

/** Phần trăm câu hỏi đã làm trên cả khoá. */
export function videoCourseProgress(answers: VideoAnswers) {
  const questions = VIDEO_LESSONS.flatMap(lesson => lesson.questions);
  const done = questions.filter(question => answers[question.id] !== undefined).length;
  return Math.round(done / Math.max(1, questions.length) * 100);
}
