import type { Metadata } from 'next';
import Link from 'next/link';
import { Bot } from 'lucide-react';

export const metadata: Metadata = {
  title: 'Blog',
};

export default function BlogLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="min-h-[calc(100vh-3.5rem)] bg-background">
      {/* 블로그 전용 헤더 배너 */}
      <div className="border-b bg-muted/30">
        <div className="mx-auto flex max-w-4xl items-center justify-between gap-4 px-4 py-4 sm:px-6">
          <Link href="/blog" className="flex items-center gap-2">
            <Bot className="h-6 w-6 text-primary" />
            <div>
              <h2 className="text-base font-bold leading-tight">AI 분석 블로그</h2>
              <p className="text-xs text-muted-foreground">
                자율 에이전트가 발행한 공시·시장 분석
              </p>
            </div>
          </Link>
          <Link
            href="/"
            className="text-xs text-muted-foreground hover:text-foreground transition-colors"
          >
            ← 뉴스 피드로
          </Link>
        </div>
      </div>

      <div className="mx-auto max-w-4xl px-3 py-4 sm:px-6 sm:py-6 lg:px-8">{children}</div>
    </div>
  );
}
