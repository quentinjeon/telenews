'use client';

import { useRouter, usePathname } from 'next/navigation';
import Link from 'next/link';
import { useArticleFilterStore } from '@/features/articles/stores/articleFilterStore';
import { ALL_CATEGORIES, CATEGORY_MAP, type ArticleCategory } from '@/entities/article';
import { cn } from '@/lib/utils';
import { LayoutDashboard, Rss, FileSearch, TrendingUp, BarChart3, Sparkles, Bot, History, Cpu, Newspaper } from 'lucide-react';

export const Sidebar = () => {
  const { category: selectedCategory, setCategory } = useArticleFilterStore();
  const router = useRouter();
  const pathname = usePathname();

  /** 카테고리 클릭 → 스토어 업데이트 + 홈이 아니면 홈으로 이동 */
  const handleCategoryClick = (cat: ArticleCategory | null) => {
    setCategory(cat);
    if (pathname !== '/') {
      router.push('/');
    }
  };

  return (
    <aside className="flex h-full flex-col gap-2 bg-background p-4">
      {/* 로고 (모바일 시트용) */}
      <div className="mb-4 flex items-center gap-2 px-2 font-bold text-lg md:hidden">
        <span>📡</span>
        <span>TeleNews</span>
      </div>

      {/* 메인 네비 */}
      <nav className="flex flex-col gap-1">
        <button
          onClick={() => handleCategoryClick(null)}
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            selectedCategory === null && pathname === '/'
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <LayoutDashboard className="h-4 w-4" />
          전체 뉴스
        </button>

        <div className="my-2 px-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          카테고리
        </div>

        {ALL_CATEGORIES.map((cat: ArticleCategory) => {
          const info = CATEGORY_MAP[cat];
          return (
            <button
              key={cat}
              onClick={() => handleCategoryClick(cat)}
              className={cn(
                'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                selectedCategory === cat
                  ? 'bg-primary text-primary-foreground'
                  : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
              )}
            >
              <span>{info.emoji}</span>
              {info.label}
            </button>
          );
        })}
      </nav>

      {/* 하단 링크 — Link로 SPA 클라이언트 네비게이션 */}
      <div className="mt-auto flex flex-col gap-1 border-t pt-4">
        {/*
          /blog was promoted from (admin)/blog → public main nav as "AI 분석 리포트".
          The agent-wallet ticks every 10min and publishes here.
          See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4 (Part B)
        */}
        <Link
          href="/blog"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname?.startsWith('/blog')
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <Newspaper className="h-4 w-4" />
          <span className="flex-1">AI 분석 리포트</span>
          {/* 🤖 라이브 배지 — agent가 활동 중임을 알리는 시각 신호 */}
          <span
            className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-1.5 py-0.5 text-[9px] font-semibold uppercase tracking-wider text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-400"
            title="에이전트가 자동으로 분석글을 발행합니다"
          >
            <span className="inline-block h-1 w-1 animate-pulse rounded-full bg-emerald-500" />
            라이브
          </span>
        </Link>
        <Link
          href="/analysis"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname === '/analysis'
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <BarChart3 className="h-4 w-4" />
          종목 분석
        </Link>
        <Link
          href="/stocks"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname === '/stocks'
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <TrendingUp className="h-4 w-4" />
          종목 탐색
        </Link>
        <Link
          href="/dashboard"
          className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-muted-foreground transition-colors hover:bg-accent hover:text-accent-foreground"
        >
          <LayoutDashboard className="h-4 w-4" />
          관리자 대시보드
        </Link>
        <Link
          href="/dashboard/channels"
          className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-muted-foreground transition-colors hover:bg-accent hover:text-accent-foreground"
        >
          <Rss className="h-4 w-4" />
          소스 · 테마 관리
        </Link>
        <Link
          href="/dashboard/curation"
          className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-muted-foreground transition-colors hover:bg-accent hover:text-accent-foreground"
        >
          <FileSearch className="h-4 w-4" />
          콘텐츠 큐레이션
        </Link>
        <Link
          href="/dashboard/contents"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname === '/dashboard/contents'
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <Sparkles className="h-4 w-4" />
          콘텐츠 만들기
        </Link>
        <Link
          href="/dashboard/contents/list"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname?.startsWith('/dashboard/contents/list')
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <History className="h-4 w-4" />
          콘텐츠 히스토리
        </Link>
        <Link
          href="/dashboard/prompts"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname?.startsWith('/dashboard/prompts')
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <Bot className="h-4 w-4" />
          프롬프트 관리
        </Link>
        <Link
          href="/dashboard/agent"
          className={cn(
            'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
            pathname?.startsWith('/dashboard/agent')
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
          )}
        >
          <Cpu className="h-4 w-4" />
          자율 에이전트
        </Link>
      </div>
    </aside>
  );
};
