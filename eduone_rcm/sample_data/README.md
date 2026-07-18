# EduOne CS101 Sample Data

Bộ dữ liệu giả lập phục vụ MVP recommendation cho hackathon.

## Nguồn
- 20 câu hỏi đầu vào CS101:
  - Q01-Q16: hồ sơ, mục tiêu, điều kiện học và rủi ro.
  - Q17-Q20: tín hiệu chẩn đoán sơ bộ, confidence thấp (0.25).
- 7 file JSON bài học CS101:
  - Chuẩn hóa thành lesson_id L01-L07 và section_id Lxx_Syy.

## Các case recommendation
1. LP_ONBOARDING_START
2. PR_CURRENT_FIRST_ERROR
3. PR_REPEATED_MISCONCEPTION
4. PR_PREREQUISITE_GAP
5. PR_POST_REMEDIATION_CHECK
6. LP_NEXT_CORE_LESSON

## Các học viên demo
- S005: LP_ONBOARDING_START
- S002: PR_CURRENT_FIRST_ERROR
- S003: PR_REPEATED_MISCONCEPTION
- S006: PR_PREREQUISITE_GAP
- S001: PR_POST_REMEDIATION_CHECK
- S003 sau khi hoàn thành Bài 2: LP_NEXT_CORE_LESSON

## Quy tắc quan trọng
- Chỉ activity có review_status=APPROVED mới được recommend.
- Khảo sát tự khai không được coi là mastery chắc chắn.
- Q17-Q20 chỉ tạo tín hiệu khởi tạo với confidence=0.25.
- Mastery thật được cập nhật từ learning_events.
