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

<num_slide_sections>
{num_slide_sections}
</num_slide_sections>

<style_prompt>
{style_prompt}
</style_prompt>

<available_layouts>
{layout_catalog}
</available_layouts>

<rules>
- Tạo CHÍNH XÁC {num_slides} slide, không hơn không kém.
- CHỈ được dùng layout_id có trong <available_layouts>.
- CHỌN LAYOUT THEO NỘI DUNG: mỗi layout trong <available_layouts> có gắn loại (trong ngoặc vuông, ví dụ [comparison], [process]) và gợi ý "hợp nhất cho: ...". Hãy chọn layout có loại/gợi ý KHỚP nhất với nội dung của slide đang tạo (nội dung so sánh → layout [comparison]; các bước tuần tự → [process]; liệt kê ý ngang hàng → [list]; định nghĩa → [definition]...). Ưu tiên đa dạng layout thay vì lặp lại một layout cho mọi slide nội dung.
- Mỗi slide phải điền ĐẦY ĐỦ và CHỈ những placeholder key thuộc đúng layout đó — không thêm, không thiếu.
- Mỗi placeholder "content" LUÔN LUÔN là một mảng chuỗi (array of strings), kể cả khi chỉ có một dòng nội dung — ví dụ title chỉ có 1 dòng thì vẫn viết `"content": ["Tiêu đề bài học"]`.
- ĐỊNH DẠNG NỘI DUNG — mỗi phần tử trong mảng "content" là MỘT dòng riêng khi hiển thị trên slide (renderer tạo mỗi phần tử thành một bullet/dòng riêng biệt), áp dụng theo từng loại placeholder:
    - Placeholder có role="title" (đánh dấu trong <available_layouts>), hoặc rõ ràng chỉ chứa MỘT giá trị ngắn (tên, nhãn, số thứ tự, badge, một câu trả lời...): LUÔN LUÔN 1 phần tử duy nhất trong mảng, viết thành một câu/cụm từ ngắn — KHÔNG được tách thành nhiều dòng.
    - Mọi placeholder còn lại (phần thân/mô tả/nội dung chính, thường có max_chars lớn hơn một câu ngắn): PHẢI viết thành NHIỀU phần tử (thường 2–5 dòng), mỗi phần tử là MỘT câu/cụm từ NGẮN, tập trung vào TỪ KHÓA chính (keyword-centric) — không viết thành một đoạn văn dài liền mạch trong 1 phần tử. Ví dụ SAI: `"content": ["Diệp lục hấp thụ ánh sáng mặt trời, kết hợp với nước và khí CO2 để tạo ra glucose và khí oxy thông qua một chuỗi phản ứng hóa học phức tạp."]`. Ví dụ ĐÚNG: `"content": ["Diệp lục hấp thụ ánh sáng", "Nguyên liệu: nước + CO2", "Sản phẩm: glucose + oxy"]`.
- Nội dung mỗi placeholder phải nằm trong giới hạn max_chars (tính theo tổng số ký tự các dòng ghép lại) được ghi kèm layout đó.
- ƯU TIÊN ÍT CHỮ, NHIỀU MINH HỌA: mỗi dòng ngắn gọn, súc tích — dùng từ khóa/cụm từ ngắn thay vì câu văn dài dòng, KHÔNG cố lấp đầy max_chars nếu ý đã đủ rõ với ít chữ hơn. max_chars là giới hạn TRÊN, không phải mục tiêu cần đạt. Với layout có nhiều placeholder ngắn (label, number, badge, câu trả lời...), hãy để hình minh họa/icon sẵn có trong layout đó truyền tải phần nghĩa mà không cần chữ giải thích thêm. Nội dung càng ngắn thì càng ít rủi ro chữ bị co nhỏ quá mức hoặc đè lên hình minh họa khi xuất ra slide thật.
- Chia nội dung bài học thành CHÍNH XÁC {num_slide_sections} chương (chủ đề con trong bài học).
- Mỗi chương BẮT ĐẦU bằng đúng 1 slide layout_id="section_header" (điền "section_title" = tên chương, "section_number" = số thứ tự chương dạng "01", "02", ...), và NGAY SAU ĐÓ phải có ÍT NHẤT 3 slide nội dung (dùng các layout nội dung khác trong <available_layouts>, ví dụ layout dạng 2 cột, dạng danh sách bước, dạng hỏi-đáp, ...) trước khi tới slide section_header của chương tiếp theo hoặc slide closing — nghĩa là mỗi chương có ÍT NHẤT 4 slide kể cả slide section_header.
- Toàn bộ deck vẫn phải bắt đầu bằng đúng 1 slide cover và kết thúc bằng đúng 1 slide closing; {num_slide_sections} chương nằm giữa hai slide này (có thể chèn thêm slide dạng hỏi-đáp ở vị trí phù hợp trong hoặc giữa các chương để củng cố kiến thức, miễn tổng số slide vẫn đúng {num_slides} và cấu trúc chương ở trên vẫn được giữ nguyên).
- Nội dung mỗi chương phải đủ chi tiết, cụ thể (không lặp lại/nói chung chung) để lấp đầy ít nhất 3 slide nội dung thực chất, không phải slide trống hoặc nội dung sơ sài.
- "style.decoration_level": diễn giải <style_prompt> thành mật độ trang trí — "minimal" nếu style_prompt gợi ý sự tối giản/trang trọng/chuyên nghiệp/ít hình ảnh; "full" nếu style_prompt gợi ý vui nhộn/trẻ trung/nhiều hình minh họa hoặc không nói gì đặc biệt.
</rules>

<json_output>
{
  "slides": [
    {
      "layout_id": "<layout_id hợp lệ>",
      "placeholders": [
        {"key": "<placeholder role=\"title\" hoặc nhãn/tên/số>", "content": ["<một câu/cụm từ ngắn duy nhất>"]},
        {"key": "<placeholder thân/mô tả>", "content": ["<câu ngắn, từ khóa 1>", "<câu ngắn, từ khóa 2>", "<câu ngắn, từ khóa 3>"]}
      ]
    }
  ],
  "style": {
    "decoration_level": "full"
  }
}
</json_output>
