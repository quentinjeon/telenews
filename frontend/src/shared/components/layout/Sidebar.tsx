'use client';

import { useRouter, usePathname } from 'next/navigation';
import Link from 'next/link';
import { useArticleFilterStore } from '@/features/articles/stores/articleFilterStore';
import { ALL_CATEGORIES, CATEGORY_MAP, type ArticleCategory } from '@/entities/article';
import { cn } from '@/lib/utils';
import { LayoutDashboard, Rss, FileSearch } from 'lucide-react';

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
          뉴스 큐레이션
        </Link>
      </div>
    </aside>
  );
};
