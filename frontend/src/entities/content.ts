/**
 * AI 콘텐츠 생성 시스템 도메인 타입
 */

export type OutputFormat = 'TWITTER' | 'BLOG' | 'NEWSLETTER' | 'REPORT';
export type SelectionMode = 'MANUAL' | 'LATEST_N' | 'CLUSTERED';
export type ContentJobStatus = 'PENDING' | 'REFINING' | 'GENERATING' | 'COMPLETED' | 'FAILED';
export type ContentStatus = 'DRAFT' | 'APPROVED' | 'PUBLISHED' | 'REJECTED';

export const OUTPUT_FORMAT_MAP: Record<OutputFormat, string> = {
  TWITTER: '🐦 트위터 스레드',
  BLOG: '📝 블로그 포스트',
  NEWSLETTER: '📧 뉴스레터',
  REPORT: '📊 투자 리포트',
};

export const CONTENT_JOB_STATUS_MAP: Record<ContentJobStatus, string> = {
  PENDING: '대기 중',
  REFINING: '정제 중',
  GENERATING: '생성 중',
  COMPLETED: '완료',
  FAILED: '실패',
};

export const CONTENT_STATUS_MAP: Record<ContentStatus, string> = {
  DRAFT: '초안',
  APPROVED: '승인됨',
  PUBLISHED: '발행됨',
  REJECTED: '반려됨',
};

export interface ContentJobSource {
  rank: number;
  articleId: number;
  title: string;
  summary: string;
  contentType: string;
  category: string;
  importanceScore: number;
  sentiment: string;
  publishedAt: string | null;
}

export interface GeneratedContent {
  id: number;
  jobId: number;
  outputFormat: OutputFormat;
  contentBody: string;
  contentMeta: TwitterMeta | BlogMeta | null;
  qualityScore: number | null;
  status: ContentStatus;
  approvedBy: number | null;
  approvedAt: string | null;
  rejectionReason: string | null;
  editedBody: string | null;
  isEdited: boolean;
  createdAt: string;
}

export interface ContentJob {
  id: number;
  title: string;
  outputFormat: OutputFormat;
  selectionMode: SelectionMode;
  status: ContentJobStatus;
  retryCount: number;
  errorMessage: string | null;
  sources: ContentJobSource[];
  refinedContext: RefinedContext | null;
  generatedContent: GeneratedContent | null;
  createdAt: string;
  updatedAt: string;
}

export interface ContentJobStatus_ {
  jobId: number;
  status: ContentJobStatus;
  retryCount: number;
  errorMessage: string | null;
}

export interface RefinedContext {
  core_message: string;
  key_points: Array<{ point: string; importance: number }>;
  market_impact: string;
  risk_factors: string[];
  overall_sentiment: string;
  overall_importance: number;
  suggested_tags: string[];
}

export interface TwitterMeta {
  tweet_count: number;
  tweets: Array<{ index: number; text: string; char_count: number }>;
  hashtags: string[];
  estimated_engagement: 'HIGH' | 'MEDIUM' | 'LOW';
  warnings?: string[];
}

export interface BlogMeta {
  title: string;
  meta_description: string;
  seo_keywords: string[];
  word_count: number;
  reading_time_min: number;
  warnings?: string[];
}

// ===== Request Types =====

export interface CreateManualJobRequest {
  title: string;
  outputFormat: OutputFormat;
  articleIds: number[];
  /** 1회성 system 프롬프트 override (DB 영속화 없음). PRD 20260518-content-make-prompt-control-prd.md F1 */
  promptOverride?: string;
}

export interface CreateLatestNJobRequest {
  title: string;
  outputFormat: OutputFormat;
  filterContentType?: string;
  filterCategory?: string;
  filterMinScore: number;
  filterHoursAgo: number;
  filterN: number;
  /** 1회성 system 프롬프트 override (DB 영속화 없음). PRD 20260518-content-make-prompt-control-prd.md F1 */
  promptOverride?: string;
}

export interface SuggestJobTitleRequest {
  articleIds?: number[];
  filterContentType?: string;
  filterCategory?: string;
  filterMinScore?: number;
  filterHoursAgo?: number;
  filterN?: number;
}

export interface SuggestJobTitleResponse {
  suggestedTitle: string;
}

export interface PreviewSourcesRequest {
  filterContentType?: string;
  filterCategory?: string;
  filterMinScore: number;
  filterHoursAgo: number;
  filterN: number;
}

export interface PreviewSourcesResponse {
  totalCount: number;
  sources: ContentJobSource[];
}

export interface ContentJobCreatedResponse {
  jobId: number;
  status: string;
  estimatedSeconds: number;
  pollingUrl: string;
}
