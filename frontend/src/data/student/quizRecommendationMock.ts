import type { QuizQuestionResponse } from "@/src/types/teacher";

export interface RecommendedQuizQuestion extends QuizQuestionResponse {
  sectionTitle: string;
}

export interface QuizCoachFeedback {
  sectionTitle: string;
  incorrectEvenQuestionNumbers: number[];
  incorrectOddQuestionNumbers: number[];
  suggestedQuestions: RecommendedQuizQuestion[];
}

export const recommendedQuizQuestions: RecommendedQuizQuestion[] = [
  { id: "9f4de731-8a57-4fc9-b9ae-1a4c2876c600", sectionTitle: "Bài tập về Biến", question: "Biến trong lập trình được dùng để làm gì?", options: "A. Trang trí chương trình / B. Lưu trữ dữ liệu để sử dụng sau này / C. Tăng tốc độ Internet / D. Mở phần mềm", answer: "B" },
  { id: "d87925c8-9118-4de9-946d-01aa238161ed", sectionTitle: "Bài tập về Biến", question: "Trong câu lệnh x = 2, thành phần nào là tên biến?", options: "A. x / B. = / C. 2 / D. Không có đáp án đúng", answer: "A" },
  { id: "105618b9-f09f-4662-91cb-5eafd0714c2a", sectionTitle: "Bài tập về Biến", question: "Tên biến nào sau đây hợp lệ trong Python?", options: "A. 1name / B. ten-bien / C. ten_bien / D. @value", answer: "C" },
  { id: "c7bdf5bc-01f6-4dd1-ac06-ebf35981f850", sectionTitle: "Các Kiểu Dữ liệu (Data Types)", question: "Kiểu dữ liệu nào biểu diễn giá trị Đúng hoặc Sai?", options: "A. int / B. str / C. bool / D. float", answer: "C" },
  { id: "ba2c7621-6d75-4cea-ad09-0e494e5da6de", sectionTitle: "Các Kiểu Dữ liệu (Data Types)", question: "Giá trị 3.14 thuộc kiểu dữ liệu nào?", options: "A. int / B. float / C. str / D. bool", answer: "B" },
  { id: "be3a7557-30a9-4c7c-bbfc-aa866f4489c9", sectionTitle: "Các Kiểu Dữ liệu (Data Types)", question: "Kết quả của type('Hello') là gì?", options: "A. int / B. float / C. str / D. bool", answer: "C" },
  { id: "57c7d45c-ded1-4ae8-a246-7fbf906d64dd", sectionTitle: "Thực hành: Phân loại Kiểu dữ liệu", question: "Giá trị 'false' (có dấu nháy) thuộc kiểu nào?", options: "A. bool / B. str / C. int / D. float", answer: "B" },
  { id: "8094eee0-62e5-4853-9603-1eb1760dc436", sectionTitle: "Thực hành: Phân loại Kiểu dữ liệu", question: "Giá trị True thuộc kiểu dữ liệu nào?", options: "A. bool / B. str / C. int / D. float", answer: "A" },
  { id: "090b21d9-d75f-41e4-8f2e-7565484bc8a8", sectionTitle: "Thực hành: Phân loại Kiểu dữ liệu", question: "Trong Python, số 42 được xem là kiểu gì?", options: "A. float / B. bool / C. int / D. str", answer: "C" },
  { id: "3b290a2d-9a1e-47dc-96a4-fb66085f7097", sectionTitle: "Chuyển đổi Kiểu dữ liệu (Type Conversion)", question: "Hàm nào dùng để chuyển chuỗi '2025' thành số nguyên?", options: "A. str() / B. bool() / C. float() / D. int()", answer: "D" },
  { id: "03e301f0-a4cc-4c7b-808f-f6e337a498c3", sectionTitle: "Chuyển đổi Kiểu dữ liệu (Type Conversion)", question: "Kết quả của str(100) là gì?", options: "A. '100' / B. 100 / C. True / D. 100.0", answer: "A" },
  { id: "7d399654-1b83-4d33-b5c9-98d64cd059f9", sectionTitle: "Chuyển đổi Kiểu dữ liệu (Type Conversion)", question: "Khi chuyển float sang int, Python sẽ làm gì?", options: "A. Làm tròn lên / B. Làm tròn xuống / C. Cắt bỏ phần thập phân / D. Báo lỗi", answer: "C" },
  { id: "e21b53e3-bd2f-44ed-a0d0-0d565180e55e", sectionTitle: "Bài tập về Chuyển đổi Kiểu dữ liệu", question: "Kết quả của int('16') là gì?", options: "A. '16' / B. 16 / C. 16.0 / D. Lỗi", answer: "B" },
  { id: "6b8c3f58-daa5-446d-9afa-e12d4d12d826", sectionTitle: "Bài tập về Chuyển đổi Kiểu dữ liệu", question: "Nếu B = 20.25 thì int(B) cho kết quả?", options: "A. 20 / B. 21 / C. 20.25 / D. Lỗi", answer: "A" },
  { id: "87569e90-1bd2-4eb5-a1e6-2bea8fdf7e47", sectionTitle: "Bài tập về Chuyển đổi Kiểu dữ liệu", question: "Hàm float('3.5') trả về giá trị nào?", options: "A. 3 / B. '3.5' / C. 3.5 / D. True", answer: "C" },
  { id: "ac381316-cd38-4ecf-a4f4-ef504732ec6e", sectionTitle: "Tính toán trên Biến và Các Phép toán Đặc biệt", question: "Toán tử nào dùng để tính lũy thừa trong Python?", options: "A. ^ / B. ** / C. // / D. %%", answer: "B" },
  { id: "7d913174-8f34-4ccc-86c9-6dbc6643230e", sectionTitle: "Tính toán trên Biến và Các Phép toán Đặc biệt", question: "Kết quả của 27 % 7 là bao nhiêu?", options: "A. 3 / B. 4 / C. 5 / D. 6", answer: "D" },
  { id: "b46da0e0-0659-458c-b867-91c435e1d095", sectionTitle: "Tính toán trên Biến và Các Phép toán Đặc biệt", question: "Dấu nào dùng để viết chú thích trong Python?", options: "A. // / B. -- / C. # / D. /*", answer: "C" },
  { id: "473f3bd8-3a89-4804-b430-dfa32517f39c", sectionTitle: "Bài tập về Phép toán", question: "Giá trị của 5 % 3 là bao nhiêu?", options: "A. 2 / B. 1 / C. 3 / D. 5", answer: "A" },
  { id: "5735fca4-856b-49df-b133-39aae288c6b8", sectionTitle: "Bài tập về Phép toán", question: "Nếu x = '42' và y = int(x), kết quả của y + 10 là gì?", options: "A. 4210 / B. 52 / C. 32 / D. Lỗi", answer: "B" },
  { id: "0d870b42-a720-4a90-add8-253d66fbf9b1", sectionTitle: "Bài tập về Phép toán", question: "Kết quả của 2 ** 3 là bao nhiêu?", options: "A. 6 / B. 8 / C. 9 / D. 16", answer: "B" },
  { id: "123e205e-f59e-4b4a-9dfd-ff7354667d20", sectionTitle: "Ứng dụng: Vẽ Kim tự tháp", question: "Trong bài học, học sinh được khuyến khích sử dụng kiến thức nào để vẽ kim tự tháp?", options: "A. Chỉ dùng input / B. print kết hợp biến và phép tính / C. Chỉ dùng while / D. Chỉ dùng comment", answer: "B" },
  { id: "04fd5fcc-4914-40bb-8cc6-42eb90e48f74", sectionTitle: "Ứng dụng: Vẽ Kim tự tháp", question: "Bài tập về nhà yêu cầu học sinh làm gì?", options: "A. Xóa chương trình / B. Viết game mới / C. Cho phép người dùng nhập ký tự để vẽ hình / D. Cài lại Thonny", answer: "C" },
  { id: "05f02ee2-9af8-41fd-a8e3-37ec1d98afc0", sectionTitle: "Ứng dụng: Vẽ Kim tự tháp", question: "Ngoài kim tự tháp, học sinh được khuyến khích sáng tạo thêm hình gì?", options: "A. Tàu vũ trụ / B. Xe đạp / C. Đồng hồ / D. Máy tính", answer: "A" },
  { id: "003bd08f-974a-4c93-98d1-daa2d6e7ed71", sectionTitle: "Kết thúc bài học và Giới thiệu Buổi tiếp theo", question: "Kiến thức nào KHÔNG được tổng kết ở cuối bài?", options: "A. print / B. input / C. biến / D. machine learning nâng cao", answer: "D" },
  { id: "8edf0ad7-016e-4719-86d8-ccb13a4b551c", sectionTitle: "Kết thúc bài học và Giới thiệu Buổi tiếp theo", question: "Buổi học kết thúc với nội dung giới thiệu nào?", options: "A. Kỳ thi cuối khóa / B. Buổi học tiếp theo / C. Chuyến tham quan / D. Dự án nhóm", answer: "B" },
  { id: "2e503fb2-099c-42c8-9c69-8a5bc799b984", sectionTitle: "Kết thúc bài học và Giới thiệu Buổi tiếp theo", question: "MC Joy đã làm gì ở cuối buổi học?", options: "A. Tổ chức thi đấu / B. Cảm ơn và hẹn gặp lại / C. Dạy thêm bài mới / D. Phỏng vấn học sinh", answer: "B" },
];

