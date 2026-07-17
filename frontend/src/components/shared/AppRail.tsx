import Image from "next/image";
import Link from "next/link";

export default function AppRail() {
  return (
    <aside className="rail relative z-10 flex min-h-screen w-[82px] flex-col items-center gap-[54px] border-r border-[#e4e5ee] bg-[rgba(252,252,255,.94)] px-2.5 pt-[25px] pb-5 max-[760px]:fixed max-[760px]:inset-x-0 max-[760px]:bottom-0 max-[760px]:min-h-16 max-[760px]:h-16 max-[760px]:w-full max-[760px]:flex-row max-[760px]:justify-between max-[760px]:gap-0 max-[760px]:border max-[760px]:px-[18px] max-[760px]:py-2">
      <Link className="cursor-pointer border-0 bg-transparent p-0" href="/student/Dashboard" aria-label="Về trang chủ">
        <Image className="block size-[39px] rounded-xl object-contain shadow-[0_7px_14px_#715cf044] max-[760px]:size-[38px]" src="/logo.png" alt="" width={128} height={128} priority />
      </Link>
      <Link className="grid size-14 cursor-pointer place-items-center rounded-[15px] border-0 bg-[#eee9ff] text-[#7247ed] max-[760px]:size-[46px]" href="/student/Dashboard" aria-label="Trang chủ">
        <svg className="w-[22px] fill-none stroke-current stroke-2 [stroke-linejoin:round]" viewBox="0 0 24 24" aria-hidden="true"><path d="m4 10 8-6 8 6v9a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1Z"/><path d="M9 20v-6h6v6"/></svg>
      </Link>
      <button className="mt-auto size-[47px] cursor-pointer rounded-full border-0 bg-gradient-to-br from-[#d17af6] to-[#9952e6] text-[23px] text-white shadow-[0_6px_16px_#a35ae43a] max-[760px]:m-0 max-[760px]:size-[42px]" aria-label="Tài khoản Tuấn">T</button>
    </aside>
  );
}
