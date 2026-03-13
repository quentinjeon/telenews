'use client';

import { ArticleList } from '@/features/articles/components/ArticleList';
import { ArticleCategoryTabs } from '@/features/articles/components/ArticleSearch';
import { useArticleFilterStore } from '@/features/articles/stores/articleFilterStore';
import { Separator } from '@/components/ui/separator';

export default function Home() {
  const { keyword, category } = useArticleFilterStore();

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-6 lg:px-8">
      {/* 페이지 헤더 */}
      <div className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight text-foreground">
          📡 뉴스 피드
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          텔레그램 금융 채널의 핵심 뉴스를 AI가 요약해드립니다.
        </p>
      </div>

      {/* 카테고리 탭 필터 */}
      <ArticleCategoryTabs />

      <Separator className="my-4" />

      {/* 필터 상태 표시 */}
      {(keyword || category) && (
        <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground">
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
        </div>
      )}

      {/* 뉴스 목록 */}
      <ArticleList />
    </div>
  );
}
