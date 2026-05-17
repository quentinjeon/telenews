'use client';

import { type FC, useState } from 'react';
import {
  Bot,
  RefreshCw,
  TrendingUp,
  TrendingDown,
  Minus,
  ShieldCheck,
  AlertTriangle,
  Activity,
  History,
} from 'lucide-react';
import { cn } from '@/lib/utils';
import type {
  AggregatedSignalResponse,
  AgentSignalResponse,
  SignalType,
} from '@/entities/signal';
import {
  SIGNAL_TYPE_MAP,
  AGENT_TYPE_MAP,
  getScoreColor,
  getScoreBgColor,
  getConfidenceLabel,
} from '@/entities/signal';
import { SignalCard } from './SignalCard';
import { useGenerateAggregatedSignal, useSignalHistory } from '../hooks/useStocks';

interface SignalPanelProps {
  stockCode: string;
  stockName?: string;
}

/** 시그널 방향 아이콘 */
const getDirectionIcon = (signalType: SignalType) => {
  if (signalType === 'STRONG_BUY' || signalType === 'BUY') return TrendingUp;
  if (signalType === 'STRONG_SELL' || signalType === 'SELL') return TrendingDown;
  return Minus;
};

/** 시그널 점수를 게이지 위치(0~100%)로 변환 */
const scoreToPercent = (score: number): number => {
  // -100 ~ +100 → 0% ~ 100%
  return Math.max(0, Math.min(100, (score + 100) / 2));
};

export const SignalPanel: FC<SignalPanelProps> = ({ stockCode, stockName }) => {
  const [activeTab, setActiveTab] = useState<'current' | 'history'>('current');
  const [latestResult, setLatestResult] = useState<AggregatedSignalResponse | null>(null);

  const generateSignal = useGenerateAggregatedSignal();
  const { data: historyData, isLoading: historyLoading } = useSignalHistory(stockCode);

  const handleGenerate = () => {
    generateSignal.mutate(
      { stockCode, request: { stockCode } },
      {
        onSuccess: (res) => {
          if (res.data) setLatestResult(res.data);
        },
      },
    );
  };

  const agg = latestResult?.aggregatedSignal;
  const signalHistory = historyData?.data ?? [];

  return (
    <div className="rounded-xl border bg-card shadow-sm">
      {/* 패널 헤더 */}
      <div className="flex items-center justify-between border-b px-5 py-3">
        <div className="flex items-center gap-2">
          <Bot className="h-5 w-5 text-primary" />
          <h3 className="text-base font-bold">AI 투자 시그널</h3>
          {stockName && (
            <span className="text-sm text-muted-foreground">— {stockName}</span>
          )}
        </div>

        <div className="flex items-center gap-2">
          {/* 탭 */}
          <div className="flex rounded-md border bg-muted/30 p-0.5">
            <button
              onClick={() => setActiveTab('current')}
              className={cn(
                'rounded-sm px-3 py-1 text-xs font-medium transition-colors',
                activeTab === 'current' ? 'bg-background shadow-sm' : 'text-muted-foreground hover:text-foreground',
              )}
            >
              <Activity className="mr-1 inline-block h-3 w-3" />
              현재 시그널
            </button>
            <button
              onClick={() => setActiveTab('history')}
              className={cn(
                'rounded-sm px-3 py-1 text-xs font-medium transition-colors',
                activeTab === 'history' ? 'bg-background shadow-sm' : 'text-muted-foreground hover:text-foreground',
              )}
            >
              <History className="mr-1 inline-block h-3 w-3" />
              이력
            </button>
          </div>

          {/* 생성 버튼 */}
          <button
            onClick={handleGenerate}
            disabled={generateSignal.isPending}
            className={cn(
              'flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium transition-colors',
              'bg-primary text-primary-foreground hover:bg-primary/90',
              'disabled:opacity-50 disabled:cursor-not-allowed',
            )}
          >
            <RefreshCw className={cn('h-3.5 w-3.5', generateSignal.isPending && 'animate-spin')} />
            {generateSignal.isPending ? '분석 중...' : '시그널 생성'}
          </button>
        </div>
      </div>

      {/* 컨텐츠 영역 */}
      <div className="p-5">
        {activeTab === 'current' ? (
          <CurrentSignalView
            result={latestResult}
            isGenerating={generateSignal.isPending}
            onGenerate={handleGenerate}
          />
        ) : (
          <SignalHistoryView
            signals={signalHistory}
            isLoading={historyLoading}
          />
        )}
      </div>
    </div>
  );
};

// ==========================================
// 현재 시그널 뷰
// ==========================================

interface CurrentSignalViewProps {
  result: AggregatedSignalResponse | null;
  isGenerating: boolean;
  onGenerate: () => void;
}

