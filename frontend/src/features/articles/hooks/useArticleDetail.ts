'use client';

import { useQuery } from '@tanstack/react-query';
import { articleApi } from '../api/articleApi';
import { articleKeys } from './useArticleList';

/**
 * 뉴스 상세 조회 hook
 */
export const useArticleDetail = (id: number) => {
  return useQuery({
    queryKey: articleKeys.detail(id),
    queryFn: () => articleApi.getById(id),
    enabled: id > 0,
    staleTime: 1000 * 60 * 5, // 5분
  });
};