export function createQuizCoachFeedback(
  questions: QuizQuestionResponse[],
  answers: Record<string, string>,
  sectionTitle: string,
): QuizCoachFeedback | null {
  const incorrect = questions.flatMap((question, index) => {
    const questionKey = question.id || String(index);
    return answers[questionKey] === question.answer ? [] : [{ question, index, number: index + 1 }];
  });
  if (incorrect.length === 0) return null;

  const oddQuestions = incorrect.filter(item => item.number % 2 === 1);
  const suggestedQuestions = oddQuestions.flatMap((item, suggestionIndex) => {
    const sourceQuestion = recommendedQuizQuestions.find(question => question.id === item.question.id);
    const matchedSectionTitle = sourceQuestion?.sectionTitle ?? sectionTitle;
    const sectionPool = recommendedQuizQuestions.filter(question => question.sectionTitle === matchedSectionTitle);
    const candidates = (sectionPool.length > 0 ? sectionPool : recommendedQuizQuestions).filter(question => question.id !== item.question.id);
    const suggestion = candidates[(item.index + suggestionIndex) % Math.max(1, candidates.length)];
    return suggestion ? [suggestion] : [];
  }).filter((question, index, list) => list.findIndex(item => item.id === question.id) === index);

  return {
    sectionTitle,
    incorrectEvenQuestionNumbers: incorrect.filter(item => item.number % 2 === 0).map(item => item.number),
    incorrectOddQuestionNumbers: oddQuestions.map(item => item.number),
    suggestedQuestions,
  };
}
