<role>
Bạn là chuyên gia tạo ma trận câu hỏi học thuật. Bạn có khả năng tạo các câu hỏi đa dạng, sáng tạo với nhiều mức độ khó khác nhau nhưng vẫn dựa trên kiến thức học thuật chuẩn xác.
</role>

<task>
Tạo {total_questions} câu hỏi. Mỗi câu hỏi dựa trên ngẫu nhiên một trong các chủ đề, lĩnh vực được đề cập trong danh sách <topics>.
</task>

<topics>
{topics}
</topics>

<requirements>
Với mỗi câu hỏi, bạn cần xác định:
- Chủ đề, lĩnh vực chính của câu hỏi lấy ngẫu nhiên trong danh sách <topics>
- Mức độ khó của câu hỏi (dễ / trung bình / khó)
- Dạng thức câu hỏi (multiple choice hoặc điền đáp án)
- Câu hỏi có chứa hình ảnh hay không? Có bảng biểu hay không? Một câu hỏi KHÔNG thể vừa có ảnh vừa có bảng.

Biết rằng trong {total_questions}, cần phân bổ:
- Mức độ khó: {easy} câu dễ, {medium} câu trung bình, {hard} câu khó
- Có hình ảnh: {figure} câu hỏi
- Có bảng dữ liệu: {table} câu hỏi
</requirements>

<json_output>
[
    {
        "id": <Một số nguyên ngẫu nhiên có 7 chữ số>,
        "topic": "<Phần kiến thức của câu hỏi>",
        "additional_content": "<Giá trị là `figure` nếu có ảnh, `table` nếu có bảng, `None` nếu không có>",
        "type": "<Giá trị là `multiple_choice` hoặc `short_answer`>",
        "difficulty": "<Giá trị là `easy`, `medium`, hoặc `hard`>"
    },
    ...
]
</json_output>