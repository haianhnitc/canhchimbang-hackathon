import { ArrowUpOutlined, ClockCircleOutlined, EditOutlined, PieChartOutlined, RobotOutlined, SafetyCertificateOutlined, SearchOutlined, TrophyOutlined, VideoCameraOutlined } from "@ant-design/icons";
import { learningOutcomes } from "@/src/data/student/mockData";
import CourseArtwork from "./CourseArtwork";

const outcomeIcons = [SafetyCertificateOutlined, SearchOutlined, VideoCameraOutlined, PieChartOutlined, RobotOutlined];

export default function CourseOverview() {
  return (
    <main className="overview-panel">
      <section className="overview-hero">
        <div className="hero-copy">
          <span className="ai-badge"><RobotOutlined aria-hidden="true" /> Tạo ra bởi AI</span><h1>Nhà báo 4.0: Làm chủ nội dung trong kỷ nguyên AI</h1><p>AI for Impact</p>
          <div className="course-stats"><div><span>Khối lượng</span><b>5 bài học</b></div><div><span>Thời lượng</span><b>4 tuần</b></div></div>
          <div className="partner-line"><span>Được tài trợ bởi <b>avpn</b></span><span>Với sự hỗ trợ từ <b>Google.org</b></span></div>
          <div className="continue-bar"><button>Tiếp tục học <ArrowUpOutlined className="rotate-45" aria-hidden="true" /></button><span>Bài học: <b>1.1. AI và những xu hướng trong lĩnh v...</b></span></div>
        </div>
        <div className="hero-art"><CourseArtwork kind="news" /><div className="hero-timer"><span><ClockCircleOutlined aria-hidden="true" /> Thời gian học</span><b>04 : 00</b></div></div>
      </section>
      <section className="intro-section">
        <h2><span><EditOutlined aria-hidden="true" /></span> Giới thiệu khóa học</h2><p>Ứng dụng AI để phân tích đa phương tiện, tối ưu sản xuất nội dung và kiểm chứng thông tin.</p>
        <div className="outcome-grid">{learningOutcomes.map((text, index) => { const OutcomeIcon = outcomeIcons[index]; return <article key={text}><div className={`outcome-icon c${index}`}><OutcomeIcon aria-hidden="true" /></div><p>{text}</p></article>; })}</div>
        <h2 className="graduation-title"><span><TrophyOutlined aria-hidden="true" /></span> Điều kiện tốt nghiệp</h2>
      </section>
    </main>
  );
}
