import { CheckOutlined, PlayCircleOutlined } from "@ant-design/icons";
import MascotIcon from "./MascotIcon";

const liveSessions = [
  { number: 1, date: "12/04/2026", title: "Unlocking AI" },
  { number: 2, date: "10/05/2026", title: "AI Essentials for Everyone – AI cho người mới bắt đầu" },
  { number: 3, date: "17/05/2026", title: "Advanced: AI-Driven Reporting – Phân tích và viết báo cáo với GenAI" },
  { number: 4, date: "24/05/2026", title: "AI & Automation – Workflow & AI Agents" },
  { number: 5, date: "31/05/2026", title: "AI Game Lab – Tạo game học tập và thu thập dữ liệu" },
] as const;

export default function LiveSessions() {
  return (
    <main className="live-sessions-panel">
      <h1>Phiên học trực tuyến (Office Hours)</h1>

      <section className="live-session-notice">
        <div className="live-session-mascot"><MascotIcon /></div>
        <div>
          <p>Chào mừng bạn đến với các Phiên học trực tuyến (Office Hours) thuộc chương trình AI for Impact:</p>
          <ul>
            <li>Hoàn thành ít nhất 1 bài quiz của một buổi học trực tuyến để đáp ứng tiêu chí Phiên học trực tuyến — một trong 4 điều kiện bắt buộc để nhận chứng nhận.</li>
            <li>Thưởng giờ học: Mỗi quiz hoàn thành được cộng thêm 4 giờ học vào thời gian tích lũy. Hoàn thành 2 quiz = +8 giờ tổng cộng.</li>
          </ul>
        </div>
      </section>

      <section className="live-session-grid" aria-label="Danh sách phiên học trực tuyến">
        {liveSessions.map(session => (
          <article className="live-session-card" key={session.number}>
            <div className="live-session-card-body">
              <div className="live-session-meta">
                <span className="session-number">Buổi {session.number}</span>
                <span className="session-separator" aria-hidden="true" />
                <time dateTime={session.date.split("/").reverse().join("-")}>{session.date}</time>
                <span className="session-complete" aria-label="Đã hoàn thành"><CheckOutlined aria-hidden="true" /></span>
              </div>
              <h2>{session.title}</h2>
            </div>
            <div className="live-session-actions">
              <button type="button" className="watch-button"><PlayCircleOutlined aria-hidden="true" /> Xem video</button>
              <button type="button" className="quiz-button">Làm quiz</button>
            </div>
          </article>
        ))}
      </section>
    </main>
  );
}
