'use client';

import { type FC, useState } from 'react';
import {
  ChevronDown,
  ChevronUp,
  Newspaper,
  BarChart3,
  Briefcase,
  Bot,
  TrendingUp,
  TrendingDown,
  Minus,
} from 'lucide-react';
import { cn } from '@/lib/utils';
import type { AgentSignalResponse, AgentType, SignalType } from '@/entities/signal';
import {
  SIGNAL_TYPE_MAP,
  AGENT_TYPE_MAP,
  getScoreColor,
  getConfidenceLabel,
} from '@/entities/signal';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';

interface SignalCardProps {
  signal: AgentSignalResponse;
  compact?: boolean;
}

/** 에이전트 아이콘 매핑 */
const AGENT_ICON: Record<AgentType, typeof Newspaper> = {
  NEWS_AGENT: Newspaper,
  CHART_AGENT: BarChart3,
  PORTFOLIO_AGENT: Briefcase,
  AGGREGATED: Bot,
};

/** 시그널 방향 아이콘 */
const getDirectionIcon = (signalType: SignalType) => {
  if (signalType === 'STRONG_BUY' || signalType === 'BUY') return TrendingUp;
  if (signalType === 'STRONG_SELL' || signalType === 'SELL') return TrendingDown;
  return Minus;
};

export const SignalCard: FC<SignalCardProps> = ({ signal, compact = false }) => {
  const [isExpanded, setIsExpanded] = useState(false);

  const agentInfo = AGENT_TYPE_MAP[signal.agentType];
  const signalInfo = SIGNAL_TYPE_MAP[signal.signalType];
  const AgentIcon = AGENT_ICON[signal.agentType];
  const DirectionIcon = getDirectionIcon(signal.signalType);
  const confidenceInfo = getConfidenceLabel(signal.confidence);

  return (
    <div
      className={cn(
        'rounded-lg border bg-card transition-shadow hover:shadow-sm',
        signal.isExpired && 'opacity-60',
        compact ? 'p-3' : 'p-4',
      )}
    >
      {/* 헤더: 에이전트 이름 + 시그널 */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <AgentIcon className="h-4 w-4 text-muted-foreground" />
          <span className="text-sm font-medium">{agentInfo.label}</span>
          {signal.isExpired && (
            <span className="rounded bg-gray-100 px-1.5 py-0.5 text-[10px] text-gray-500">만료</span>
          )}
        </div>

        <div className="flex items-center gap-2">
          {/* 시그널 뱃지 */}
          <span
            className={cn(
              'flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-semibold',
              signalInfo.bgColor,
              signalInfo.color,
            )}
          >
            <DirectionIcon className="h-3 w-3" />
            {signalInfo.label}
          </span>
        </div>
      </div>

      {/* 점수 + 신뢰도 */}
      <div className="mt-3 flex items-end justify-between">
        <div className="flex items-baseline gap-3">
          <span className={cn('text-2xl font-bold tabular-nums', getScoreColor(signal.score))}>
            {signal.score > 0 ? '+' : ''}{signal.score.toFixed(1)}
          </span>
          <div className="flex flex-col">
            <span className="text-[10px] text-muted-foreground">신뢰도</span>
            <span className={cn('text-xs font-medium', confidenceInfo.color)}>
              {(signal.confidence * 100).toFixed(0)}% ({confidenceInfo.label})
            </span>
          </div>
        </div>
        <span className="text-[10px] text-muted-foreground">
          {formatDistanceToNow(new Date(signal.createdAt), { addSuffix: true, locale: ko })}
        </span>
      </div>

      {/* 근거 (rationale) */}
      {!compact && signal.rationale && (
        <p className="mt-2 text-xs leading-relaxed text-muted-foreground">{signal.rationale}</p>
      )}

      {/* 요인 펼치기/접기 */}
      {signal.factors.length > 0 && (
        <div className="mt-2">
          <button
            onClick={() => setIsExpanded(!isExpanded)}
            className="flex items-center gap-1 text-[11px] text-muted-foreground hover:text-foreground"
          >
            {isExpanded ? <ChevronUp className="h-3 w-3" /> : <ChevronDown className="h-3 w-3" />}
            요인 분석 ({signal.factors.length}개)
          </button>

          {isExpanded && (
            <div className="mt-2 space-y-1.5">
              {signal.factors.map((factor, idx) => (
                <div
                  key={factor.id ?? idx}
                  className="flex items-center justify-between rounded bg-muted/50 px-2.5 py-1.5"
                >
                  <div className="flex-1 min-w-0">
                    <span className="text-xs font-medium">{factor.factorName}</span>
                    {factor.description && (
                      <p className="truncate text-[10px] text-muted-foreground">{factor.description}</p>
                    )}
                  </div>
                  <span
                    className={cn(
                      'ml-2 text-xs font-semibold tabular-nums',
                      getScoreColor(factor.factorScore),
                    )}
                  >
                    {factor.factorScore > 0 ? '+' : ''}{factor.factorScore.toFixed(1)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
