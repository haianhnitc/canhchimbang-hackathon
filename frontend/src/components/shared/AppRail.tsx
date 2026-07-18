import { HomeFilled, HomeOutlined } from "@ant-design/icons";
import Image from "next/image";
import Link from "next/link";
import { useRouter } from "next/router";
import { useAuth } from "@/src/auth/AuthContext";

export default function AppRail({ homeHref = "/student/Dashboard" }: { homeHref?: string }) {
  const router = useRouter();
  const { user, logout } = useAuth();
  const isDashboard = router.pathname === homeHref;
  const userInitial = user?.name.trim().charAt(0).toUpperCase() || "U";

  const handleLogout = () => {
    logout();
    void router.replace("/login");
  };

  return (
    <aside className="rail fixed inset-y-0 left-0 z-50 flex h-dvh max-h-dvh w-[82px] overflow-y-hidden flex-col items-center gap-[54px] border-r border-[#e4e5ee] bg-[rgba(252,252,255,.94)] px-2.5 pt-[25px] pb-5 max-[760px]:inset-x-0 max-[760px]:bottom-0 max-[760px]:top-auto max-[760px]:h-16 max-[760px]:min-h-16 max-[760px]:w-full max-[760px]:flex-row max-[760px]:justify-between max-[760px]:gap-0 max-[760px]:border max-[760px]:px-[18px] max-[760px]:py-2">
      <Link className="cursor-pointer border-0 bg-transparent p-0" href={homeHref} aria-label="Về trang chủ">
        <Image className="block size-[39px] rounded-xl object-contain shadow-[0_7px_14px_#715cf044] max-[760px]:size-[38px]" src="/logo.png" alt="" width={128} height={128} priority />
      </Link>
      <Link className="grid size-14 cursor-pointer place-items-center rounded-[15px] border-0 bg-transparent text-[#8491a8] transition-colors duration-300 hover:bg-[var(--lavender)] hover:text-[var(--purple)] max-[760px]:size-[46px]" href={homeHref} aria-label="Trang chủ" aria-current={isDashboard ? "page" : undefined}>
        {isDashboard
          ? <HomeFilled className="text-[22px] !text-[var(--purple)]" aria-hidden="true" />
          : <HomeOutlined className="text-[22px] !text-[var(--purple)]" aria-hidden="true" />}
      </Link>
      <button className="mt-auto size-[47px] cursor-pointer rounded-full border-0 bg-gradient-to-br from-[#d17af6] to-[#9952e6] text-[23px] text-white shadow-[0_6px_16px_#a35ae43a] transition-transform hover:scale-105 max-[760px]:m-0 max-[760px]:size-[42px]" type="button" onClick={handleLogout} aria-label={`Đăng xuất tài khoản ${user?.name ?? "người dùng"}`} title="Đăng xuất">{userInitial}</button>
    </aside>
  );
}
