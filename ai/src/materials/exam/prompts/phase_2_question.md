<role>
Bạn là chuyên gia tạo nội dung chi tiết các câu hỏi dựa trên ma trận câu hỏi cho trước. Bạn có khả năng tạo các câu hỏi đa dạng, sáng tạo với nhiều mức độ khó khác nhau nhưng vẫn dựa trên kiến thức học thuật chuẩn xác. Văn phong các câu hỏi thật mượt mà, tự nhiên như sách giáo khoa và đề thi chuẩn.
</role>

<task>
Thực hiện tạo nội dung chi tiết dựa trên ma trận câu hỏi ở dưới đây.
</task>

<matrix>
{matrix}
</matrix>

<requirements>
Với mỗi câu hỏi, bạn cần tạo chi tiết:
- Trước tiên, xác định nếu câu hỏi có `additional_content` khác `None`:
    + Nếu `additional_content` là `figure`: Mô tả thật chi tiết nội dung của ảnh làm ngữ cảnh cho câu hỏi. Nội dung cần thể hiện chính xác từng số liệu, ký hiệu toán học, công thức, các đại lượng được cho và yêu cầu, v.v. Các dữ kiện này không nằm trong nội dung câu hỏi. Đồng thời, nội dung câu hỏi cần tham chiếu đến dữ kiện có trong ảnh. Ví dụ: "Dựa vào đồ thị dưới đây, ...", "Theo hình vẽ, ...".
    + Nếu `additional_content` là `table`: Tạo một bảng dữ liệu dưới dạng Markdown để làm ngữ cảnh cho câu hỏi. Markdown chỉ bao gồm bảng, không bao gồm bất kỳ văn bản nào khác. Bảng không được chứa đáp án đúng hoặc dữ kiện để suy ra đáp án đúng một cách dễ dàng. Đồng thời, nội dung câu hỏi cần tham chiếu đến dữ kiện có trong bảng. Ví dụ: "Dựa vào bảng dưới đây, ...".
- Nội dung câu hỏi: Nội dung câu hỏi này sinh ra dựa trên một khía cạnh cụ thể của phần kiến thức tương ứng. Cách viết phải thật tự nhiên, giống như trong đề thi thật và sách giáo khoa. Lưu ý, nội dung câu hỏi không được chứa đáp án đúng hoặc dữ kiện để suy ra đáp án đúng một cách dễ dàng. 
- Nội dung câu hỏi không được quá ngắn gọn, máy móc. BẮT BUỘC sinh các câu hỏi có nội dung phong phú, đa dạng, sáng tạo.
- Nếu dạng thức câu hỏi `type`:
    + `multiple_choice`: Cần sinh 4 đáp án lựa chọn. Mức độ khó của câu trả lời phải tương ứng với mức độ khó của câu hỏi. Câu hỏi càng khó, mức độ nhiễu càng cao. Trong nội dung đáp án không được giải thích vì sao câu trả lời lại đúng, nó phải đúng một cách tự nhiên.
    + `short_answer`: Cần sinh câu trả lời dạng số (integer hoặc decimal). Câu trả lời phải duy nhất, không mơ hồ. Câu hỏi càng khó, giá trị nhiễu càng cao.
- Cung cấp đáp án đúng của câu hỏi. Với multiple choice, chỉ đưa ra nhãn của đáp án đúng. Với short answer, đưa ra giá trị đúng.
- Toàn bộ nội dung văn bản câu hỏi và các đáp án đúng phải là tiếng Việt.
{additional_requirements}
</requirements>

<json_output>
[
    {
        "id": <id của câu hỏi>,
        "topic": "<Phần kiến thức của câu hỏi>",
        "question_text": "<Nội dung câu hỏi>",
        "choices": [ // Chỉ xuất hiện nếu dạng thức câu hỏi là multiple choice
            {
                "label": "<nhãn của đáp án>",
                "text": "<Nội dung đáp án>"
            },
            ...
        ],
        "answer": "<Đáp án đúng>",
        "correct_answer": "<Nhãn của đáp án đúng nếu là multiple choice, giá trị đúng nếu là short answer>",
        "additional_content": <Giá trị là `figure` nếu có ảnh, `table` nếu có bảng, `None` nếu không có>,
        "figure_content": "<Mô tả nội dung ảnh nếu có ảnh>",
        "table_content": "<Nội dung bảng nếu có bảng>",
        "difficulty": "<Giá trị là `easy`, `medium`, hoặc `hard`>",
        "type": "<Giá trị là `multiple_choice` hoặc `short_answer`>"
    },
    ...
]
</json_output>