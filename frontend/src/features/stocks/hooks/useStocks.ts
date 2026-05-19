'use client';

import { useQuery, useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { stockApi } from '../api/stockApi';
import type { ChartPeriod } from '@/entities/stock';
import type { ContentType } from '@/entities/article';
import type { GenerateSignalRequest } from '@/entities/signal';
import { toast } from 'sonner';

/**
 * 종목 쿼리 키
 */
export const stockKeys = {
  all: ['stocks'] as const,
  lists: () => [...stockKeys.all, 'list'] as const,
  list: (query?: string, market?: string) => [...stockKeys.lists(), query, market] as const,
  details: () => [...stockKeys.all, 'detail'] as const,
  detail: (code: string) => [...stockKeys.details(), code] as const,
  timelines: () => [...stockKeys.all, 'timeline'] as const,
  timeline: (code: string) => [...stockKeys.timelines(), code] as const,
  clusters: (code: string) => [...stockKeys.all, 'clusters', code] as const,
  // 종목 분석
  analysis: () => [...stockKeys.all, 'analysis'] as const,
  prices: (code: string, period: ChartPeriod) => [...stockKeys.analysis(), 'prices', code, period] as const,
  newsDensity: (code: string, period: ChartPeriod) => [...stockKeys.analysis(), 'density', code, period] as const,
  newsByDate: (code: string, date: string, contentType?: ContentType) =>
    [...stockKeys.analysis(), 'news', code, date, contentType] as const,
  analysisSearch: (query: string) => [...stockKeys.analysis(), 'search', query] as const,
};

/**
 * 종목 목록 조회 훅 (검색어 + market 필터)
 */
export const useStockList = (query?: string, market?: string) => {
  return useQuery({
    queryKey: stockKeys.list(query, market),
    queryFn: () => stockApi.getStocks(query, market),
    staleTime: 1000 * 60 * 5, // 5분
  });
};

/**
 * 종목 클러스터 조회 훅 (Lane D 집계)
 */
export const useStockClusters = (code: string, limit: number = 20) => {
  return useQuery({
    queryKey: stockKeys.clusters(code),
    queryFn: () => stockApi.getStockClusters(code, limit),
    enabled: !!code,
    staleTime: 1000 * 60 * 2,
  });
};

/**
 * 종목 상세 조회 훅
 */
export const useStockDetail = (code: string) => {
  return useQuery({
    queryKey: stockKeys.detail(code),
    queryFn: () => stockApi.getStockDetail(code),
    enabled: !!code,
    staleTime: 1000 * 60 * 2, // 2분
  });
};

/**
 * 종목 타임라인 무한스크롤 훅
 */
export const useStockTimeline = (code: string, size: number = 20) => {
  return useInfiniteQuery({
    queryKey: stockKeys.timeline(code),
    queryFn: ({ pageParam = 0 }) => stockApi.getStockTimeline(code, pageParam, size),
    getNextPageParam: (lastPage) => {
      const data = lastPage.data;
      if (data && data.currentPage + 1 < data.totalPages) {
        return data.currentPage + 1;
      }
      return undefined;
    },
    initialPageParam: 0,
    enabled: !!code,
    staleTime: 1000 * 60 * 2,
  });
};

// ==========================================
// 종목 분석 훅 (Stock Analysis)
// ==========================================

/**
 * 종목 주가 데이터 조회 (캔들 차트용)
 */
export const useStockPrices = (stockCode: string, period: ChartPeriod = '1M') => {
  return useQuery({
    queryKey: stockKeys.prices(stockCode, period),
    queryFn: () => stockApi.getStockPrices(stockCode, period),
    enabled: !!stockCode,
    staleTime: 1000 * 60 * 5, // 5분
  });
};

/**
 * 뉴스 밀도 조회 (차트 마커용)
 */
export const useNewsDensity = (stockCode: string, period: ChartPeriod = '1M') => {
  return useQuery({
    queryKey: stockKeys.newsDensity(stockCode, period),
    queryFn: () => stockApi.getNewsDensity(stockCode, period),
    enabled: !!stockCode,
    staleTime: 1000 * 60 * 5,
  });
};

/**
 * 특정 날짜 뉴스 목록 조회
 */
export const useStockNewsByDate = (stockCode: string, date: string, contentType?: ContentType) => {
  return useQuery({
    queryKey: stockKeys.newsByDate(stockCode, date, contentType),
    queryFn: () => stockApi.getStockNewsByDate(stockCode, date, contentType),
    enabled: !!stockCode && !!date,
    staleTime: 1000 * 60 * 2,
  });
};

/**
 * 종목 검색 (분석 페이지용)
 */
export const useAnalysisStockSearch = (query: string) => {
  return useQuery({
    queryKey: stockKeys.analysisSearch(query),
    queryFn: () => stockApi.searchStocksForAnalysis(query),
    enabled: query.length >= 1,
    staleTime: 1000 * 60 * 5,
  });
};

// ==========================================
// 에이전트 시그널 훅 (Agent Signals)
// ==========================================

/** 시그널 쿼리 키 */
export const signalKeys = {
  all: ['signals'] as const,
  history: (code: string, agentType?: string) => [...signalKeys.all, 'history', code, agentType] as const,
  indicators: (code: string, date?: string) => [...signalKeys.all, 'indicators', code, date] as const,
  indicatorRange: (code: string, start: string, end: string) =>
    [...signalKeys.all, 'indicators', 'range', code, start, end] as const,
};

/**
 * 종합 시그널 생성 (3개 에이전트 통합)
 */
export const useGenerateAggregatedSignal = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ stockCode, request }: { stockCode: string; request: GenerateSignalRequest }) =>
      stockApi.generateAggregatedSignal(stockCode, request),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: signalKeys.history(variables.stockCode) });
      toast.success('종합 시그널이 생성되었습니다');
    },
    onError: () => {
      toast.error('시그널 생성에 실패했습니다');
    },
  });
};

/**
 * 시그널 이력 조회
 */
export const useSignalHistory = (stockCode: string, agentType?: string) => {
  return useQuery({
    queryKey: signalKeys.history(stockCode, agentType),
    queryFn: () => stockApi.getSignalHistory(stockCode, agentType),
    enabled: !!stockCode,
    staleTime: 1000 * 60 * 2,
  });
};

/**
 * 기술적 지표 조회
 */
export const useTechnicalIndicators = (stockCode: string, date?: string) => {
  return useQuery({
    queryKey: signalKeys.indicators(stockCode, date),
    queryFn: () => stockApi.getTechnicalIndicators(stockCode, date),
    enabled: !!stockCode,
    staleTime: 1000 * 60 * 5,
  });
};
