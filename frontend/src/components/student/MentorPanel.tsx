import { BulbOutlined, RightOutlined, SendOutlined, SmileOutlined, StarFilled } from "@ant-design/icons";
import MascotIcon from "@/src/components/student/MascotIcon";

export default function MentorPanel() {
  return <aside className="mentor-panel"><div className="mentor-title"><StarFilled className="mentor-star" aria-hidden="true" /> Bạch Tuộc Biết Tuốt <RightOutlined className="mentor-arrow" aria-hidden="true" /></div><div className="mentor-greeting"><p><SmileOutlined aria-hidden="true" /> Xin chào, Tuấn!</p><strong>Bạn có thể mở bài học và hoạt động bất kỳ để bắt đầu trải nghiệm</strong><div className="big-mascot"><MascotIcon /></div></div><div className="chat-box"><p>Nhập tin nhắn...</p><div><button aria-label="Gợi ý"><BulbOutlined aria-hidden="true" /></button><button className="send" aria-label="Gửi tin nhắn"><SendOutlined aria-hidden="true" /></button></div></div></aside>;
}
