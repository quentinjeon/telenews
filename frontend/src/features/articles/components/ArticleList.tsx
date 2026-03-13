'use client';

import { useEffect } from 'react';
import { ArticleCard } from './ArticleCard';
import { ArticleCardSkeleton } from './ArticleCardSkeleton';
import { useArticleInfiniteList } from '../hooks/useArticleList';
import { useArticleSearch } from '../hooks/useArticleList';
import { useArticleFilterStore } from '../stores/articleFilterStore';
import { useIntersectionObserver } from '@/shared/hooks/useIntersectionObserver';
import { EmptyState } from '@/shared/components/common/EmptyState';
import { LoadingSpinner } from '@/shared/components/common/LoadingSpinner';
import type { Article } from '@/entities/article';

export const ArticleList = () => {
  const { category, keyword } = useArticleFilterStore();
  const isSearchMode = !!(keyword || category);

  // 일반 무한 스크롤 모드
  const infiniteQuery = useArticleInfiniteList(20);

  // 검색/필터 모드
  const searchQuery = useArticleSearch({
    keyword: keyword || undefined,
    category: category || undefined,
  });

  // 무한 스크롤 감지
  const { ref, isIntersecting } = useIntersectionObserver<HTMLDivElement>();

  useEffect(() => {
    if (
      isIntersecting &&
      !isSearchMode &&
      infiniteQuery.hasNextPage &&
      !infiniteQuery.isFetchingNextPage
    ) {
      infiniteQuery.fetchNextPage();
    }
  }, [isIntersecting, isSearchMode, infiniteQuery]);

  // 검색 모드일 때
  if (isSearchMode) {
    const isLoading = searchQuery.isLoading;
    const articles = searchQuery.data?.data?.articles ?? [];

    if (isLoading) {
      return (
        <div className="grid gap-4 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <ArticleCardSkeleton key={i} />
          ))}
        </div>
      );
    }

    if (articles.length === 0) {
      return (
        <EmptyState
          title="검색 결과가 없습니다"
          description={`"${keyword || category}" 에 해당하는 뉴스가 없습니다.`}
        />
      );
    }

    return (
      <div className="grid gap-4 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
        {articles.map((article: Article) => (
          <ArticleCard key={article.id} article={article} />
        ))}
      </div>
    );
  }

  // 무한 스크롤 모드
  const isLoading = infiniteQuery.isLoading;
  const articles =
    infiniteQuery.data?.pages.flatMap((page) => page.data?.articles ?? []) ?? [];

  if (isLoading) {
    return (
      <div className="grid gap-4 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }).map((_, i) => (
          <ArticleCardSkeleton key={i} />
        ))}
      </div>
    );
  }

  if (articles.length === 0) {
    return <EmptyState />;
  }

  return (
    <>
      <div className="grid gap-4 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
        {articles.map((article: Article) => (
          <ArticleCard key={article.id} article={article} />
        ))}
      </div>

      {/* 무한 스크롤 트리거 */}
      <div ref={ref} className="mt-8 flex justify-center">
        {infiniteQuery.isFetchingNextPage && <LoadingSpinner size="sm" />}
        {!infiniteQuery.hasNextPage && articles.length > 0 && (
          <p className="text-sm text-muted-foreground">
            모든 뉴스를 불러왔습니다.
          </p>
        )}
      </div>
    </>
  );
};
