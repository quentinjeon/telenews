/**
 * 클러스터 도메인 타입 (Phase 4.8 — 클러스터링 큐레이션)
 */

export type ClusterStatus =
  | 'PENDING_REVIEW'
  | 'AUTO_PUBLISHED'
  | 'PUBLISHED'
  | 'REJECTED'
  | 'ARCHIVED';

export type ClusterContentType = 'NEWS' | 'DISCLOSURE' | 'RESEARCH';

export type ImpactDirection = 'UP' | 'DOWN' | 'NEUTRAL';

/** 클러스터 단위 분봉 임팩트 (Area 1 백엔드 산출 → Area 7 UI 노출) */
export interface ClusterIntradayImpact {
  /** 가중 평균 가격 변화율(%) — 양수 상승, 음수 하락 */
  priceChangePct: number;
  /** 거래량 증폭률 — 1.0 baseline, 5.0 = 5배 폭증 */
  volumeAmplification: number;
  /** 최대 거래량 분봉 — 발행 시각 기준 분 오프셋 (음수 가능) */
  peakVolumeMinute: number;
  impactDirection: ImpactDirection;
  /** 0~1 정규화 통합 임팩트 점수 */
  impactScore: number;
  memberSampleSize: number;
  windowMinutes: number;
  updatedAt: string;
}

export const IMPACT_DIRECTION_LABEL: Record<ImpactDirection, string> = {
  UP: '상승',
  DOWN: '하락',
  NEUTRAL: '횡보',
};

export const IMPACT_DIRECTION_COLOR: Record<ImpactDirection, string> = {
  UP: 'bg-red-50 text-red-700 border-red-200',
  DOWN: 'bg-blue-50 text-blue-700 border-blue-200',
  NEUTRAL: 'bg-slate-50 text-slate-600 border-slate-200',
};

/** 공시 클러스터 감성 — DisclosureClusterSentimentAggregator 결과 (B2/B3) */
export type DisclosureSentimentLevel = 'HIGH' | 'MEDIUM' | 'LOW';
export type DisclosureSentimentDirection = 'UP' | 'DOWN' | 'NEUTRAL';

export interface DisclosureSentiment {
  /** HIGH / MEDIUM / LOW — 멤버 중 최고 레벨 */
  level: DisclosureSentimentLevel;
  /** UP / DOWN / NEUTRAL — 가중 다수결 */
  direction: DisclosureSentimentDirection;
  sampleSize: number;
  netSignal: number;
}

export const DISCLOSURE_SENTIMENT_DIRECTION_LABEL: Record<DisclosureSentimentDirection, string> = {
  UP: '호재',
  DOWN: '악재',
  NEUTRAL: '중립',
};

export const DISCLOSURE_SENTIMENT_DIRECTION_COLOR: Record<DisclosureSentimentDirection, string> = {
  UP: 'bg-red-100 text-red-800 border-red-300',
  DOWN: 'bg-blue-100 text-blue-800 border-blue-300',
  NEUTRAL: 'bg-slate-100 text-slate-700 border-slate-300',
};

export const DISCLOSURE_SENTIMENT_LEVEL_LABEL: Record<DisclosureSentimentLevel, string> = {
  HIGH: '강',
  MEDIUM: '중',
  LOW: '약',
};

export const CLUSTER_STATUS_LABEL: Record<ClusterStatus, string> = {
  PENDING_REVIEW: '검토 대기',
  AUTO_PUBLISHED: '자동 발행',
  PUBLISHED: '발행',
  REJECTED: '반려',
  ARCHIVED: '보관',
};

export const CLUSTER_STATUS_COLOR: Record<ClusterStatus, string> = {
  PENDING_REVIEW: 'bg-yellow-100 text-yellow-800 border-yellow-300',
  AUTO_PUBLISHED: 'bg-blue-100 text-blue-800 border-blue-300',
  PUBLISHED: 'bg-green-100 text-green-800 border-green-300',
  REJECTED: 'bg-red-100 text-red-800 border-red-300',
  ARCHIVED: 'bg-gray-100 text-gray-700 border-gray-300',
};

