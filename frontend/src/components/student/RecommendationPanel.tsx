import {
  BulbOutlined,
  CalendarOutlined,
  CheckOutlined,
  CloseOutlined,
  ClockCircleOutlined,
  FlagOutlined,
  RocketOutlined,
  UserOutlined,
} from "@ant-design/icons";
import type { RecommendationData } from "@/src/data/student/courseProgressStorage";
import MascotIcon from "./MascotIcon";

interface RecommendationPanelProps {
  recommendation: RecommendationData;
  userName: string;
  onClose: () => void;
}

function formatNumber(value: number) {
  return new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 1 }).format(value);
}

export default function RecommendationPanel({ recommendation, userName, onClose }: RecommendationPanelProps) {
  const hasStats = recommendation.weekly_study_hours || recommendation.estimated_completion_weeks || recommendation.study_plan.length > 0;

  return (
    <section className="recommendation-panel" role="dialog" aria-modal="false" aria-label="Lộ trình học tập cá nhân hóa">
      <header className="recommendation-panel-header">
        <div className="recommendation-panel-identity">
          <span className="recommendation-panel-mascot"><MascotIcon /></span>
          <span>
            <small>AI LEARNING MENTOR</small>
            <strong>Lộ trình dành riêng cho {userName}</strong>
          </span>
        </div>
        <button type="button" onClick={onClose} aria-label="Đóng lộ trình học tập"><CloseOutlined /></button>
      </header>

      <div className="recommendation-panel-scroll">
        <section className="recommendation-profile-card">
          <div className="recommendation-section-title">
            <span><UserOutlined /></span>
            <div><small>PHÂN TÍCH TỪ KHẢO SÁT</small><h2>Hồ sơ học tập của em</h2></div>
          </div>
          <p>{recommendation.learner_profile || "Lộ trình đã được cá nhân hóa dựa trên câu trả lời khảo sát của em."}</p>
          {recommendation.focus_topics.length > 0 && (
            <div className="recommendation-focus-topics">
              <span>Chủ đề em quan tâm</span>
              <div>{recommendation.focus_topics.map(topic => <strong key={topic}>#{topic}</strong>)}</div>
            </div>
          )}
        </section>

        {hasStats && (
          <div className="recommendation-stats">
            {recommendation.weekly_study_hours && <article><span><ClockCircleOutlined /></span><div><strong>{formatNumber(recommendation.weekly_study_hours)} giờ</strong><small>Mỗi tuần</small></div></article>}
            {recommendation.estimated_completion_weeks && <article><span><CalendarOutlined /></span><div><strong>{formatNumber(recommendation.estimated_completion_weeks)} tuần</strong><small>Dự kiến hoàn thành</small></div></article>}
            {recommendation.study_plan.length > 0 && <article><span><FlagOutlined /></span><div><strong>{recommendation.study_plan.length} chặng</strong><small>Trong lộ trình</small></div></article>}
          </div>
        )}

        {recommendation.study_plan.length > 0 && (
          <section className="recommendation-content-section">
            <div className="recommendation-content-heading">
              <span><BulbOutlined /></span>
              <div><small>LỘ TRÌNH ĐỀ XUẤT</small><h2>Kế hoạch học tập</h2></div>
            </div>
            <div className="recommendation-roadmap">
              {recommendation.study_plan.map((stage, index) => (
                <article className="recommendation-stage" key={`${stage.stage}-${index}`}>
                  <span className="recommendation-stage-number">{index + 1}</span>
                  <div className="recommendation-stage-card">
                    <header>
                      <h3>{stage.stage || `Chặng ${index + 1}`}</h3>
                      {stage.duration_weeks > 0 && <span>{stage.duration_weeks} tuần</span>}
                    </header>
                    {stage.goal && <p><FlagOutlined /> <span><strong>Mục tiêu:</strong> {stage.goal}</span></p>}
                    {stage.topics.length > 0 && <ul>{stage.topics.map(topic => <li key={topic}><CheckOutlined /> <span>{topic}</span></li>)}</ul>}
                  </div>
                </article>
              ))}
            </div>
          </section>
        )}

        {recommendation.recommended_projects.length > 0 && (
          <section className="recommendation-content-section recommendation-project-section">
            <div className="recommendation-content-heading">
              <span><RocketOutlined /></span>
              <div><small>HỌC QUA SẢN PHẨM</small><h2>Dự án phù hợp với em</h2></div>
            </div>
            <div className="recommendation-projects">
              {recommendation.recommended_projects.map((project, index) => (
                <article key={project}><span>{String(index + 1).padStart(2, "0")}</span><p>{project}</p></article>
              ))}
            </div>
          </section>
        )}
      </div>
    </section>
  );
}
