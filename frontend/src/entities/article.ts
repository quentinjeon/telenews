/**
 * 통합 콘텐츠 아티클 도메인 타입 (뉴스/공시/리서치)
 * - 백엔드 ArticleResponse DTO와 동일
 */
export interface Article {
  id: number;
  title: string;
  summary: string;
  originalContent: string;
  originalUrl: string | null;
  author: string | null;
  thumbnailUrl: string | null;
  keywords: string[];
  category: ArticleCategory;
  categoryDisplayName: string;
  contentType: ContentType;
  contentTypeDisplayName: string;
  importanceScore: number;
  sentiment: Sentiment;
  sentimentDisplayName: string;
  sourceType: SourceType;
  status: ArticleStatus;
  channelId: number;
  publishedAt: string | null;
  createdAt: string;
  viewCount: number;
  publishedBy: 'AUTO' | 'SEMI_AUTO' | 'MANUAL';
  feedScore: number;
  disclosureDetail?: DisclosureDetail | null;
  researchDetail?: ResearchDetail | null;
  /** 소스 매체명 (라이선스 출처 표기용) */
  sourceName?: string | null;
  /** 소스 채널의 저작권 라이선스 등급 */
  sourceLicenseTier?: 'OPEN' | 'STANDARD' | 'AI_RESTRICTED' | 'HEADLINE_ONLY' | 'BLOCKED';
}

/** 정렬 옵션 */
export type ArticleSortOption = 'latest' | 'ranked' | 'popular' | 'important';

export const SORT_OPTIONS: { value: ArticleSortOption; label: string }[] = [
  { value: 'latest', label: '최신순' },
  { value: 'ranked', label: '추천순' },
  { value: 'popular', label: '인기순' },
  { value: 'important', label: '중요도순' },
];

/**
 * 공시 상세 정보 (백엔드 DisclosureDetailResponse DTO와 동일)
 */
export interface DisclosureDetail {
  dartRceptNo: string | null;
  dartCorpCode: string | null;
  disclosureType: string | null;
  filingDate: string | null;
  reporterName: string | null;
  stockCode: string | null;
  stockName: string | null;
  /** HIGH / MEDIUM / LOW — 공시 유형별 임팩트 수준 */
  impactLevel: 'HIGH' | 'MEDIUM' | 'LOW' | null;
  /** UP / DOWN / NEUTRAL — 공시 자체의 호재/악재/중립 */
  impactDirection: 'UP' | 'DOWN' | 'NEUTRAL' | null;
}

/**
 * 증권사 리서치 상세 정보 (백엔드 ResearchDetailResponse DTO와 동일)
 * - article.contentType === 'RESEARCH' 일 때만 채워짐
 */
export interface ResearchDetail {
  securitiesFirm: string | null;
  analystName: string | null;
  targetPrice: number | null;
  investmentOpinion: string | null;
  reportDate: string | null;
  stockCode: string | null;
  stockName: string | null;
}

/**
 * 어드민 큐레이션용 아티클 (추가 필드 포함)
 */
export interface AdminArticle {
  id: number;
  title: string;
  summary: string;
  originalContent: string;
  originalUrl: string | null;
  author: string | null;
  thumbnailUrl: string | null;
  keywords: string[];
  category: string;
  contentType: string;
  importanceScore: number;
  sentiment: string;
  sourceType: string;
  status: ArticleStatus;
  reviewedBy: string | null;
  reviewedAt: string | null;
  rejectReason: string | null;
  editorNote: string | null;
  publishedAt: string | null;
  channelId: number;
  createdAt: string;
  updatedAt: string;
}

/**
 * 콘텐츠 유형 — 통합 콘텐츠 모델 핵심 구분자
 */
export type ContentType = 'NEWS' | 'DISCLOSURE' | 'RESEARCH';

/**
 * 뉴스 소스 유형
 */
export type SourceType = 'TELEGRAM' | 'NEWS_OUTLET' | 'DART' | 'KIND' | 'SECURITIES';

/**
 * 아티클 상태 — 8단계 큐레이션 워크플로우
 */
export type ArticleStatus =
  | 'DRAFT'
  | 'SUMMARIZED'
  | 'REVIEW_PENDING'
  | 'IN_REVIEW'
  | 'PUBLISHED'
  | 'AUTO_PUBLISHED'
  | 'REJECTED'
  | 'ON_HOLD'
  | 'ARCHIVED';

/**
 * 뉴스 카테고리 — 금융 중심 (백엔드 ArticleCategory enum과 동일)
 * - 투자 도메인 9종 + SPORTS/ENTERTAINMENT/SOCIETY 3종 + OTHERS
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
  | 'SPORTS'
  | 'ENTERTAINMENT'
  | 'SOCIETY'
  | 'DISCLOSURE'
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
  SPORTS: { label: '스포츠', emoji: '⚽' },
  ENTERTAINMENT: { label: '연예', emoji: '🎬' },
  SOCIETY: { label: '사회', emoji: '🏙️' },
  DISCLOSURE: { label: '공시', emoji: '📋' },
  OTHERS: { label: '기타', emoji: '📌' },
};

/**
 * 알 수 없는 카테고리 fallback (백엔드가 신규 카테고리를 보냈을 때 안전망)
 */
