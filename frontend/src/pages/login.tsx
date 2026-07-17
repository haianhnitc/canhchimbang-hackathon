import { ArrowRightOutlined, CheckCircleFilled, LockOutlined, UserOutlined } from "@ant-design/icons";
import { Alert, Button, ConfigProvider, Input } from "antd";
import Head from "next/head";
import Image from "next/image";
import { useRouter } from "next/router";
import { useState } from "react";
import type { FormEvent } from "react";
import { demoAccounts, getDashboardPath, useAuth } from "@/src/auth/AuthContext";

export default function LoginPage() {
  const router = useRouter();
  const { login } = useAuth();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");

  const submitLogin = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const authenticatedUser = login(username, password);
    if (!authenticatedUser) {
      setError("Tài khoản hoặc mật khẩu không đúng.");
      return;
    }

    setError("");
    void router.push(getDashboardPath(authenticatedUser.role));
  };

  const chooseDemoAccount = (account: (typeof demoAccounts)[number]) => {
    setUsername(account.username);
    setPassword(account.password);
    setError("");
  };

  return (
    <>
      <Head><title>EduOne</title></Head>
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
              <p className="mt-2 text-sm leading-6 text-[#72809a]">Đăng nhập bằng tài khoản học sinh hoặc giáo viên.</p>

              <form className="mt-8 space-y-5" onSubmit={submitLogin}>
                <label className="block">
                  <span className="mb-2 block text-sm font-semibold text-[#47536b]">Tài khoản</span>
                  <Input size="large" prefix={<UserOutlined className="text-[#9a8fc1]" />} placeholder="Nhập tài khoản" value={username} onChange={event => setUsername(event.target.value)} autoComplete="username" />
                </label>
                <label className="block">
                  <span className="mb-2 block text-sm font-semibold text-[#47536b]">Mật khẩu</span>
                  <Input.Password size="large" prefix={<LockOutlined className="text-[#9a8fc1]" />} placeholder="Nhập mật khẩu" value={password} onChange={event => setPassword(event.target.value)} autoComplete="current-password" />
                </label>
                {error && <Alert type="error" showIcon message={error} />}
                <Button className="!mt-6 !h-12 !font-bold !shadow-[0_10px_24px_#7146ef35]" type="primary" htmlType="submit" size="large" block>
                  Đăng nhập <ArrowRightOutlined />
                </Button>
              </form>

              <div className="my-7 flex items-center gap-3 text-xs font-semibold text-[#9aa4b7] before:h-px before:flex-1 before:bg-[#e8e5f2] after:h-px after:flex-1 after:bg-[#e8e5f2]">TÀI KHOẢN DEMO</div>
              <div className="grid gap-3 sm:grid-cols-2">
                {demoAccounts.map(account => (
                  <button className="group rounded-2xl border border-[#e7e1f8] bg-[#faf9ff] p-4 text-left transition duration-300 hover:-translate-y-0.5 hover:border-[#cfc0ff] hover:bg-[#f5f1ff]" type="button" key={account.role} onClick={() => chooseDemoAccount(account)}>
                    <span className="flex items-center justify-between font-bold text-[#354159]">{account.label}<CheckCircleFilled className="text-[#cfc6e8] transition-colors group-hover:text-[var(--purple)]" /></span>
                    <span className="mt-2 block text-xs text-[#7a859b]">{account.username} / {account.password}</span>
                  </button>
                ))}
              </div>
              <p className="mt-6 text-center text-xs leading-5 text-[#98a1b3]">Tài khoản demo được lưu cục bộ trên thiết bị này.</p>
            </div>
          </section>
        </main>
      </ConfigProvider>
    </>
  );
}
