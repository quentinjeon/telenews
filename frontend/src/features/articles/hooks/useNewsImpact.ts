'use client';

import { useQuery } from '@tanstack/react-query';
import { articleApi } from '../api/articleApi';

export const newsImpactKeys = {
  all: ['news-impact'] as const,
  byArticle: (id: number, stockCode: string | undefined, windowMinutes: number) =>
    [...newsImpactKeys.all, id, stockCode ?? '_auto', windowMinutes] as const,
};

/**
 * 뉴스 송출 시각 ±윈도우 분봉 임팩트 분석 hook
 * - 첫 호출은 Yahoo lazy-fetch 로 ~30초 소요 가능
 * - 한 번 fetch 되면 DB 캐시 → 이후 빠름
 */
export function useNewsImpact(
  articleId: number,
  options?: { stockCode?: string; windowMinutes?: number; enabled?: boolean },
) {
  const windowMinutes = options?.windowMinutes ?? 60;
  return useQuery({
    queryKey: newsImpactKeys.byArticle(articleId, options?.stockCode, windowMinutes),
    queryFn: () =>
      articleApi.getImpact(articleId, {
        stockCode: options?.stockCode,
        windowMinutes,
      }),
    enabled: (options?.enabled ?? true) && articleId > 0,
    staleTime: 1000 * 60 * 5, // 5분 (분봉이 빠르게 변하지 않음)
    retry: 1,
  });
}
