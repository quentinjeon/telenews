/**
 * 뉴스 송출 시점 ± 윈도우 분봉 임팩트 분석 응답 타입
 */

export type IntradayIntervalType = 'MIN_1' | 'MIN_5';

export interface IntradayCandle {
  /** KST LocalDateTime ISO 문자열 (예: "2026-05-19T10:15:00") */
  time: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
  /** publishedAt 이후 분봉인지 */
  afterPublish: boolean;
}

export interface BaselineMetrics {
  avgVolume: number;
  avgClose: number;
  sampleSize: number;
}

export interface ImpactMetrics {
  volumeSpikeRatio: number;
  priceChangePct: number;
  avgVolumeAfter: number;
  maxVolumeAfter: number;
  peakMinutesAfter: number;
}

export interface NewsImpactResponse {
  articleId: number;
  stockCode: string;
  stockName: string;
  market: string;
  publishedAt: string;
  interval: IntradayIntervalType;
  windowMinutes: number;
  candles: IntradayCandle[];
  baseline: BaselineMetrics;
  impact: ImpactMetrics;
  cacheHit: boolean;
  message?: string | null;
}
