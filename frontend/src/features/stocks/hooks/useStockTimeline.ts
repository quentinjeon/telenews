'use client';

import { useState, useCallback } from 'react';
import type { ChartPeriod } from '@/entities/stock';

/**
 * 종목 상세 페이지(/stocks/{code}) 의 차트 기간 토글 상태.
 *
 * `useStockTimeline`(데이터 페칭)은 `useStocks.ts` 의 동명 훅을 그대로 사용하며,
 * 이 모듈은 페이지 단위의 단순 UI 상태(현재 차트 기간)만 분리해서 관리한다.
 */
export const useChartPeriod = (initial: ChartPeriod = '1Y') => {
  const [period, setPeriod] = useState<ChartPeriod>(initial);

  const reset = useCallback(() => setPeriod(initial), [initial]);

  return { period, setPeriod, reset } as const;
};