export const FALLBACK_CATEGORY_INFO = { label: '기타', emoji: '📌' } as const;
export const FALLBACK_SENTIMENT_INFO = { label: '중립', color: 'text-gray-500' } as const;
export const FALLBACK_CONTENT_TYPE_INFO = {
  label: '뉴스',
  emoji: '📰',
  color: 'text-blue-700',
  bgColor: 'bg-blue-50',
} as const;

/**
 * 감성 표시 정보
 */
export const SENTIMENT_MAP: Record<Sentiment, { label: string; color: string }> = {
  POSITIVE: { label: '긍정', color: 'text-green-600' },
  NEGATIVE: { label: '부정', color: 'text-red-600' },
  NEUTRAL: { label: '중립', color: 'text-gray-500' },
};

/**
 * 아티클 상태 표시 정보
 */
export const STATUS_MAP: Record<ArticleStatus, { label: string; color: string; bgColor: string }> = {
  DRAFT: { label: '초안', color: 'text-gray-600', bgColor: 'bg-gray-100' },
  SUMMARIZED: { label: 'AI 요약 완료', color: 'text-blue-600', bgColor: 'bg-blue-100' },
  REVIEW_PENDING: { label: '검토 대기', color: 'text-amber-600', bgColor: 'bg-amber-100' },
  IN_REVIEW: { label: '검토 중', color: 'text-purple-600', bgColor: 'bg-purple-100' },
  PUBLISHED: { label: '발행됨', color: 'text-green-600', bgColor: 'bg-green-100' },
  AUTO_PUBLISHED: { label: '자동 발행', color: 'text-emerald-600', bgColor: 'bg-emerald-100' },
  REJECTED: { label: '반려됨', color: 'text-red-600', bgColor: 'bg-red-100' },
  ON_HOLD: { label: '보류', color: 'text-orange-600', bgColor: 'bg-orange-100' },
  ARCHIVED: { label: '보관됨', color: 'text-gray-500', bgColor: 'bg-gray-100' },
};

/**
 * 콘텐츠 유형 표시 정보
 */
export const CONTENT_TYPE_MAP: Record<ContentType, { label: string; emoji: string; color: string; bgColor: string }> = {
  NEWS: { label: '뉴스', emoji: '📰', color: 'text-blue-700', bgColor: 'bg-blue-50' },
  DISCLOSURE: { label: '공시', emoji: '📋', color: 'text-amber-700', bgColor: 'bg-amber-50' },
  RESEARCH: { label: '리서치', emoji: '📊', color: 'text-purple-700', bgColor: 'bg-purple-50' },
};

/**
 * 전체 콘텐츠 유형 목록 (필터 UI용)
 */
export const ALL_CONTENT_TYPES: ContentType[] = ['NEWS', 'DISCLOSURE', 'RESEARCH'];

/**
 * 소스 타입 표시 정보
 */
export const SOURCE_TYPE_MAP: Record<SourceType, { label: string; emoji: string }> = {
  TELEGRAM: { label: '텔레그램', emoji: '📡' },
  NEWS_OUTLET: { label: '신문사', emoji: '📰' },
  DART: { label: 'DART 공시', emoji: '📋' },
  KIND: { label: 'KIND 공시', emoji: '🏛️' },
  SECURITIES: { label: '증권사', emoji: '📊' },
};

export const FALLBACK_SOURCE_TYPE_INFO = { label: '소스', emoji: '🔗' } as const;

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
 * 어드민 큐레이션 큐 응답
 */
export interface CurationQueueResponse {
  articles: AdminArticle[];
  totalElements: number;
  totalPages: number;
  currentPage: number;
  size: number;
}

/**
 * 큐레이션 통계
 */
export interface CurationStats {
  draftCount: number;
  summarizedCount: number;
  reviewPendingCount: number;
  inReviewCount: number;
  publishedCount: number;
  autoPublishedCount: number;
  rejectedCount: number;
  onHoldCount: number;
  totalPending: number;
  totalProcessed: number;
}

/**
 * 아티클 검색 쿼리 파라미터
 */
export interface ArticleSearchQuery {
  keyword?: string;
  category?: ArticleCategory;
  contentType?: ContentType;
  channelId?: number;
  page?: number;
  size?: number;
}

/**
 * 카테고리별 플레이스홀더 색상 (이미지 없을 때 배경)
 */
export const CATEGORY_GRADIENT_MAP: Record<ArticleCategory, string> = {
  ECONOMY: 'from-amber-100 to-amber-50',
  STOCK: 'from-green-100 to-green-50',
  CRYPTO: 'from-orange-100 to-orange-50',
  FOREX: 'from-blue-100 to-blue-50',
  REAL_ESTATE: 'from-cyan-100 to-cyan-50',
  TECH: 'from-violet-100 to-violet-50',
  STARTUP: 'from-pink-100 to-pink-50',
  POLITICS: 'from-slate-200 to-slate-100',
  GLOBAL: 'from-teal-100 to-teal-50',
  SPORTS: 'from-sky-100 to-sky-50',
  ENTERTAINMENT: 'from-rose-100 to-rose-50',
  SOCIETY: 'from-zinc-200 to-zinc-100',
  DISCLOSURE: 'from-indigo-100 to-indigo-50',
  OTHERS: 'from-gray-100 to-gray-50',
};

export const FALLBACK_CATEGORY_GRADIENT = 'from-gray-100 to-gray-50' as const;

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
  'SPORTS',
  'ENTERTAINMENT',
  'SOCIETY',
  'DISCLOSURE',
  'OTHERS',
];
