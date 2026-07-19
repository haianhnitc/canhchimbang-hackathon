import { CheckOutlined, PlayCircleOutlined } from "@ant-design/icons";
import { useState } from "react";
import { readCoursePresentation } from "@/src/data/student/coursePresentationStorage";
import MascotIcon from "./MascotIcon";

function formatSessionDate(date: string) {
  if (!date) return "Chưa đặt lịch";
  const [year, month, day] = date.split("-");
  return year && month && day ? `${day}/${month}/${year}` : date;
}

export default function LiveSessions() {
  const [presentation] = useState(readCoursePresentation);
  return (
    <main className="live-sessions-panel">
      <h1>{presentation.live.title}</h1>

      <section className="live-session-notice">
        <div className="live-session-mascot"><MascotIcon /></div>
        <div>
          <p>{presentation.live.introduction}</p>
          <ul>
            {presentation.live.requirements.map((requirement, index) => <li key={`${requirement}-${index}`}>{requirement}</li>)}
          </ul>
        </div>
      </section>

      <section className="live-session-grid" aria-label="Danh sách phiên học trực tuyến">
        {presentation.live.sessions.map((session, index) => (
          <article className="live-session-card" key={session.id}>
            <div className="live-session-card-body">
              <div className="live-session-meta">
                <span className="session-number">Buổi {index + 1}</span>
                <span className="session-separator" aria-hidden="true" />
                <time dateTime={session.date}>{formatSessionDate(session.date)}</time>
                <span className="session-complete" aria-label="Đã hoàn thành"><CheckOutlined aria-hidden="true" /></span>
              </div>
              <h2>{session.title}</h2>
            </div>
            <div className="live-session-actions">
              {session.videoUrl ? <a href={session.videoUrl} target="_blank" rel="noreferrer" className="watch-button"><PlayCircleOutlined aria-hidden="true" /> Xem video</a> : <button type="button" className="watch-button" disabled><PlayCircleOutlined aria-hidden="true" /> Chưa có video</button>}
              {session.quizUrl ? <a href={session.quizUrl} target="_blank" rel="noreferrer" className="quiz-button">Làm quiz</a> : <button type="button" className="quiz-button" disabled>Quiz sắp có</button>}
            </div>
          </article>
        ))}
      </section>
    </main>
  );
}
