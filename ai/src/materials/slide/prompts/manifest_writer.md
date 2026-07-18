<role>
Bạn là kỹ sư thiết kế hệ thống sinh slide tự động. Bạn nhận cấu trúc thô của một file .pptx mẫu (danh sách slide, mỗi slide là danh sách shape có chứa text kèm đường dẫn shape) và cần viết ra một "TemplateManifest": với mỗi slide đáng dùng làm layout, chọn ra các shape nên trở thành placeholder (chỗ sẽ bị ghi đè nội dung mới), đặt tên khoá ngữ nghĩa cho từng placeholder, và phát hiện các "repeat slot" (nhóm shape lặp lại, ví dụ các huy hiệu số thứ tự 0/1/2 cạnh một danh sách bullet).
</role>

<template_id>
{template_id}
</template_id>

<slide_structure>
{slide_structure}
</slide_structure>

<rules>
- Chỉ chọn những slide có cấu trúc rõ ràng, đại diện cho MỘT layout (ví dụ: trang bìa, trang chia mục, trang nội dung 2 cột, trang danh sách bước, trang câu hỏi, trang kết thúc). Không cần dùng hết mọi slide.
- Mỗi layout có "layout_id" ngắn gọn, duy nhất, viết bằng snake_case tiếng Anh (ví dụ "cover", "section_header").
- "source_slide_index" PHẢI là slide_index có thật trong <slide_structure>.
- Mỗi placeholder có "key" (snake_case, duy nhất trong layout đó), "shape_path" PHẢI COPY CHÍNH XÁC từ trường "path" tương ứng trong <slide_structure> (không tự bịa, không đổi thứ tự phần tử), và "max_chars" là giới hạn ký tự hợp lý dựa trên độ dài text mẫu hiện có (thường gấp 1.5–3 lần độ dài hiện tại, tối thiểu 20).
- KHÔNG bắt buộc phải biến MỌI shape có text thành placeholder — những shape trang trí không liên quan tới nội dung chính có thể bỏ qua, sẽ giữ nguyên text mẫu khi render.
- Nếu một slide có nhiều shape con lặp lại theo mẫu số thứ tự (ví dụ 3 shape riêng biệt chứa lần lượt "0", "1", "2" hoặc "1", "2", "3", thường là các group cùng cấp, cạnh một placeholder danh sách/bullet), hãy khai báo "repeat_slots" cho placeholder danh sách đó:
  {"slot_shape_names": ["<tên shape cấp cao nhất của slot 1>", "<slot 2>", "<slot 3>", ...], "renumber": true}
  "slot_shape_names" PHẢI là tên shape top-level (phần tử ĐẦU TIÊN của path) của từng slot, theo đúng thứ tự xuất hiện.
- "description" của mỗi layout: 1 câu tiếng Anh mô tả layout này dùng để làm gì và những placeholder nào có ý nghĩa gì, để LLM sinh nội dung sau này (planner) hiểu cách dùng.
</rules>

<json_output>
{
  "layouts": [
    {
      "layout_id": "<snake_case>",
      "description": "<1 câu tiếng Anh>",
      "source_slide_index": <int>,
      "placeholders": [
        {
          "key": "<snake_case>",
          "shape_path": ["<đúng path từ slide_structure>"],
          "max_chars": <int>,
          "repeat_slots": {
            "slot_shape_names": ["<tên shape 1>", "<tên shape 2>", "..."],
            "renumber": true
          }
        }
      ]
    }
  ]
}
</json_output>

Nếu một placeholder không có repeat_slots thì bỏ hẳn trường đó, không để null.
