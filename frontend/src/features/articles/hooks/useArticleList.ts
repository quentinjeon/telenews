'use client';

import { useInfiniteQuery, useMutation, useQuery } from '@tanstack/react-query';
import { articleApi } from '../api/articleApi';
import type { ArticleSearchQuery, ArticleSortOption, ContentType } from '@/entities/article';

/**
 * TanStack Query Key 팩토리
 */
export const articleKeys = {
  all: ['articles'] as const,
  lists: (category?: string | null, contentType?: ContentType | null, sort?: ArticleSortOption) =>
    ([...articleKeys.all, 'list', { category, contentType, sort }] as const),
  list: (page: number, size: number) => [...articleKeys.all, 'list', { page, size }] as const,
  search: (query: ArticleSearchQuery) => [...articleKeys.all, 'search', query] as const,
  details: () => [...articleKeys.all, 'detail'] as const,
  detail: (id: number) => [...articleKeys.details(), id] as const,
};

/**
 * 뉴스 목록 무한 스크롤 hook (카테고리 + 콘텐츠 타입 필터 + 정렬 지원)
 */
export const useArticleInfiniteList = (
  size = 20,
  category?: string | null,
  contentType?: ContentType | null,
  sort: ArticleSortOption = 'latest',
) => {
  return useInfiniteQuery({
    queryKey: articleKeys.lists(category, contentType, sort),
    queryFn: ({ pageParam = 0 }) =>
      articleApi.getList(pageParam, size, category ?? undefined, contentType ?? undefined, sort),
    getNextPageParam: (lastPage) => {
      const data = lastPage.data;
      if (!data) return undefined;
      return data.currentPage + 1 < data.totalPages
        ? data.currentPage + 1
        : undefined;
    },
    initialPageParam: 0,
    staleTime: 1000 * 30,
    refetchOnWindowFocus: true,
  });
};

/**
 * 기사 열람 기록 mutation hook
 */
export const useRecordArticleView = () => {
  return useMutation({
    mutationFn: ({ id, viewerId, referrer }: { id: number; viewerId: string; referrer?: string }) =>
      articleApi.recordView(id, viewerId, referrer),
  });
};

/**
 * 뉴스 목록 (단일 페이지) hook
 */
export const useArticleList = (page = 0, size = 20) => {
  return useQuery({
    queryKey: articleKeys.list(page, size),
    queryFn: () => articleApi.getList(page, size),
    staleTime: 1000 * 30,        // 30초
    refetchOnWindowFocus: true,
  });
};

/**
 * 뉴스 검색 hook
 */
export const useArticleSearch = (query: ArticleSearchQuery) => {
  return useQuery({
    queryKey: articleKeys.search(query),
    queryFn: () => articleApi.search(query),
    enabled: !!(query.keyword || query.category || query.channelId || query.contentType),
    staleTime: 1000 * 60 * 1,
  });
};