export interface ClusterSummary {
  id: number;
  representativeArticleId: number;
  label: string | null;
  contentType: ClusterContentType;
  category: string;
  categoryDisplayName: string;
  memberCount: number;
  sourceCount: number;
  avgImportance: number;
  hasTrustedSource: boolean;
  status: ClusterStatus;
  statusDisplayName: string;
  firstSeenAt: string;
  lastUpdatedAt: string;
  publishedAt: string | null;
  isAutoPublishEligible: boolean;
  trendingScore: number;
  intradayImpact?: ClusterIntradayImpact | null;
}

/** 메인 피드 "지금 뜨는 이슈" 카드용 */
export interface TrendingCluster {
  id: number;
  label: string | null;
  representativeArticleId: number;
  representativeTitle: string;
  representativeSummary: string | null;
  category: string;
  categoryDisplayName: string;
  contentType: ClusterContentType;
  memberCount: number;
  sourceCount: number;
  avgImportance: number;
  hasTrustedSource: boolean;
  firstSeenAt: string;
  lastUpdatedAt: string;
  trendingScore: number;
  topSourceNames: string[];
  /** AI 생성 1줄 임팩트 헤드라인 (없으면 null) */
  aiHook?: string | null;
  intradayImpact?: ClusterIntradayImpact | null;
  /** 공시 클러스터 감성 (DISCLOSURE contentType 일 때만 존재) */
  disclosureSentiment?: DisclosureSentiment | null;
}

export interface ClusterMember {
  articleId: number;
  title: string;
  sourceName: string;
  publishedAt: string | null;
  importanceScore: number;
  similarity: number;
  isRepresentative: boolean;
  articleStatus: string;
}

export interface ClusterDetail {
  cluster: ClusterSummary;
  members: ClusterMember[];
}

export interface ClusterStats {
  pendingReview: number;
  autoPublishedToday: number;
  publishedToday: number;
  rejected: number;
  archived: number;
  totalActive: number;
  avgMembersPerCluster: number;
}

export interface ClusterPipelineRunResult {
  embedding: { total: number; succeeded: number; failed: number };
  clustering: { total: number; absorbed: number; createdNew: number; skipped: number };
  publishing: {
    evaluated: number;
    autoPublished: number;
    skipped: number;
    articlesPublished: number;
  };
}

// ===== 분석 대시보드 =====

export interface StatusCount {
  status: ClusterStatus;
  statusDisplayName: string;
  count: number;
}

export interface BucketCount {
  bucket: string;
  count: number;
}

export interface ClusterAnalyticsSummary {
  windowHours: number;
  totalClusters: number;
  activeClusters: number;
  pendingReview: number;
  autoPublished: number;
  published: number;
  rejected: number;
  archived: number;
  avgMembers: number;
  avgSources: number;
  avgTrendingScore: number;
  trustedSourceRatio: number;
  statusDistribution: StatusCount[];
  memberDistribution: BucketCount[];
}

export interface CategoryBreakdown {
  category: string;
  categoryDisplayName: string;
  total: number;
  published: number;
  pendingReview: number;
  rejected: number;
  archived: number;
  publishRate: number;
}

export interface TimelinePoint {
  bucket: string;
  createdCount: number;
  publishedCount: number;
}

export interface ClusterTimelineResponse {
  interval: 'DAY' | 'HOUR';
  windowHours: number;
  points: TimelinePoint[];
}

// ===== 분봉 임팩트 (Area 7) =====

/** 분봉 1개 캔들 — lightweight-charts 호환 (time 은 ISO LocalDateTime 문자열) */
export interface IntradayCandlePoint {
  time: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
  /** true = 공시 발행 시각 이후 */
  afterPublish: boolean;
}

/** 클러스터 멤버 한 건의 분봉 임팩트 — 발행 시각 ±윈도우 캔들 + 종합 메트릭 */
export interface ClusterMemberIntraday {
  articleId: number;
  title: string;
  stockCode: string;
  stockName: string | null;
  disclosureType: string | null;
  /** KST LocalDateTime (장 외 시간이면 직전 거래일 15:00 으로 매핑됨) */
  filingTime: string;
  candles: IntradayCandlePoint[];
  priceChangePct: number;
  volumeAmplification: number;
  peakVolumeMinute: number;
  baselineAvgVolume: number;
  avgVolumeAfter: number;
  /** "MIN_1" | "MIN_5" */
  interval: string;
}

export interface ClusterIntradayResponse {
  clusterId: number;
  impact: ClusterIntradayImpact | null;
  members: ClusterMemberIntraday[];
}
