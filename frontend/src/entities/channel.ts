/**
 * 텔레그램 채널 도메인 타입
 * - 백엔드 ChannelResponse DTO와 동일
 */
export interface Channel {
  id: number;
  telegramId: string;
  name: string;
  username: string | null;
  description: string | null;
  status: ChannelStatus;
  scrapeIntervalSeconds: number;
  lastScrapedAt: string | null;
  createdAt: string;
}

export type ChannelStatus = 'ACTIVE' | 'INACTIVE';

/**
 * 채널 등록 요청
 */
export interface CreateChannelRequest {
  name: string;
  telegramUrl: string;
  description?: string;
  scrapeIntervalSeconds?: number;
}

/**
 * 채널 수정 요청
 */
export interface UpdateChannelRequest {
  name?: string;
  description?: string;
  scrapeIntervalSeconds?: number;
}
