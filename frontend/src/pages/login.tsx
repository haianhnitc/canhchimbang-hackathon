import { ArrowRightOutlined, MailOutlined, ReadOutlined, TeamOutlined, UserOutlined } from "@ant-design/icons";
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
          <section className="relative hidden flex-col justify-between overflow-hidden p-14 lg:flex">
            <div className="absolute -top-20 -left-20 size-80 rounded-full bg-[#dcd2ff]/60 blur-3xl" />
            <div className="relative z-10 flex items-center gap-3">
              <Image className="size-12 rounded-2xl shadow-[0_9px_24px_#715cf044]" src="/logo.png" alt="EduOne" width={128} height={128} priority />
              <span className="text-2xl font-extrabold tracking-[-.04em] text-[#2d3650]">EduOne</span>
            </div>
            <div className="relative z-10 max-w-xl pb-12">
              <span className="mb-5 inline-flex rounded-full border border-[#dacfff] bg-white/70 px-4 py-2 text-sm font-bold text-[var(--purple)] backdrop-blur">Học tập thông minh cùng AI</span>
              <h1 className="text-5xl leading-[1.12] font-bold tracking-[-.05em] text-[#28324a]">Mỗi bài học là một bước tiến mới.</h1>
              <p className="mt-6 max-w-lg text-lg leading-8 text-[#69758e]">Truy cập khóa học, theo dõi tiến độ và xây dựng hành trình học tập phù hợp với bạn.</p>
            </div>
            <Image className="absolute right-8 bottom-6 size-44 object-contain opacity-90 drop-shadow-[0_20px_20px_#7146ef2d]" src="/icon.webp" alt="" width={192} height={192} />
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
      </ConfigProvider>
    </>
  );
}
