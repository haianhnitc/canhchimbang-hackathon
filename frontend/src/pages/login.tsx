import { ArrowRightOutlined, CheckCircleFilled, MailOutlined, ReadOutlined, RiseOutlined, SafetyCertificateOutlined, TeamOutlined, UserOutlined } from "@ant-design/icons";
import { Alert, Button, ConfigProvider, Input } from "antd";
import Head from "next/head";
import Image from "next/image";
import { useRouter } from "next/router";
import { useState } from "react";
import type { FormEvent } from "react";
import { getDashboardPath, useAuth } from "@/src/auth/AuthContext";
import type { UserRole } from "@/src/auth/AuthContext";

export default function LoginPage() {
  const router = useRouter();
  const { authenticateWithEmail } = useAuth();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [role, setRole] = useState<UserRole>("student");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState("");

  const submitLogin = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");

    const normalizedName = name.trim();
    const normalizedEmail = email.trim().toLowerCase();
    if (!normalizedName || !normalizedEmail) {
      setError("Vui lòng nhập đầy đủ họ tên và email.");
      return;
    }

    setIsSubmitting(true);
    try {
      const user = await authenticateWithEmail(
        { email: normalizedEmail, name: normalizedName },
        role,
      );
      await router.push(getDashboardPath(user.role));
    } catch (caughtError) {
      setError(caughtError instanceof Error ? caughtError.message : "Xác thực thất bại. Vui lòng thử lại.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <>
      <Head><title>Đăng nhập · EduOne</title></Head>
      <ConfigProvider theme={{ token: { colorPrimary: "#7146ef", borderRadius: 12, fontFamily: "inherit" } }}>
        <main className="relative grid min-h-screen overflow-hidden bg-[radial-gradient(circle_at_20%_15%,#ffffff_0,transparent_28%),radial-gradient(circle_at_80%_85%,#f4cfff_0,transparent_30%),linear-gradient(145deg,#f4f7ff,#fff3fb)] lg:grid-cols-[1.05fr_.95fr]">
          <section className="relative hidden min-h-screen flex-col overflow-hidden border-r border-white/70 px-10 py-9 lg:flex xl:px-14 xl:py-11">
            <div className="login-ambient login-ambient-one" aria-hidden="true" />
            <div className="login-ambient login-ambient-two" aria-hidden="true" />

            <div className="relative z-20 flex items-center gap-3">
              <Image className="size-12 rounded-2xl shadow-[0_9px_24px_#715cf044]" src="/logo.png" alt="EduOne" width={128} height={128} priority />
              <div>
                <span className="block text-2xl font-extrabold tracking-[-.04em] text-[#2d3650]">EduOne</span>
                <small className="block text-[10px] font-bold tracking-[.18em] text-[#8d83a7]">LEARN · GROW · IMPACT</small>
              </div>
            </div>

            <div className="relative z-20 mt-10 max-w-[650px] xl:mt-14">
              <span className="mb-4 inline-flex items-center gap-2 rounded-full border border-[#d8ccff] bg-white/75 px-4 py-2 text-xs font-bold text-[var(--purple)] shadow-[0_8px_24px_#7146ef10] backdrop-blur">
                <span className="size-2 animate-pulse rounded-full bg-[#7b4deb]" /> HỌC TẬP VÀ GIẢNG DẠY THÔNG MINH CÙNG AI
              </span>
              <h1 className="max-w-[650px] text-[40px] leading-[1.08] font-extrabold tracking-[-.055em] text-[#28324a] xl:text-[52px]">
                Hành trình học tập và giảng dạy <span className="bg-gradient-to-r from-[#7146ef] via-[#9864eb] to-[#35b7c8] bg-clip-text text-transparent">được thiết kế cho bạn.</span>
              </h1>
              <p className="mt-5 max-w-[540px] text-[15px] leading-7 text-[#69758e] xl:text-base">Khám phá bài học phù hợp, theo dõi từng cột mốc và tiến gần hơn đến mục tiêu của bạn mỗi ngày.</p>
            </div>

            <div className="relative z-20 mt-7 grid max-w-[620px] grid-cols-3 gap-3">
              <div className="rounded-2xl border border-white/90 bg-white/60 p-3 shadow-[0_12px_35px_#5b4e830d] backdrop-blur-md">
                <ReadOutlined className="text-lg !text-[#7146ef]" />
                <strong className="mt-2 block text-xs text-[#3f4b63]">Lộ trình cá nhân</strong>
              </div>
              <div className="rounded-2xl border border-white/90 bg-white/60 p-3 shadow-[0_12px_35px_#5b4e830d] backdrop-blur-md">
                <RiseOutlined className="text-lg !text-[#28aebe]" />
                <strong className="mt-2 block text-xs text-[#3f4b63]">Tiến độ rõ ràng</strong>
              </div>
              <div className="rounded-2xl border border-white/90 bg-white/60 p-3 shadow-[0_12px_35px_#5b4e830d] backdrop-blur-md">
                <SafetyCertificateOutlined className="text-lg !text-[#ed8a65]" />
                <strong className="mt-2 block text-xs text-[#3f4b63]">Kỹ năng thực tế</strong>
              </div>
            </div>

            <div className="relative z-10 mt-7 min-h-[250px] flex-1 xl:min-h-[290px]">
              <div className="login-orbit login-orbit-one" aria-hidden="true" />
              <div className="login-orbit login-orbit-two" aria-hidden="true" />
              <div className="login-mascot-card absolute right-[-12px] bottom-[-82px] aspect-[1.06] w-[min(65%,420px)] xl:bottom-[-96px] xl:w-[min(63%,480px)]">
                <span className="absolute inset-[13%] rounded-full bg-[radial-gradient(circle,#b9a7ff55_0%,#8de5e733_48%,transparent_72%)] blur-xl" aria-hidden="true" />
                <Image className="relative h-full w-full object-contain drop-shadow-[0_28px_28px_#6655a43d]" src="/images/course-completion-mascot.png" alt="Linh vật EduOne đồng hành cùng người học" width={1294} height={1216} priority sizes="(min-width: 1280px) 480px, 40vw" />
              </div>
              <div className="login-achievement-card absolute bottom-5 left-0 flex items-center gap-3 rounded-2xl border border-white bg-white/90 p-3 pr-5 shadow-[0_18px_45px_#55478325] backdrop-blur-md xl:bottom-8 xl:left-4">
                <span className="grid size-10 place-items-center rounded-xl bg-[#eee8ff] text-[#7146ef]"><CheckCircleFilled /></span>
                <span><small className="block text-[9px] font-bold tracking-[.12em] text-[#9b91ad]">TIẾP TỤC PHÁT TRIỂN</small><strong className="mt-0.5 block text-sm text-[#3f4b63]">Mỗi ngày một bước tiến</strong></span>
              </div>
            </div>
          </section>

          <section className="relative z-10 flex items-center justify-center px-5 py-10 sm:px-10">
            <div className="w-full max-w-[500px] rounded-[28px] border border-white/90 bg-white/85 p-6 shadow-[0_28px_80px_#5547831c] backdrop-blur-xl sm:p-10">
              <div className="mb-8 flex items-center gap-3 lg:hidden">
                <Image className="size-11 rounded-xl" src="/logo.png" alt="EduOne" width={128} height={128} priority />
                <span className="text-xl font-extrabold text-[#2d3650]">EduOne</span>
              </div>
              <h2 className="text-3xl font-bold tracking-[-.04em] text-[#28324a]">Chào mừng trở lại!</h2>
              <p className="mt-2 text-sm leading-6 text-[#72809a]">Nhập email, họ tên và chọn vai trò để tiếp tục.</p>

              <form className="mt-8 space-y-5" onSubmit={submitLogin}>
                <label className="block">
                  <span className="mb-2 block text-sm font-semibold text-[#47536b]">Họ và tên</span>
                  <Input size="large" prefix={<UserOutlined className="text-[#9a8fc1]" />} placeholder="Nguyễn Văn An" value={name} onChange={event => setName(event.target.value)} autoComplete="name" required />
                </label>
                <label className="block">
                  <span className="mb-2 block text-sm font-semibold text-[#47536b]">Email</span>
                  <Input size="large" type="email" prefix={<MailOutlined className="text-[#9a8fc1]" />} placeholder="ban@vidu.com" value={email} onChange={event => setEmail(event.target.value)} autoComplete="email" required />
                </label>

                <div>
                  <span className="mb-3 block text-sm font-semibold text-[#47536b]">Bạn tham gia với vai trò</span>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <Button className={`!h-auto !justify-start !rounded-2xl !p-4 !text-left ${role === "student" ? "!border-[#7146ef] !bg-[#f5f1ff]" : "!border-[#e7e1f8] !bg-[#faf9ff]"}`} type="default" htmlType="button" onClick={() => setRole("student")} icon={<ReadOutlined className="text-lg !text-[#7146ef]" />}>
                      <span><strong className="block text-[#354159]">Học sinh</strong><small className="text-[#7a859b]">Tham gia và học khóa học</small></span>
                    </Button>
                    <Button className={`!h-auto !justify-start !rounded-2xl !p-4 !text-left ${role === "teacher" ? "!border-[#7146ef] !bg-[#f5f1ff]" : "!border-[#e7e1f8] !bg-[#faf9ff]"}`} type="default" htmlType="button" onClick={() => setRole("teacher")} icon={<TeamOutlined className="text-lg !text-[#7146ef]" />}>
                      <span><strong className="block text-[#354159]">Giáo viên</strong><small className="text-[#7a859b]">Tạo và quản lý khóa học</small></span>
                    </Button>
                  </div>
                </div>

                {error && <Alert type="error" showIcon title={error} />}
                <Button className="!mt-6 !h-12 !font-bold !shadow-[0_10px_24px_#7146ef35]" type="primary" htmlType="submit" size="large" block loading={isSubmitting}>
                  Đăng nhập <ArrowRightOutlined />
                </Button>
              </form>

              <p className="mt-6 text-center text-xs leading-5 text-[#98a1b3]">Access token được lưu trên thiết bị sau khi xác thực thành công.</p>
            </div>
          </section>
        </main>
        <style jsx global>{`
          .login-ambient {
            position: absolute;
            border-radius: 999px;
            pointer-events: none;
            filter: blur(12px);
          }
          .login-ambient-one {
            width: 360px;
            height: 360px;
            top: -150px;
            left: -130px;
            background: rgba(192, 175, 255, .52);
            animation: login-ambient-drift 9s ease-in-out infinite;
          }
          .login-ambient-two {
            width: 300px;
            height: 300px;
            right: -100px;
            bottom: 4%;
            background: rgba(159, 237, 242, .42);
            animation: login-ambient-drift 11s ease-in-out -3s infinite reverse;
          }
          .login-mascot-card {
            transform: rotate(2deg);
            animation: login-mascot-float 5s ease-in-out infinite;
          }
          .login-achievement-card {
            animation: login-card-float 4s ease-in-out -1s infinite;
          }
          .login-orbit {
            position: absolute;
            right: 8%;
            bottom: -35%;
            border: 1px solid rgba(113, 70, 239, .18);
            border-radius: 50%;
            pointer-events: none;
            animation: login-orbit-spin 18s linear infinite;
          }
          .login-orbit::after {
            content: "";
            position: absolute;
            top: 12%;
            left: 10%;
            width: 9px;
            height: 9px;
            border-radius: 50%;
            background: #8b62ef;
            box-shadow: 0 0 18px rgba(113, 70, 239, .55);
          }
          .login-orbit-one { width: 430px; height: 430px; }
          .login-orbit-two {
            width: 350px;
            height: 350px;
            right: 13%;
            bottom: -27%;
            animation-direction: reverse;
            animation-duration: 14s;
          }
          @keyframes login-mascot-float {
            0%, 100% { transform: translateY(0) rotate(2deg); }
            50% { transform: translateY(-12px) rotate(-.5deg); }
          }
          @keyframes login-card-float {
            0%, 100% { transform: translateY(0); }
            50% { transform: translateY(-7px); }
          }
          @keyframes login-ambient-drift {
            0%, 100% { transform: translate3d(0, 0, 0) scale(1); }
            50% { transform: translate3d(24px, 18px, 0) scale(1.08); }
          }
          @keyframes login-orbit-spin { to { transform: rotate(360deg); } }
          @media (prefers-reduced-motion: reduce) {
            .login-ambient, .login-mascot-card, .login-achievement-card, .login-orbit { animation: none !important; }
          }
        `}</style>
      </ConfigProvider>
    </>
  );
}
