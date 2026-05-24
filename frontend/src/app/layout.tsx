import type { Metadata, Viewport } from 'next';
import { Geist, Geist_Mono } from 'next/font/google';
import { GoogleAnalytics } from '@next/third-parties/google';
import './globals.css';
import { Providers } from './providers';
import { Header } from '@/shared/components/layout/Header';
import { Sidebar } from '@/shared/components/layout/Sidebar';
import { Footer } from '@/shared/components/layout/Footer';
import { BottomNav } from '@/shared/components/layout/BottomNav';
import { DemoModeBanner } from '@/shared/demo/DemoModeBanner';
import { getSiteUrl } from '@/lib/siteUrl';

const geistSans = Geist({
  variable: '--font-geist-sans',
  subsets: ['latin'],
});

const geistMono = Geist_Mono({
  variable: '--font-geist-mono',
  subsets: ['latin'],
});

const SITE_NAME = 'TeleNews';
const SITE_TITLE = 'TeleNews — AI 에이전트 공시·금융 뉴스 분석';
const SITE_DESCRIPTION =
  'DART 공시·실시간 분봉 임팩트·텔레그램·RSS 뉴스를 AI가 자동 요약·분석하여 매일 발행합니다. 13개 카테고리(경제·주식·암호화폐·외환·부동산·IT/기술 등)로 정리된 트렌드 인사이트.';

export const metadata: Metadata = {
  metadataBase: new URL(getSiteUrl()),
  title: {
    default: SITE_TITLE,
    template: `%s | ${SITE_NAME}`,
  },
  description: SITE_DESCRIPTION,
  applicationName: SITE_NAME,
  openGraph: {
    type: 'website',
    locale: 'ko_KR',
    siteName: SITE_NAME,
    title: SITE_TITLE,
    description: SITE_DESCRIPTION,
  },
  twitter: {
    card: 'summary_large_image',
    title: SITE_TITLE,
    description: SITE_DESCRIPTION,
  },
  alternates: { canonical: '/' },
};

const GA_ID = process.env.NEXT_PUBLIC_GA4_MEASUREMENT_ID;

export const viewport: Viewport = {
  width: 'device-width',
  initialScale: 1,
  maximumScale: 5,
  themeColor: [
    { media: '(prefers-color-scheme: light)', color: '#ffffff' },
    { media: '(prefers-color-scheme: dark)', color: '#0a0a0a' },
  ],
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
            <DemoModeBanner />
            <div className="flex flex-1">
              {/* 데스크톱 사이드바 */}
              <div className="hidden w-60 shrink-0 border-r md:block">
                <div className="sticky top-14 h-[calc(100vh-3.5rem)] overflow-y-auto">
                  <Sidebar />
                </div>
              </div>
              {/* 메인 콘텐츠 */}
              <main className="flex-1 pb-bottom-nav md:pb-0">{children}</main>
            </div>
            <Footer />
            <BottomNav />
          </div>
        </Providers>
        {GA_ID ? <GoogleAnalytics gaId={GA_ID} /> : null}
      </body>
    </html>
  );
}
