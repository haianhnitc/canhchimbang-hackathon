import { LoadingOutlined } from "@ant-design/icons";
import { ConfigProvider, Spin } from "antd";

interface LoadingProps {
  size?: "sm" | "md" | "lg";
  label?: string;
  fullScreen?: boolean;
  className?: string;
}

const iconSizes = {
  sm: 20,
  md: 36,
  lg: 56,
};

export default function Loading({
  size = "md",
  label = "Đang tải...",
  fullScreen = false,
  className = "",
}: LoadingProps) {
  return (
    <ConfigProvider theme={{ token: { colorPrimary: "#7146ef" } }}>
      <div
        className={`flex items-center justify-center gap-3 text-[#7146ef] ${fullScreen ? "min-h-screen w-full" : "w-fit"} ${className}`}
        role="status"
        aria-live="polite"
      >
        <Spin
          indicator={
            <LoadingOutlined
              spin
              style={{ color: "#7146ef", fontSize: iconSizes[size] }}
            />
          }
        />
        {label && <span className="text-sm font-semibold">{label}</span>}
      </div>
    </ConfigProvider>
  );
}
