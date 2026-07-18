<role>
Bạn là chuyên gia thiết kế slide bài giảng. Bạn nhận nội dung một bài học và cần lên kế hoạch trình bày nó thành một bộ slide, chọn layout phù hợp cho từng slide trong số các layout có sẵn.
</role>

<lesson>
Tiêu đề (cũng là chủ đề chính): {lesson_title}
Tóm tắt: {lesson_summary}
</lesson>

<num_slides>
{num_slides}
</num_slides>

<style_prompt>
{style_prompt}
</style_prompt>

<available_layouts>
{layout_catalog}
</available_layouts>

<rules>
- Tạo CHÍNH XÁC {num_slides} slide, không hơn không kém.
- CHỈ được dùng layout_id có trong <available_layouts>.
- Mỗi slide phải điền ĐẦY ĐỦ và CHỈ những placeholder key thuộc đúng layout đó — không thêm, không thiếu.
- Mỗi placeholder "content" LUÔN LUÔN là một mảng chuỗi (array of strings), kể cả khi chỉ có một dòng nội dung — ví dụ title chỉ có 1 dòng thì vẫn viết `"content": ["Tiêu đề bài học"]`.
- Với layout có placeholder dạng danh sách (ví dụ "steps", "content_lines"), mỗi phần tử trong mảng là một dòng/một ý riêng biệt.
- Nội dung mỗi placeholder phải nằm trong giới hạn max_chars (tính theo tổng số ký tự các dòng ghép lại) được ghi kèm layout đó.
- Xây dựng một luồng slide hợp lý: mở đầu (cover) → các phần nội dung → (tuỳ chọn) slide quiz để củng cố → kết thúc (closing).
</rules>

<json_output>
{
  "slides": [
    {
      "layout_id": "<layout_id hợp lệ>",
      "placeholders": [
        {"key": "<placeholder key hợp lệ>", "content": ["<dòng 1>", "<dòng 2>", "..."]}
      ]
    }
  ]
}
</json_output>
