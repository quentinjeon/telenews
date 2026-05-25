'use client';

import { useEffect } from 'react';
import { ArticleCard } from './ArticleCard';
import { ArticleCardSkeleton } from './ArticleCardSkeleton';
import { MobileArticleRow } from './MobileArticleRow';
import { useArticleInfiniteList } from '../hooks/useArticleList';
import { useArticleSearch } from '../hooks/useArticleList';
import { useArticleFilterStore } from '../stores/articleFilterStore';
import { useIntersectionObserver } from '@/shared/hooks/useIntersectionObserver';
import { EmptyState } from '@/shared/components/common/EmptyState';
import { LoadingSpinner } from '@/shared/components/common/LoadingSpinner';
import type { Article } from '@/entities/article';

export const ArticleList = () => {
  const { category, contentType, keyword, sort } = useArticleFilterStore();

  // 키워드 검색만 별도 모드
  const isKeywordSearchMode = !!keyword;

  // 무한 스크롤 모드 (전체 뉴스 + 카테고리/콘텐츠 타입 필터 + 정렬)
  const infiniteQuery = useArticleInfiniteList(20, category, contentType, sort);

  // 키워드 검색 모드
  const searchQuery = useArticleSearch({
    keyword: keyword || undefined,
    contentType: contentType ?? undefined,
  });

  // 무한 스크롤 감지
  const { ref, isIntersecting } = useIntersectionObserver<HTMLDivElement>();

  useEffect(() => {
    if (
      isIntersecting &&
      !isKeywordSearchMode &&
      infiniteQuery.hasNextPage &&
      !infiniteQuery.isFetchingNextPage
    ) {
      infiniteQuery.fetchNextPage();
    }
  }, [isIntersecting, isKeywordSearchMode, infiniteQuery]);

  // 키워드 검색 모드일 때
  if (isKeywordSearchMode) {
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
          description={`"${keyword}" 에 해당하는 뉴스가 없습니다.`}
        />
      );
    }

    return (
      <>
        {/* 모바일: 1-col row */}
        <ul className="flex flex-col gap-3 md:hidden">
          {articles.map((article: Article) => (
            <li key={article.id}>
              <MobileArticleRow article={article} />
            </li>
          ))}
        </ul>
        {/* 데스크톱(md+): 카드 그리드 */}
        <div className="hidden gap-4 md:grid md:grid-cols-2 lg:grid-cols-3">
          {articles.map((article: Article) => (
            <ArticleCard key={article.id} article={article} />
          ))}
        </div>
      </>
    );
  }

  // 무한 스크롤 모드 (전체 뉴스 + 카테고리 필터)
  const isLoading = infiniteQuery.isLoading;
  // 페이지 간 중복 기사 제거 (새 기사가 추가되면 기존 페이지에 같은 id가 포함될 수 있음)
  const articles = (() => {
    const all =
      infiniteQuery.data?.pages.flatMap((page) => page.data?.articles ?? []) ?? [];
    const seen = new Set<number>();
    return all.filter((article) => {
      if (seen.has(article.id)) return false;
      seen.add(article.id);
      return true;
    });
  })();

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
        title={
          category || contentType
            ? '해당 조건에 맞는 콘텐츠가 없습니다'
            : undefined
        }
        description={
          category || contentType
            ? '다른 카테고리나 콘텐츠 유형을 선택해보세요.'
            : undefined
        }
      />
    );
  }

  return (
    <>
      {/* 모바일: 1-col row */}
      <ul className="flex flex-col gap-3 md:hidden">
        {articles.map((article: Article) => (
          <li key={article.id}>
            <MobileArticleRow article={article} />
          </li>
        ))}
      </ul>
      {/* 데스크톱(md+): 카드 그리드 */}
      <div className="hidden gap-4 md:grid md:grid-cols-2 lg:grid-cols-3">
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
