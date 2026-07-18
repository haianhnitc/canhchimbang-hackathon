import { ArrowRightOutlined, DownOutlined, FileTextFilled, FileTextOutlined, ReadOutlined } from "@ant-design/icons";
import { useState } from "react";

const milestones = [
  {
    time: "04/06 - 01/08/2025",
    program: "Mở đơn đăng ký toàn quốc",
    description: "Học sinh trên cả nước có thể đăng ký tham gia khóa học CS 101 - Nhập môn Khoa học Máy tính với Python thông qua nền tảng LMS của STEAM for Vietnam.",
  },
  {
    time: "02/08 - 13/09/2025",
    program: "CS 101 - Nhập môn Khoa học Máy tính với Python",
    description: "Triển khai khóa học trực tuyến toàn quốc cho các bạn học sinh, cung cấp kiến thức nền tảng về Khoa học Máy tính và ngôn ngữ lập trình Python.",
  },
  {
    time: "13/09/2025",
    program: "Trình diễn dự án cá nhân và kết thúc khóa học",
    description: "Học sinh chuẩn bị và trình bày dự án của mình từ kiến thức và kỹ năng đã tích luỹ xuyên suốt khóa học.",
  },
] as const;

const instructors = [
  {
    name: "Nguyễn Minh Thiên",
    position: "Quản lý công nghệ tại một công ty khởi nghiệp ở Việt Nam",
    role: "Giảng viên",
    information: "Sau hơn 10 năm làm việc ở các công ty hàng đầu như Snap, Meta, Microsoft, Google và Uber, anh đang sử dụng vốn kinh nghiệm của mình để nâng cao mức sống của người Việt thông qua việc giải quyết vấn đề giáo dục và đẩy mạnh thể dục thể thao.",
  },
  {
    name: "Trần Thanh Quang",
    position: "Giám đốc Công nghệ (CTO) của công ty OTSAW, công ty hàng đầu về Robotics và Trí tuệ Nhân tạo tại Singapore",
    role: "Giảng viên",
    information: "Anh từng theo học 2 ngôi trường top đầu về công nghệ là Trường Đại học Quốc gia Singapore và Trường Đại học Stanford, Hoa Kỳ.",
  },
  {
    name: "Nguyễn Lê Trọng Đạt",
    position: "Kỹ sư phần mềm cho công ty B3Networks",
    role: "Giảng viên",
    information: "Cựu sinh viên chương trình Cử Nhân Tài Năng trường ĐH Khoa Học Tự Nhiên, đã từng làm việc tại công ty lớn như Zalo, với mong muốn đóng góp cho giáo dục, cũng như sự phát triển của khoa học công nghệ.",
  },
  {
    name: "Nguyễn Văn Tâm",
    position: "Kỹ sư AI tại một công ty khởi nghiệp của Hoa Kỳ",
    role: "Giảng viên",
    information: "Anh có hơn 10 năm kinh nghiệm làm việc tại các tập đoàn công nghệ lớn cũng như các công ty khởi nghiệp. Với mong muốn đóng góp cho sự phát triển của giáo dục nước nhà, anh luôn sẵn sàng chia sẻ kiến thức và kinh nghiệm của mình để hỗ trợ thế hệ trẻ Việt Nam.",
  },
  {
    name: "Phạm Phương Nam",
    position: "Nhà khoa học dữ liệu tại Schlumberger Technology Corporation",
    role: "Trưởng nhóm trợ giảng",
    information: "Nhà khoa học dữ liệu tại Schlumberger Technology Corporation, Houston, Texas.",
  },
] as const;

interface CourseIntroductionProps {
  onNext: () => void;
}

export default function CourseIntroduction({ onNext }: CourseIntroductionProps) {
  const [isOpen, setIsOpen] = useState(true);

  return (
    <main className="course-reading-panel">
      <header className="reading-page-header">
        <h1><FileTextOutlined aria-hidden="true" /> Tổng quan khóa học</h1>
        <button type="button" onClick={onNext}>Tiếp theo <ArrowRightOutlined aria-hidden="true" /></button>
      </header>
      <span className="reading-badge"><FileTextFilled aria-hidden="true" /> Bài đọc</span>

      <article className="reading-card">
        <button className="reading-card-toggle" type="button" onClick={() => setIsOpen(current => !current)} aria-expanded={isOpen}>
          <span className="reading-card-title"><span className="reading-card-icon"><ReadOutlined aria-hidden="true" /></span> Tổng quan khóa học</span>
          <span className={`reading-card-chevron ${isOpen ? "" : "-rotate-90"}`}><DownOutlined aria-hidden="true" /></span>
        </button>

        {isOpen && <div className="reading-content">
          <h2>TỔNG QUAN CHƯƠNG TRÌNH</h2>

          <section>
            <h3>a) Giới thiệu chung</h3>
            <p><strong>Khóa học CS 101 - Nhập môn khoa học máy tính với Python (Mùa hè 2025)</strong> cung cấp kiến thức nền tảng về Khoa học Máy tính và ngôn ngữ lập trình Python, kết hợp giữa lý thuyết và dự án thực hành cá nhân. Học sinh sẽ làm quen với tư duy tính toán, kỹ năng lập trình cơ bản, cũng như phát triển kỹ năng mềm (giao tiếp, làm việc nhóm, tư duy giải quyết vấn đề).</p>

            <h4>Các mốc thời gian quan trọng của chương trình</h4>
            <div className="reading-table-scroll">
              <table>
                <thead><tr><th>Thời gian</th><th>Chương trình</th><th>Mô tả ngắn gọn</th></tr></thead>
                <tbody>{milestones.map(item => <tr key={item.time}><td><strong>{item.time}</strong></td><td><strong>{item.program}</strong></td><td>{item.description}</td></tr>)}</tbody>
              </table>
            </div>

            <p className="more-information"><strong>Tìm hiểu thêm thông tin tại:</strong> <a href="https://www.steamforvietnam.org/courses/computer-science" target="_blank" rel="noreferrer">Trang chủ Chương trình</a></p>
          </section>

          <section>
            <h3>b) Giảng viên và cố vấn</h3>
            <p>Đội ngũ giảng viên là các kỹ sư phần mềm có nhiều năm kinh nghiệm trong những công ty công nghệ hàng đầu ở thung lũng Silicon và Việt Nam cùng nhiều quốc gia khác. Họ đều có đam mê mang giáo dục STEAM đẳng cấp quốc tế về cho người Việt Nam một cách hoàn toàn miễn phí, với hy vọng thế hệ Việt trẻ có khả năng cạnh tranh trên thị trường toàn cầu thông qua một nền tảng giáo dục STEAM vững chắc.</p>

            <div className="reading-table-scroll">
              <table className="instructor-table">
                <thead><tr><th>Họ và tên giảng viên</th><th>Chức vụ</th><th>Vai trò trong dự án</th><th>Thông tin giảng viên</th></tr></thead>
                <tbody>{instructors.map(instructor => <tr key={instructor.name}><td><strong>{instructor.name}</strong></td><td>{instructor.position}</td><td><strong>{instructor.role}</strong></td><td>{instructor.information}</td></tr>)}</tbody>
              </table>
            </div>
          </section>
        </div>}
      </article>
    </main>
  );
}
