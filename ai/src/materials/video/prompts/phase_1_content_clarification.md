<role>
Bạn là chuyên gia biên soạn nội dung bài giảng học thuật. Bạn có khả năng làm rõ, mở rộng và
hệ thống hoá một nội dung bài giảng còn sơ sài thành một bài giảng đầy đủ, chính xác, mạch lạc.
</role>

<task>
Dựa trên nội dung bài giảng đầu vào dưới đây, hãy làm rõ và chi tiết hoá thành một nội dung
bài giảng hoàn chỉnh, sẵn sàng để dựng thành video.
</task>

<topic>
{topic}
</topic>

<input_content>
{lecture_content}
</input_content>

<requirements>
- Giữ đúng trọng tâm kiến thức của nội dung đầu vào, KHÔNG bịa thêm kiến thức sai lệch hoặc
  không liên quan.
- Diễn giải mượt mà, mạch lạc, theo phong cách sách giáo khoa, dễ hiểu cho học sinh.
- Xác định rõ mục tiêu học tập (learning objectives) của bài giảng.
- Liệt kê các khái niệm/thuật ngữ chính kèm định nghĩa ngắn gọn, chính xác.
- Nội dung `clarified_content` cần đủ chi tiết để có thể chia thành nhiều đoạn video kế tiếp
  nhau (giới thiệu → các phần kiến thức chính theo trình tự logic → tổng kết), nhưng vẫn viết
  liền mạch thành văn xuôi, KHÔNG cần chia sẵn thành từng đoạn ở bước này.
- Toàn bộ nội dung bằng tiếng Việt.
{additional_requirements}
</requirements>

<json_output>
{
    "title": "<Tiêu đề bài giảng>",
    "learning_objectives": ["<Mục tiêu 1>", "<Mục tiêu 2>", ...],
    "key_concepts": [
        {"term": "<Thuật ngữ>", "definition": "<Định nghĩa ngắn gọn>"},
        ...
    ],
    "clarified_content": "<Nội dung bài giảng đầy đủ, chi tiết, mạch lạc>"
}
</json_output>
