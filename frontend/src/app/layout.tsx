import type { Metadata } from 'next';
import { Geist, Geist_Mono } from 'next/font/google';
import './globals.css';
import { Providers } from './providers';
import { Header } from '@/shared/components/layout/Header';
import { Sidebar } from '@/shared/components/layout/Sidebar';
import { Footer } from '@/shared/components/layout/Footer';
import { BottomNav } from '@/shared/components/layout/BottomNav';

const geistSans = Geist({
  variable: '--font-geist-sans',
  subsets: ['latin'],
});

const geistMono = Geist_Mono({
  variable: '--font-geist-mono',
  subsets: ['latin'],
});

export const metadata: Metadata = {
  title: 'TeleNews — 텔레그램 금융 뉴스 AI 큐레이션',
  description:
    '텔레그램 채널의 금융/경제 뉴스를 AI가 자동 요약하여 제공합니다.',
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="ko" suppressHydrationWarning>
      <body
        className={`${geistSans.variable} ${geistMono.variable} antialiased`}
      >
        <Providers>
          <div className="flex min-h-screen flex-col">
            <Header />
            <div className="flex flex-1">
              {/* 데스크톱 사이드바 */}
              <div className="hidden w-60 shrink-0 border-r md:block">
                <div className="sticky top-14 h-[calc(100vh-3.5rem)] overflow-y-auto">
                  <Sidebar />
                </div>
              </div>
              {/* 메인 콘텐츠 */}
              <main className="flex-1 pb-14 md:pb-0">{children}</main>
            </div>
            <Footer />
            <BottomNav />
          </div>
        </Providers>
      </body>
    </html>
  );
}
