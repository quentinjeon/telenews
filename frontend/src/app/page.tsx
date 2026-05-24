'use client';

import Link from 'next/link';
import { Bot } from 'lucide-react';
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
      {/* 페이지 헤더 */}
      <div className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight text-foreground">
          📡 투자 정보 피드
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          뉴스·공시·리서치를 AI가 통합 분석해드립니다.
        </p>
      </div>

      {/* AI 블로그 진입 배너 */}
      <Link
        href="/blog"
        className="mb-4 flex items-center justify-between rounded-lg border bg-gradient-to-r from-primary/5 to-primary/10 px-4 py-3 transition-colors hover:from-primary/10 hover:to-primary/15"
      >
        <div className="flex items-center gap-3">
          <Bot className="h-5 w-5 text-primary" />
          <div>
            <p className="text-sm font-semibold">AI 자율 에이전트 블로그</p>
            <p className="text-xs text-muted-foreground">
              공시·시장 임팩트를 AI가 직접 분석해 발행하는 글 모음
            </p>
          </div>
        </div>
        <span className="text-xs text-primary">보러가기 →</span>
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