const CurrentSignalView: FC<CurrentSignalViewProps> = ({ result, isGenerating, onGenerate }) => {
  if (isGenerating) {
    return (
      <div className="flex flex-col items-center justify-center py-12">
        <div className="mb-4 h-10 w-10 animate-spin rounded-full border-2 border-muted border-t-primary" />
        <p className="text-sm font-medium text-muted-foreground">
          3개 에이전트가 분석 중입니다...
        </p>
        <p className="mt-1 text-xs text-muted-foreground">
          뉴스 감성 · 기술적 지표 · 포트폴리오 분석
        </p>
      </div>
    );
  }

  if (!result) {
    return (
      <div className="flex flex-col items-center justify-center py-12">
        <Bot className="mb-3 h-10 w-10 text-muted-foreground/30" />
        <h4 className="mb-1 text-sm font-semibold text-muted-foreground">
          아직 시그널이 없습니다
        </h4>
        <p className="mb-4 text-xs text-muted-foreground">
          &quot;시그널 생성&quot; 버튼을 클릭하면 AI 에이전트 3개가 종합 분석합니다
        </p>
        <button
          onClick={onGenerate}
          className="rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90"
        >
          첫 시그널 생성하기
        </button>
      </div>
    );
  }

  const { aggregatedSignal, newsSignal, chartSignal, portfolioSignal, consensus } = result;
  const signalInfo = SIGNAL_TYPE_MAP[aggregatedSignal.signalType];
  const DirectionIcon = getDirectionIcon(aggregatedSignal.signalType);
  const confidenceInfo = getConfidenceLabel(aggregatedSignal.confidence);

  return (
    <div className="space-y-5">
      {/* 종합 시그널 히어로 */}
      <div className={cn('rounded-xl p-5', getScoreBgColor(aggregatedSignal.score))}>
        <div className="flex items-start justify-between">
          <div>
            <div className="mb-1 text-xs text-muted-foreground">종합 판단</div>
            <div className="flex items-center gap-2">
              <DirectionIcon className={cn('h-6 w-6', signalInfo.color)} />
              <span className={cn('text-2xl font-bold', signalInfo.color)}>
                {signalInfo.label}
              </span>
            </div>
          </div>

          <div className="text-right">
            <span className={cn('text-3xl font-bold tabular-nums', getScoreColor(aggregatedSignal.score))}>
              {aggregatedSignal.score > 0 ? '+' : ''}{aggregatedSignal.score.toFixed(1)}
            </span>
            <div className="mt-0.5 text-[10px] text-muted-foreground">점수 (-100 ~ +100)</div>
          </div>
        </div>

        {/* 점수 게이지 */}
        <div className="mt-4">
          <div className="relative h-2 rounded-full bg-gradient-to-r from-blue-400 via-gray-300 to-red-400">
            <div
              className="absolute -top-1 h-4 w-4 rounded-full border-2 border-white bg-foreground shadow"
              style={{ left: `calc(${scoreToPercent(aggregatedSignal.score)}% - 8px)` }}
            />
          </div>
          <div className="mt-1 flex justify-between text-[9px] text-muted-foreground">
            <span>강력 매도</span>
            <span>관망</span>
            <span>강력 매수</span>
          </div>
        </div>

        {/* 신뢰도 + 합의도 */}
        <div className="mt-4 flex items-center gap-4">
          <div className="flex items-center gap-1.5">
            <ShieldCheck className="h-3.5 w-3.5 text-muted-foreground" />
            <span className="text-xs text-muted-foreground">신뢰도:</span>
            <span className={cn('text-xs font-semibold', confidenceInfo.color)}>
              {(aggregatedSignal.confidence * 100).toFixed(0)}%
            </span>
          </div>
          <div className="flex items-center gap-1.5">
            <AlertTriangle className="h-3.5 w-3.5 text-muted-foreground" />
            <span className="text-xs text-muted-foreground">합의도:</span>
            <span className="text-xs font-semibold">{consensus.description}</span>
          </div>
        </div>

        {/* 근거 */}
        {aggregatedSignal.rationale && (
          <p className="mt-3 text-xs leading-relaxed text-muted-foreground">
            {aggregatedSignal.rationale}
          </p>
        )}
      </div>

      {/* 3개 에이전트 시그널 그리드 */}
      <div>
        <h4 className="mb-3 text-sm font-semibold text-muted-foreground">에이전트별 분석</h4>
        <div className="grid gap-3 sm:grid-cols-3">
          {newsSignal && <SignalCard signal={newsSignal} />}
          {chartSignal && <SignalCard signal={chartSignal} />}
          {portfolioSignal && <SignalCard signal={portfolioSignal} />}
          {!newsSignal && !chartSignal && !portfolioSignal && (
            <p className="col-span-3 py-4 text-center text-xs text-muted-foreground">
              개별 에이전트 시그널이 없습니다
            </p>
          )}
        </div>
      </div>
    </div>
  );
};

// ==========================================
// 시그널 이력 뷰
// ==========================================

interface SignalHistoryViewProps {
  signals: AgentSignalResponse[];
  isLoading: boolean;
}

const SignalHistoryView: FC<SignalHistoryViewProps> = ({ signals, isLoading }) => {
  if (isLoading) {
    return (
      <div className="space-y-3">
        {Array.from({ length: 3 }).map((_, i) => (
          <div key={i} className="h-20 animate-pulse rounded-lg bg-muted" />
        ))}
      </div>
    );
  }

  if (signals.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center py-12">
        <History className="mb-3 h-8 w-8 text-muted-foreground/30" />
        <p className="text-sm text-muted-foreground">시그널 이력이 없습니다</p>
      </div>
    );
  }

  // AGGREGATED만 필터링하여 종합 시그널 이력 표시 (백엔드 AgentType.AGGREGATED 와 일치)
  const aggregatorSignals = signals.filter((s) => s.agentType === 'AGGREGATED');
  const displaySignals = aggregatorSignals.length > 0 ? aggregatorSignals : signals;

  return (
    <div className="space-y-3">
      {displaySignals.map((signal) => (
        <SignalCard key={signal.id} signal={signal} compact />
      ))}
    </div>
  );
};
