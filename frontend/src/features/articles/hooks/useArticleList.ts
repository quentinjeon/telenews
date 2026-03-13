'use client';

import { useInfiniteQuery, useQuery } from '@tanstack/react-query';
import { articleApi } from '../api/articleApi';
import type { ArticleSearchQuery } from '@/entities/article';

/**
 * TanStack Query Key 팩토리
 */
export const articleKeys = {
  all: ['articles'] as const,
  lists: () => [...articleKeys.all, 'list'] as const,
  list: (page: number, size: number) => [...articleKeys.lists(), { page, size }] as const,
  search: (query: ArticleSearchQuery) => [...articleKeys.all, 'search', query] as const,
  details: () => [...articleKeys.all, 'detail'] as const,
  detail: (id: number) => [...articleKeys.details(), id] as const,
};

/**
 * 뉴스 목록 무한 스크롤 hook
 */
export const useArticleInfiniteList = (size = 20) => {
  return useInfiniteQuery({
    queryKey: articleKeys.lists(),
    queryFn: ({ pageParam = 0 }) => articleApi.getList(pageParam, size),
    getNextPageParam: (lastPage) => {
      const data = lastPage.data;
      if (!data) return undefined;
      return data.currentPage + 1 < data.totalPages
        ? data.currentPage + 1
        : undefined;
    },
    initialPageParam: 0,
    staleTime: 1000 * 60 * 2, // 2분
  });
};

/**
 * 뉴스 목록 (단일 페이지) hook
 */
export const useArticleList = (page = 0, size = 20) => {
  return useQuery({
    queryKey: articleKeys.list(page, size),
    queryFn: () => articleApi.getList(page, size),
    staleTime: 1000 * 60 * 2,
  });
};

/**
 * 뉴스 검색 hook
 */
export const useArticleSearch = (query: ArticleSearchQuery) => {
  return useQuery({
    queryKey: articleKeys.search(query),
    queryFn: () => articleApi.search(query),
    enabled: !!(query.keyword || query.category || query.channelId),
    staleTime: 1000 * 60 * 1,
  });
};
