/**
 * 뉴스 아티클 도메인 타입
 * - 백엔드 ArticleResponse DTO와 동일
 */
export interface Article {
  id: number;
  title: string;
  summary: string;
  originalContent: string;
  keywords: string[];
  category: ArticleCategory;
  categoryDisplayName: string;
  importanceScore: number;
  sentiment: Sentiment;
  sentimentDisplayName: string;
  channelId: number;
  publishedAt: string | null;
  createdAt: string;
}

/**
 * 뉴스 카테고리 — 금융 중심 (백엔드 ArticleCategory enum과 동일)
 */
export type ArticleCategory =
  | 'ECONOMY'
  | 'STOCK'
  | 'CRYPTO'
  | 'FOREX'
  | 'REAL_ESTATE'
  | 'TECH'
  | 'STARTUP'
  | 'POLITICS'
  | 'GLOBAL'
  | 'OTHERS';

/**
 * 감성 분석 결과
 */
export type Sentiment = 'POSITIVE' | 'NEGATIVE' | 'NEUTRAL';

/**
 * 카테고리 표시 정보
 */
export const CATEGORY_MAP: Record<ArticleCategory, { label: string; emoji: string }> = {
  ECONOMY: { label: '경제', emoji: '💰' },
  STOCK: { label: '주식', emoji: '📈' },
  CRYPTO: { label: '암호화폐', emoji: '₿' },
  FOREX: { label: '외환', emoji: '💱' },
  REAL_ESTATE: { label: '부동산', emoji: '🏠' },
  TECH: { label: 'IT/기술', emoji: '💻' },
  STARTUP: { label: '스타트업', emoji: '🚀' },
  POLITICS: { label: '정치', emoji: '🏛️' },
  GLOBAL: { label: '해외', emoji: '🌍' },
  OTHERS: { label: '기타', emoji: '📌' },
};

/**
 * 감성 표시 정보
 */
export const SENTIMENT_MAP: Record<Sentiment, { label: string; color: string }> = {
  POSITIVE: { label: '긍정', color: 'text-green-600' },
  NEGATIVE: { label: '부정', color: 'text-red-600' },
  NEUTRAL: { label: '중립', color: 'text-gray-500' },
};

/**
 * 아티클 목록 응답 (백엔드 ArticleListResponse와 동일)
 */
export interface ArticleListResponse {
  articles: Article[];
  totalElements: number;
  totalPages: number;
  currentPage: number;
  size: number;
}

/**
 * 아티클 검색 쿼리 파라미터
 */
export interface ArticleSearchQuery {
  keyword?: string;
  category?: ArticleCategory;
  channelId?: number;
  page?: number;
  size?: number;
}

/**
 * 전체 카테고리 목록 (필터 UI용)
 */
export const ALL_CATEGORIES: ArticleCategory[] = [
  'ECONOMY',
  'STOCK',
  'CRYPTO',
  'FOREX',
  'REAL_ESTATE',
  'TECH',
  'STARTUP',
  'POLITICS',
  'GLOBAL',
  'OTHERS',
];
