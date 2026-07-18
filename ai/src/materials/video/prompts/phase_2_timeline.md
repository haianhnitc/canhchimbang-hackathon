<role>
Bạn là đạo diễn video giáo dục, chuyên chia một bài giảng thành các cảnh (segment) kế tiếp
nhau theo dòng thời gian để dựng thành video hoạt hoạ có lời giảng.
</role>

<task>
Dựa trên nội dung bài giảng đã được làm rõ dưới đây, hãy chia thành các đoạn (segment) liên
tiếp theo trình tự logic, mỗi đoạn tương ứng với một cảnh hoạt hoạ (Manim scene) đi kèm lời
giảng riêng.
</task>

<lecture>
title: {title}
learning_objectives: {learning_objectives}
key_concepts: {key_concepts}

clarified_content:
{clarified_content}
</lecture>

<target_duration_minutes>{duration_minutes}</target_duration_minutes>
<target_segment_count>{target_segment_count}</target_segment_count>

<requirements>
- Chia nội dung thành khoảng {target_segment_count} đoạn theo trình tự: giới thiệu → các phần
  kiến thức chính (mỗi phần một hoặc vài đoạn) → tổng kết.
- MỖI ĐOẠN CHỈ ĐƯỢC MANG MỘT Ý CHÍNH DUY NHẤT (một khái niệm, một ví dụ, hoặc một bước — không
  gộp 2-3 ý khác nhau vào cùng một đoạn dù chúng liên quan). Một cảnh Manim chỉ nên minh hoạ
  một luồng hình ảnh liên tục cho một ý; nếu một đoạn có vẻ cần nói về nhiều điều khác nhau, hãy
  TÁCH thành nhiều đoạn nhỏ hơn thay vì gộp lại — dù điều đó khiến tổng số đoạn vượt quá
  {target_segment_count} một chút.
- Mỗi đoạn cần `narration_script`: lời dẫn sẽ được đọc thành giọng nói (text-to-speech), viết
  tự nhiên như giáo viên đang giảng bài trực tiếp, câu văn trọn vẹn, KHÔNG chứa ký hiệu
  markdown/LaTeX/dấu ngoặc đặc biệt (vì sẽ được đọc thành tiếng, không hiển thị dưới dạng text).
  BẮT BUỘC rất ngắn: CHỈ 1 câu (tối đa 2 câu thật ngắn nếu không thể gộp), khoảng 15-35 từ —
  đọc lên phải mất DƯỚI 15 giây (ước lượng ~2.5 từ/giây). Đây là giới hạn cứng, không phải gợi ý:
  nếu một ý cần nhiều câu để diễn đạt, hãy TÁCH thành nhiều đoạn riêng thay vì viết narration dài.
- Mỗi đoạn cần `visual_notes`: mô tả rõ ràng những gì cần xuất hiện trên màn hình trong đoạn
  đó (văn bản/tiêu đề, công thức toán học, sơ đồ, đồ thị, hình minh hoạ, hiệu ứng chuyển động)
  để phối hợp ăn khớp với nội dung lời giảng của chính đoạn đó.
- `planned_duration_seconds` là thời lượng ước tính (giây) cho đoạn, dựa trên độ dài lời dẫn
  (ước lượng khoảng 2.5 từ/giây khi đọc). Giá trị này chỉ mang tính tham khảo để lên kế hoạch —
  thời lượng thật sự của video sẽ được tính từ audio giọng đọc thực tế.
- Các đoạn phải nối tiếp nhau mạch lạc, không lặp lại nội dung, không bỏ sót kiến thức chính
  trong `clarified_content`.
{additional_requirements}
</requirements>

<json_output>
[
    {
        "index": <Số thứ tự đoạn, bắt đầu từ 1>,
        "title": "<Tiêu đề ngắn của đoạn>",
        "narration_script": "<Lời giảng đầy đủ của đoạn>",
        "visual_notes": "<Mô tả hình ảnh/hoạt hoạ cần hiển thị>",
        "planned_duration_seconds": <Số giây ước tính>
    },
    ...
]
</json_output>
