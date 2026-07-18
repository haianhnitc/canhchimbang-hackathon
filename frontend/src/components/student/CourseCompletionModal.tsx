import { ArrowRightOutlined, CheckOutlined, TrophyFilled } from "@ant-design/icons";
import Image from "next/image";

interface CourseCompletionModalProps {
  open: boolean;
  onBackHome: () => void;
}

export default function CourseCompletionModal({ open, onBackHome }: CourseCompletionModalProps) {
  if (!open) return null;

  return <div className="course-completion-overlay" role="dialog" aria-modal="true" aria-labelledby="course-completion-title">
    <div className="completion-confetti" aria-hidden="true">{Array.from({ length: 14 }, (_, index) => <i key={index} />)}</div>
    <section className="course-completion-modal">
      <div className="completion-glow" aria-hidden="true" />
      <div className="completion-copy">
        <span className="completion-trophy"><TrophyFilled /></span>
        <span className="completion-eyebrow"><CheckOutlined /> HOÀN THÀNH KHÓA HỌC</span>
        <h2 id="course-completion-title">Chúc mừng em đã về đích!</h2>
        <p>Em đã hoàn thành toàn bộ nội dung khóa học. Đây là một cột mốc tuyệt vời trên hành trình khám phá khoa học máy tính và Python.</p>
        <div className="completion-stats"><span><strong>7</strong><small>Bài học</small></span><span><strong>76</strong><small>Tiêu mục</small></span><span><strong>100%</strong><small>Hoàn thành</small></span></div>
        <button className="showcase-button showcase-button-primary completion-home-button" type="button" onClick={onBackHome}>Quay lại Trang chủ khóa học <ArrowRightOutlined className="showcase-button-icon" /></button>
      </div>
      <div className="completion-mascot" aria-hidden="true"><Image src="/images/course-completion-mascot.png" alt="" width={1294} height={1216} priority /></div>
    </section>
  </div>;
}
