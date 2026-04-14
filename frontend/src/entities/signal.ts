/**
 * 에이전트 시그널 도메인 타입
 * 백엔드 AgentSignalDtos.kt와 동일 구조
 */

/** 에이전트 유형 */
export type AgentType = 'NEWS_AGENT' | 'CHART_AGENT' | 'PORTFOLIO_AGENT' | 'AGGREGATOR';

/** 시그널 유형 */
export type SignalType = 'STRONG_BUY' | 'BUY' | 'HOLD' | 'SELL' | 'STRONG_SELL';

/** 요인 유형 */
export type FactorType = 'NEWS_SENTIMENT' | 'NEWS_VOLUME' | 'NEWS_IMPORTANCE' | 'DISCLOSURE_IMPACT'
  | 'TECHNICAL_RSI' | 'TECHNICAL_MACD' | 'TECHNICAL_BOLLINGER' | 'TECHNICAL_MA' | 'TECHNICAL_VOLUME'
  | 'PORTFOLIO_WEIGHT' | 'PORTFOLIO_PNL' | 'PORTFOLIO_CONCENTRATION'
  | 'AGENT_NEWS' | 'AGENT_CHART' | 'AGENT_PORTFOLIO';

/** 시그널 표시 정보 */
export const SIGNAL_TYPE_MAP: Record<SignalType, { label: string; color: string; bgColor: string; emoji: string }> = {
  STRONG_BUY: { label: '강력 매수', color: 'text-red-600', bgColor: 'bg-red-50', emoji: '🔴' },
  BUY: { label: '매수', color: 'text-red-500', bgColor: 'bg-red-50/50', emoji: '🟠' },
  HOLD: { label: '관망', color: 'text-gray-600', bgColor: 'bg-gray-50', emoji: '⚪' },
  SELL: { label: '매도', color: 'text-blue-500', bgColor: 'bg-blue-50/50', emoji: '🔵' },
  STRONG_SELL: { label: '강력 매도', color: 'text-blue-600', bgColor: 'bg-blue-50', emoji: '🟣' },
};

/** 에이전트 표시 정보 */
export const AGENT_TYPE_MAP: Record<AgentType, { label: string; emoji: string; description: string }> = {
  NEWS_AGENT: { label: '뉴스 분석', emoji: '📰', description: '뉴스 감성·중요도·밀도 기반' },
  CHART_AGENT: { label: '차트 분석', emoji: '📊', description: 'RSI·MACD·볼린저·이동평균 기반' },
  PORTFOLIO_AGENT: { label: '포트폴리오', emoji: '💼', description: '보유 비중·손익·리스크 기반' },
  AGGREGATOR: { label: '종합 의견', emoji: '🤖', description: '3개 에이전트 가중 합산' },
};

/** 개별 시그널 응답 */
export interface AgentSignalResponse {
  id: number;
  stockCode: string;
  agentType: AgentType;
  signalType: SignalType;
  signalDisplayName: string;
  score: number;
  confidence: number;
  rationale: string;
  dataWindowStart: string | null;
  dataWindowEnd: string | null;
  isExpired: boolean;
  factors: SignalFactorResponse[];
  createdAt: string;
}

/** 시그널 요인 응답 */
export interface SignalFactorResponse {
  id: number | null;
  factorType: FactorType;
  factorName: string;
  factorValue: number | null;
  factorScore: number;
  description: string | null;
  relatedArticleId: number | null;
  relatedIndicator: string | null;
}

/** 통합 시그널 응답 */
export interface AggregatedSignalResponse {
  aggregatedSignal: AgentSignalResponse;
  newsSignal: AgentSignalResponse | null;
  chartSignal: AgentSignalResponse | null;
  portfolioSignal: AgentSignalResponse | null;
  consensus: ConsensusResponse;
}

/** 합의도 응답 */
export interface ConsensusResponse {
  level: string;
  confidenceBonus: number;
  description: string;
}

/** 기술적 지표 응답 */
export interface TechnicalIndicatorResponse {
  stockCode: string;
  tradeDate: string;
  rsi14: number | null;
  macdLine: number | null;
  macdSignal: number | null;
  macdHistogram: number | null;
  bollingerUpper: number | null;
  bollingerMiddle: number | null;
  bollingerLower: number | null;
  ma5: number | null;
  ma20: number | null;
  ma60: number | null;
  ma120: number | null;
  trendDirection: string | null;
  maAlignment: string | null;
}

/** 시그널 생성 요청 */
export interface GenerateSignalRequest {
  stockCode: string;
  userId?: number;
}

/**
 * 시그널 점수를 -100 ~ +100 범위에서 색상으로 변환
 */
export const getScoreColor = (score: number): string => {
  if (score >= 60) return 'text-red-600';
  if (score >= 20) return 'text-red-400';
  if (score >= -19) return 'text-gray-500';
  if (score >= -59) return 'text-blue-400';
  return 'text-blue-600';
};

/**
 * 시그널 점수 배경색
 */
export const getScoreBgColor = (score: number): string => {
  if (score >= 60) return 'bg-red-50';
  if (score >= 20) return 'bg-red-50/50';
  if (score >= -19) return 'bg-gray-50';
  if (score >= -59) return 'bg-blue-50/50';
  return 'bg-blue-50';
};

/**
 * 신뢰도 레벨
 */
export const getConfidenceLabel = (confidence: number): { label: string; color: string } => {
  if (confidence >= 0.8) return { label: '매우 높음', color: 'text-green-600' };
  if (confidence >= 0.6) return { label: '높음', color: 'text-green-500' };
  if (confidence >= 0.4) return { label: '보통', color: 'text-yellow-500' };
  if (confidence >= 0.2) return { label: '낮음', color: 'text-orange-500' };
  return { label: '매우 낮음', color: 'text-red-500' };
};
