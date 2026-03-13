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
}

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
