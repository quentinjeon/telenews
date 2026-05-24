import { apiClient } from '@/shared/api/apiClient';
import type {
  Stock,
  StockCluster,
  StockDetail,
  StockTimeline,
  StockPriceResponse,
  NewsDensityResponse,
  StockNewsByDateResponse,
  StockSearchResult,
  ChartPeriod,
} from '@/entities/stock';
import type { ContentType } from '@/entities/article';
import type {
  AggregatedSignalResponse,
  AgentSignalResponse,
  GenerateSignalRequest,
  TechnicalIndicatorResponse,
} from '@/entities/signal';
import { withDemoFallback } from '@/shared/demo/demoMode';
import { getDemoStockPrices, getDemoNewsDensity } from '@/shared/demo/demoStocks';

/**
 * 종목 API 클라이언트
 */
export const stockApi = {
  /**
   * 종목 목록 조회 (검색 + market 필터 지원)
   */
  getStocks: async (query?: string, market?: string) => {
    const params: Record<string, string> = {};
    if (query) params.query = query;
    if (market) params.market = market;
    const res = await apiClient.get<{ success: boolean; data: Stock[] }>('/api/v1/stocks', { params });
    return res.data;
  },

  /**
   * 종목과 연결된 클러스터 (Lane D 집계)
   * GET /api/v1/stocks/{code}/clusters?limit=20
   */
  getStockClusters: async (code: string, limit: number = 20) => {
    const res = await apiClient.get<{ success: boolean; data: StockCluster[] }>(
      `/api/v1/stocks/${code}/clusters`,
      { params: { limit } },
    );
    return res.data;
  },

  /**
   * 종목 상세 조회 (관련 기사 포함)
   */
  getStockDetail: async (code: string) => {
    const res = await apiClient.get<{ success: boolean; data: StockDetail }>(`/api/v1/stocks/${code}`);
    return res.data;
  },

  /**
   * 종목별 기사 타임라인
   */
  getStockTimeline: async (code: string, page: number = 0, size: number = 20) => {
    const res = await apiClient.get<{ success: boolean; data: StockTimeline }>(`/api/v1/stocks/${code}/timeline`, {
      params: { page, size },
    });
    return res.data;
  },

  // ==========================================
  // 종목 분석 API (Stock Analysis)
  // ==========================================

  /**
   * 종목 주가 데이터 조회 (캔들 차트용)
   * GET /api/v1/stocks/{code}/prices?period=1M
   */
  getStockPrices: (stockCode: string, period: ChartPeriod = '1M', dateFrom?: string, dateTo?: string) =>
    withDemoFallback(
      async () => {
        const params: Record<string, string> = { period };
        if (dateFrom) params.dateFrom = dateFrom;
        if (dateTo) params.dateTo = dateTo;
        const res = await apiClient.get<{ success: boolean; data: StockPriceResponse }>(
          `/api/v1/stocks/${stockCode}/prices`,
          { params },
        );
        return res.data;
      },
      () => getDemoStockPrices(stockCode, period),
      (res) => (res.data?.prices?.length ?? 0) > 0,
    ),

  /**
   * 종목별 뉴스 밀도 조회 (차트 마커용)
   * GET /api/v1/stocks/{code}/news-density?period=1M
   */
  getNewsDensity: (stockCode: string, period: ChartPeriod = '1M', dateFrom?: string, dateTo?: string) =>
    withDemoFallback(
      async () => {
        const params: Record<string, string> = { period };
        if (dateFrom) params.dateFrom = dateFrom;
        if (dateTo) params.dateTo = dateTo;
        const res = await apiClient.get<{ success: boolean; data: NewsDensityResponse }>(
          `/api/v1/stocks/${stockCode}/news-density`,
          { params },
        );
        return res.data;
      },
      () => getDemoNewsDensity(stockCode, period),
      (res) => (res.data?.dailySummaries?.length ?? 0) > 0,
    ),

  /**
   * 특정 날짜의 종목 관련 뉴스 목록 조회
   * GET /api/v1/stocks/{code}/news-by-date?date=2026-03-10
   */
  getStockNewsByDate: async (stockCode: string, date: string, contentType?: ContentType, size: number = 20) => {
    const params: Record<string, string | number> = { date, size };
    if (contentType) params.contentType = contentType;
    const res = await apiClient.get<{ success: boolean; data: StockNewsByDateResponse }>(
      `/api/v1/stocks/${stockCode}/news-by-date`,
      { params },
    );
    return res.data;
  },

  /**
   * 종목 검색 (분석 페이지용)
   * GET /api/v1/stocks?query=삼성 — 기존 StockController 재사용
   */
  searchStocksForAnalysis: async (query: string) => {
    const res = await apiClient.get<{ success: boolean; data: StockSearchResult[] }>(
      `/api/v1/stocks`,
      { params: { query } },
    );
    return res.data;
  },

  // ==========================================
  // 에이전트 시그널 API (Agent Signals)
  // ==========================================

  /**
   * 종합 시그널 생성 (3개 에이전트 통합)
   * POST /api/v1/stocks/{code}/signals/generate
   */
  generateAggregatedSignal: async (stockCode: string, request: GenerateSignalRequest) => {
    const res = await apiClient.post<{ success: boolean; data: AggregatedSignalResponse }>(
      `/api/v1/stocks/${stockCode}/signals/generate`,
      request,
    );
    return res.data;
  },

  /**
   * 뉴스 에이전트 시그널 생성
   * POST /api/v1/stocks/{code}/signals/news
   */
  generateNewsSignal: async (stockCode: string, days: number = 7) => {
    const res = await apiClient.post<{ success: boolean; data: AgentSignalResponse }>(
      `/api/v1/stocks/${stockCode}/signals/news`,
      null,
      { params: { days } },
    );
    return res.data;
  },

  /**
   * 차트 에이전트 시그널 생성
   * POST /api/v1/stocks/{code}/signals/chart
   */
  generateChartSignal: async (stockCode: string) => {
    const res = await apiClient.post<{ success: boolean; data: AgentSignalResponse }>(
      `/api/v1/stocks/${stockCode}/signals/chart`,
    );
    return res.data;
  },

  /**
   * 포트폴리오 에이전트 시그널 생성
   * POST /api/v1/stocks/{code}/signals/portfolio
   */
  generatePortfolioSignal: async (stockCode: string, request: GenerateSignalRequest) => {
    const res = await apiClient.post<{ success: boolean; data: AgentSignalResponse }>(
      `/api/v1/stocks/${stockCode}/signals/portfolio`,
      request,
    );
    return res.data;
  },

  /**
   * 종목별 시그널 이력 조회
   * GET /api/v1/stocks/{code}/signals
   */
  getSignalHistory: async (stockCode: string, agentType?: string) => {
    const params: Record<string, string> = {};
    if (agentType) params.agentType = agentType;
    const res = await apiClient.get<{ success: boolean; data: AgentSignalResponse[] }>(
      `/api/v1/stocks/${stockCode}/signals`,
      { params },
    );
    return res.data;
  },

  /**
   * 기술적 지표 조회
   * GET /api/v1/stocks/{code}/indicators
   */
  getTechnicalIndicators: async (stockCode: string, date?: string) => {
    const params: Record<string, string> = {};
    if (date) params.date = date;
    const res = await apiClient.get<{ success: boolean; data: TechnicalIndicatorResponse }>(
      `/api/v1/stocks/${stockCode}/indicators`,
      { params },
    );
    return res.data;
  },

  /**
   * 기술적 지표 기간별 조회 (차트 오버레이용)
   * GET /api/v1/stocks/{code}/indicators/range
   */
  getIndicatorRange: async (stockCode: string, startDate: string, endDate: string) => {
    const res = await apiClient.get<{ success: boolean; data: TechnicalIndicatorResponse[] }>(
      `/api/v1/stocks/${stockCode}/indicators/range`,
      { params: { startDate, endDate } },
    );
    return res.data;
  },
};
