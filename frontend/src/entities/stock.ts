import type { Article } from './article';

/**
 * 종목 도메인 타입 (백엔드 StockResponse DTO와 동일)
 */
export interface Stock {
  id: number;
  code: string;
  name: string;
  market: StockMarket;
  marketDisplayName: string;
  sector: string | null;
  dartCorpCode: string | null;
  isActive: boolean;
  createdAt: string;
}

/**
 * 주식 시장 유형
 */
export type StockMarket = 'KOSPI' | 'KOSDAQ' | 'KONEX' | 'NYSE' | 'NASDAQ';

/**
 * 시장 표시 정보
 */
export const MARKET_MAP: Record<StockMarket, { label: string; color: string; bgColor: string }> = {
  KOSPI: { label: '코스피', color: 'text-blue-700', bgColor: 'bg-blue-50' },
  KOSDAQ: { label: '코스닥', color: 'text-green-700', bgColor: 'bg-green-50' },
  KONEX: { label: '코넥스', color: 'text-purple-700', bgColor: 'bg-purple-50' },
  NYSE: { label: 'NYSE', color: 'text-indigo-700', bgColor: 'bg-indigo-50' },
  NASDAQ: { label: 'NASDAQ', color: 'text-cyan-700', bgColor: 'bg-cyan-50' },
};

/**
 * 종목 상세 (관련 기사 포함)
 */
export interface StockDetail {
  stock: Stock;
  relatedArticles: StockArticle[];
  totalArticleCount: number;
  contentTypeCounts: Record<string, number>;
}

/**
 * 종목 관련 기사 (관련도 포함)
 */
export interface StockArticle {
  article: Article;
  relevanceScore: number;
}

/**
 * 종목과 연결된 클러스터 (Lane D 집계 — cluster_instrument_links)
 */
export interface StockCluster {
  clusterId: number;
  label: string | null;
  representativeArticleId: number;
  representativeTitle: string | null;
  relevanceScore: number;
  rawScore: number;
  articleCount: number;
  memberCount: number;
  computedAt: string;
}

/**
 * 종목 타임라인 응답
 */
export interface StockTimeline {
  stock: Stock;
  articles: Article[];
  totalElements: number;
  totalPages: number;
  currentPage: number;
  size: number;
}

// ==========================================
// 종목 분석 (Stock Analysis) 관련 타입
// ==========================================

/** 종목 요약 (분석 API 공통) */
export interface StockSummary {
  code: string;
  name: string;
  market: string;
  marketDisplayName: string;
  latestPrice: number | null;
  changePct: number | null;
}

/** 일봉 주가 데이터 (캔들 차트용) */
export interface StockPriceDto {
  date: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
  changePct: number | null;
}

/** 주가 조회 응답 */
export interface StockPriceResponse {
  stock: StockSummary;
  prices: StockPriceDto[];
  latestPrice: StockPriceDto | null;
  periodLabel: string;
}

/** 특정 날짜 종목 관련 기사 */
export interface StockDateArticle {
  id: number;
  contentType: string;
  contentTypeDisplayName: string;
  title: string;
  summary: string;
  originalUrl: string | null;
  importanceScore: number;
  sentiment: string;
  sentimentDisplayName: string;
  relevanceScore: number;
  publishedAt: string;
  sourceName: string;
  disclosureDetail?: {
    disclosureType: string | null;
    dartRceptNo: string | null;
    filingDate: string | null;
    reporterName: string | null;
    stockCode: string | null;
    stockName: string | null;
    impactLevel: string | null;
    impactDirection: string | null;
  } | null;
  researchDetail?: {
    securitiesFirm: string | null;
    analystName: string | null;
    targetPrice: number | null;
    investmentOpinion: string | null;
    reportDate: string | null;
    stockCode: string | null;
    stockName: string | null;
  } | null;
}

/** 특정 날짜 뉴스 응답 */
export interface StockNewsByDateResponse {
  stock: StockSummary;
  date: string;
  articles: StockDateArticle[];
  totalCount: number;
  priceInfo: StockPriceDto | null;
}

/** 일별 뉴스 밀도 요약 */
export interface DailySummaryDto {
  date: string;
  totalCount: number;
  newsCount: number;
  disclosureCount: number;
  researchCount: number;
  hasHighDisclosure: boolean;
  maxImportance: number;
  dominantSentiment: string;
  dominantSentimentDisplayName: string;
}

/** 뉴스 밀도 응답 */
export interface NewsDensityResponse {
  stock: StockSummary;
  dailySummaries: DailySummaryDto[];
}

/** 종목 검색 결과 */
export interface StockSearchResult {
  code: string;
  name: string;
  market: string;
  marketDisplayName: string;
  latestPrice: number | null;
  changePct: number | null;
}

/** 차트 기간 옵션 */
export type ChartPeriod = '1D' | '5D' | '1M' | '6M' | 'YTD' | '1Y';

/** 기간 표시 정보 */
export const PERIOD_MAP: Record<ChartPeriod, { label: string }> = {
  '1D': { label: '1일' },
  '5D': { label: '5일' },
  '1M': { label: '1개월' },
  '6M': { label: '6개월' },
  YTD: { label: '연초대비' },
  '1Y': { label: '1년' },
};
