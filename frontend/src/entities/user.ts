/**
 * 사용자 도메인 타입 (관심종목 + 포트폴리오 + 의사결정)
 * - 백엔드 DTO와 1:1 매칭
 */

export interface WatchlistItem {
  id: number;
  stockCode: string;
  alertEnabled: boolean;
  sortOrder: number;
  memo: string | null;
  createdAt: string;
}

export interface AddWatchlistRequest {
  stockCode: string;
  alertEnabled?: boolean;
  memo?: string;
}

export interface UpdateWatchlistRequest {
  alertEnabled?: boolean;
  memo?: string | null;
  sortOrder?: number;
}

export interface PortfolioItem {
  id: number;
  stockCode: string;
  quantity: number;
  avgBuyPrice: number;
  currentPrice: number | null;
  pnlPct: number | null;
  marketValue: number | null;
  memo: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AddPositionRequest {
  stockCode: string;
  quantity: number;
  buyPrice: number;
  memo?: string;
}

export interface ReducePositionRequest {
  quantity: number;
}

export type DecisionType = 'BUY' | 'SELL' | 'HOLD';

export interface DecisionRecord {
  id: number;
  stockCode: string;
  decisionType: DecisionType;
  quantity: number | null;
  price: number | null;
  signalId: number | null;
  signalSnapshot: string | null;
  memo: string | null;
  resultPrice: number | null;
  resultPnlPct: number | null;
  resultCheckedAt: string | null;
  createdAt: string;
}

export interface RecordDecisionRequest {
  stockCode: string;
  decisionType: DecisionType;
  quantity?: number;
  price?: number;
  signalId?: number;
  memo?: string;
}
