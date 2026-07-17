import type { AppProps } from "next/app";
import { Plus_Jakarta_Sans } from "next/font/google";
import "@/src/styles/globals.css";

const plusJakartaSans = Plus_Jakarta_Sans({
  subsets: ["latin", "vietnamese"],
});

export default function App({ Component, pageProps }: AppProps) {
  return (
    <div className={plusJakartaSans.className}>
      <Component {...pageProps} />
    </div>
  );
}
