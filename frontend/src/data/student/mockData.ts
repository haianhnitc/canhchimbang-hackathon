import type { Chapter, Course } from "@/src/types/student";

export const courses: Course[] = [
  { id: "news", category: "Nhà báo", title: "Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI", deadline: "14/08/2026, 11:29", progress: 5, art: "news" },
  { id: "health", category: "Y tế", title: "Bác sĩ thời AI: Ứng dụng AI trong y tế", deadline: "14/08/2026, 13:42", progress: 0, art: "health" },
  { id: "education", category: "Giáo viên", title: "Giáo dục thời AI: Quản trị và sáng tạo", deadline: "14/08/2026, 13:41", progress: 0, art: "education" },
];

export const lessonNavigation = [
  "Giới thiệu chung về khóa học",
  "Khảo sát. Khảo sát trước khóa học",
  "Bài 1. SỨC MẠNH CỦA GENAI TRONG KỶ NGUYÊN SỐ MỚI",
  "Bài 2. AI VÀ TRÁCH NHIỆM: HIỂU RỦI RO, TRÁNH THIÊN LỆCH",
  "Bài 3. SỬ DỤNG AI ĐỂ PHÂN TÍCH VÀ TRỰC QUAN HÓA DỮ LIỆU",
  "Bài 4. AI CHO CÁC TÁC VỤ PHỨC TẠP - TỔNG HỢP & NGHIÊN CỨU",
  "Bài 5. TỰ ĐỘNG HÓA CÔNG VIỆC VỚI GENAI",
];

export const courseGoals = [
  { label: "Hoàn thành bài học", status: "pending" },
  { label: "Làm khảo sát", status: "pending" },
  { label: "Phiên học trực tuyến (Office Hours)", status: "active" },
  { label: "Tích lũy 10 giờ học", status: "pending" },
] as const;

export const chapters: Chapter[] = [
  { tag: "Khảo sát", title: "Khảo sát trước khóa học", complete: true, items: ["Khảo sát trước khóa học"] },
  {
    tag: "Bài 1", title: "SỨC MẠNH CỦA GENAI TRONG KỶ NGUYÊN SỐ MỚI",
    items: ["1.1. AI và những xu hướng trong lĩnh vực truyền thông hiện đại", "1.2. Ứng dụng AI hỗ trợ công việc hằng ngày", "1.3. Kỹ năng tương tác và đặt câu lệnh hiệu quả", "1.4. Câu hỏi ôn tập"],
  },
  {
    tag: "Bài 2", title: "AI VÀ TRÁCH NHIỆM: HIỂU RỦI RO, TRÁNH THIÊN LỆCH", locked: true,
    items: ["2.1. Nhận diện các vấn đề đạo đức của AI", "2.2. Chính sách bảo mật và Quyền riêng tư", "2.3. Xây dựng chiến lược AI bền vững", "2.4. Câu hỏi ôn tập"],
  },
];

export const learningOutcomes = [
  "Hiểu đúng & dùng AI an toàn, có trách nhiệm.",
  "Làm chủ kỹ năng đặt câu lệnh để nghiên cứu và kiểm chứng thông tin.",
  "Xử lý đa phương tiện: hình ảnh, video, transcript.",
  "Phân tích và tổng hợp thông tin đa chiều.",
  "Tự động hoá quy trình làm việc báo chí với AI Agent.",
] as const;
