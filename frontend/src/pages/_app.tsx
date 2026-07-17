import type { AppProps } from "next/app";
import { Plus_Jakarta_Sans } from "next/font/google";
import Head from "next/head";
import AuthGuard from "@/src/auth/AuthGuard";
import { AuthProvider } from "@/src/auth/AuthContext";
import "@/src/styles/globals.css";

const plusJakartaSans = Plus_Jakarta_Sans({
  subsets: ["latin", "vietnamese"],
});

export default function App({ Component, pageProps }: AppProps) {
  return (
    <div className={plusJakartaSans.className}>
      <Head>
        <title>EduOne</title>
        <link rel="icon" type="image/png" sizes="16x16" href="/favicons/favicon-16x16.png" />
        <meta name="msapplication-TileColor" content="#ffffff" />
        <meta name="theme-color" content="#ffffff" />
      </Head>
      <AuthProvider>
        <AuthGuard>
          <Component {...pageProps} />
        </AuthGuard>
      </AuthProvider>
    </div>
  );
}
