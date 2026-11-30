export interface VideoQuestion {
  id: string;
  /** Giây trong video, đến mốc này thì dừng để hỏi. */
  time: number;
  question: string;
  options: string[];
  /** Chỉ số đáp án đúng trong options. */
  answer: number;
  explanation: string;
}

export interface VideoLesson {
  id: string;
  title: string;
  description: string;
  video: string;
  duration: number;
  questions: VideoQuestion[];
}

/** questionId -> chỉ số lựa chọn đã chọn. */
export type VideoAnswers = Record<string, number>;

export const formatTime = (seconds: number) => {
  const total = Math.max(0, Math.floor(seconds));
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, "0")}`;
};
