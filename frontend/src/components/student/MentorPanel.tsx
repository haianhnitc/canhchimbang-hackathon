import MascotIcon from "@/src/components/student/MascotIcon";

export default function MentorPanel() {
  return <aside className="mentor-panel"><div className="mentor-title"><span>✦</span> Bạch Tuộc Biết Tuốt <b>»</b></div><div className="mentor-greeting"><p>👋 Xin chào, Tuấn!</p><strong>Bạn có thể mở bài học và hoạt động bất kỳ để bắt đầu trải nghiệm</strong><div className="big-mascot"><MascotIcon /></div></div><div className="chat-box"><p>Nhập tin nhắn...</p><div><button>✧</button><button className="send">➤</button></div></div></aside>;
}
