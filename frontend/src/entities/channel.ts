/**
 * 채널/뉴스소스 도메인 타입
 * - 백엔드 ChannelResponse DTO와 동일
 */
export interface Channel {
  id: number;
  telegramId: string | null;
  name: string;
  username: string | null;
  description: string | null;
  status: ChannelStatus;
  sourceType: ChannelSourceType;
  rssUrl: string | null;
  websiteUrl: string | null;
  logoUrl: string | null;
  reliabilityScore: number;
  scrapeIntervalSeconds: number;
  lastScrapedAt: string | null;
  createdAt: string;
  licensePolicy: ChannelLicensePolicy;
}

/**
 * 채널 저작권 라이선스 정책
 */
export type LicenseTier = 'OPEN' | 'STANDARD' | 'AI_RESTRICTED' | 'HEADLINE_ONLY' | 'BLOCKED';

export interface ChannelLicensePolicy {
  tier: LicenseTier;
  allowFullContentStorage: boolean;
  allowAiInput: boolean;
  allowDerivativeEmbedding: boolean;
  allowImageStorage: boolean;
  allowImageProxy: boolean;
  maxQuoteChars: number;
  attributionRequired: boolean;
  sourceUrlRequired: boolean;
  retentionDays: number | null;
  policyNote: string | null;
}

export interface UpdateLicensePolicyRequest {
  tier: LicenseTier;
  allowFullContentStorage?: boolean;
  allowAiInput?: boolean;
  allowDerivativeEmbedding?: boolean;
  allowImageStorage?: boolean;
  allowImageProxy?: boolean;
  maxQuoteChars?: number;
  attributionRequired?: boolean;
  sourceUrlRequired?: boolean;
  retentionDays?: number | null;
  policyNote?: string | null;
}

/**
 * Tier별 표시 정보
 */
export const LICENSE_TIER_INFO: Record<
  LicenseTier,
  { label: string; description: string; badgeClass: string }
> = {
  OPEN: {
    label: 'OPEN',
    description: '자체/CC/공공. 전체 자유',
    badgeClass: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  },
  STANDARD: {
    label: 'STANDARD',
    description: '본문 휘발 사용, 헤드라인 + 자체 요약 노출',
    badgeClass: 'bg-blue-100 text-blue-800 border-blue-200',
  },
  AI_RESTRICTED: {
    label: 'AI 제한',
    description: 'AI 학습 금지 명시. 헤드라인 + 발췌만 LLM 입력',
    badgeClass: 'bg-amber-100 text-amber-800 border-amber-200',
  },
  HEADLINE_ONLY: {
    label: '헤드라인만',
    description: '제목 + URL만 저장. 클릭 시 원문 새 탭',
    badgeClass: 'bg-orange-100 text-orange-800 border-orange-200',
  },
  BLOCKED: {
    label: '차단',
    description: '수집 자체 금지',
    badgeClass: 'bg-red-100 text-red-800 border-red-200',
  },
};

export type ChannelStatus = 'ACTIVE' | 'INACTIVE';

export type ChannelSourceType = 'TELEGRAM' | 'NEWS_OUTLET';

/**
 * 텔레그램 채널 등록 요청
 */
export interface CreateChannelRequest {
  name: string;
  telegramUrl: string;
  description?: string;
  scrapeIntervalSeconds?: number;
}

/**
 * 신문사/RSS 소스 등록 요청
 */
export interface CreateNewsOutletRequest {
  name: string;
  rssUrl: string;
  websiteUrl?: string;
  description?: string;
  logoUrl?: string;
  scrapeIntervalSeconds?: number;
}

/**
 * 채널/소스 수정 요청
 */
export interface UpdateChannelRequest {
  name?: string;
  description?: string;
  scrapeIntervalSeconds?: number;
  rssUrl?: string;
  websiteUrl?: string;
  logoUrl?: string;
}

/**
 * 소스 타입 표시 정보
 */
export const CHANNEL_SOURCE_TYPE_MAP: Record<ChannelSourceType, { label: string; emoji: string }> = {
  TELEGRAM: { label: '텔레그램', emoji: '📡' },
  NEWS_OUTLET: { label: '신문사/언론사', emoji: '📰' },
};
