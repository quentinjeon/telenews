'use client';

import Link from 'next/link';
import { Bot, ChevronRight } from 'lucide-react';
import { ArticleList } from '@/features/articles/components/ArticleList';
import { ArticleCategoryTabs } from '@/features/articles/components/ArticleSearch';
import { ContentTypeFilter } from '@/features/articles/components/ContentTypeFilter';
import { SortSelector } from '@/features/articles/components/SortSelector';
import { TrendingClustersSection } from '@/features/clusters/components/TrendingClustersSection';
import { useArticleFilterStore } from '@/features/articles/stores/articleFilterStore';
import { CONTENT_TYPE_MAP } from '@/entities/article';
import { Separator } from '@/components/ui/separator';

export default function Home() {
  const { keyword, category, contentType, sort, setSort } = useArticleFilterStore();

  return (
    <div className="mx-auto max-w-6xl px-3 py-3 sm:px-6 sm:py-6 lg:px-8">
      {/* 페이지 헤더 — 모바일 압축 (text-xl, 작은 sub) / 데스크톱 기존 (text-2xl) */}
      <div className="mb-3 sm:mb-6">
        <h1 className="text-xl font-bold tracking-tight text-foreground sm:text-2xl">
          📡 투자 정보 피드
        </h1>
        <p className="mt-0.5 text-xs text-muted-foreground sm:mt-1 sm:text-sm">
          뉴스·공시·리서치를 AI가 통합 분석해드립니다.
        </p>
      </div>

      {/* AI 블로그 진입 배너 — 모바일 inline compact / 데스크톱 기존 gradient */}
      <Link
        href="/blog"
        className="group mb-4 flex items-center gap-3 rounded-xl bg-primary/5 px-3 py-2.5 ring-1 ring-primary/15 transition-colors hover:bg-primary/10 active:translate-y-px sm:rounded-lg sm:border sm:bg-gradient-to-r sm:from-primary/5 sm:to-primary/10 sm:px-4 sm:py-3 sm:ring-0 sm:hover:from-primary/10 sm:hover:to-primary/15"
      >
        <span className="grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-primary/10 text-primary sm:h-auto sm:w-auto sm:rounded-none sm:bg-transparent">
          <Bot className="h-5 w-5" />
        </span>
        <div className="min-w-0 flex-1">
          <p className="truncate text-[13px] font-semibold leading-snug sm:text-sm">
            AI 자율 에이전트 블로그
          </p>
          <p className="truncate text-[11px] text-muted-foreground sm:text-xs">
            공시·시장 임팩트를 AI가 직접 분석해 발행하는 글 모음
          </p>
        </div>
        <span className="hidden text-xs text-primary sm:inline">보러가기 →</span>
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground sm:hidden" />
      </Link>

      {/* 1차 필터: 카테고리(테마) 탭 */}
      <ArticleCategoryTabs />

      {/* 🔥 지금 뜨는 이슈 — 카테고리별 트렌딩 클러스터 */}
      <div className="mt-4">
        <TrendingClustersSection />
      </div>

      {/* 2차 필터 + 정렬 */}
      <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
        <ContentTypeFilter />
        <SortSelector value={sort} onChange={setSort} />
      </div>

      <Separator className="my-4" />

      {/* 필터 상태 표시 */}
      {(keyword || category || contentType) && (
        <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground flex-wrap">
          {keyword && (
            <span>
              검색: <strong className="text-foreground">&quot;{keyword}&quot;</strong>
            </span>
          )}
          {category && (
            <span>
              카테고리: <strong className="text-foreground">{category}</strong>
            </span>
          )}
          {contentType && (
            <span>
              유형: <strong className="text-foreground">{CONTENT_TYPE_MAP[contentType].label}</strong>
            </span>
          )}
        </div>
      )}

      {/* 콘텐츠 목록 */}
      <ArticleList />
    </div>
  );
}
