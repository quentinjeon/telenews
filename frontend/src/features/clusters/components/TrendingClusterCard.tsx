'use client';

import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import {
  Flame,
  Users,
  Newspaper,
  BadgeCheck,
  ChevronRight,
  Sparkles,
  TrendingUp,
  TrendingDown,
  Minus,
  Activity,
} from 'lucide-react';
import type { TrendingCluster } from '@/entities/cluster';
import {
  DISCLOSURE_SENTIMENT_DIRECTION_COLOR,
  DISCLOSURE_SENTIMENT_DIRECTION_LABEL,
  DISCLOSURE_SENTIMENT_LEVEL_LABEL,
} from '@/entities/cluster';
import { Card } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';

interface Props {
  cluster: TrendingCluster;
  onClick?: (cluster: TrendingCluster) => void;
  compact?: boolean;
}

const CATEGORY_COLOR: Record<string, string> = {
  ECONOMY: 'bg-blue-100 text-blue-800 border-blue-200',
  STOCK: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  TECH: 'bg-violet-100 text-violet-800 border-violet-200',
  POLITICS: 'bg-rose-100 text-rose-800 border-rose-200',
  GLOBAL: 'bg-amber-100 text-amber-800 border-amber-200',
  CRYPTO: 'bg-orange-100 text-orange-800 border-orange-200',
  REAL_ESTATE: 'bg-teal-100 text-teal-800 border-teal-200',
  STARTUP: 'bg-fuchsia-100 text-fuchsia-800 border-fuchsia-200',
  FOREX: 'bg-cyan-100 text-cyan-800 border-cyan-200',
  SPORTS: 'bg-lime-100 text-lime-800 border-lime-200',
  ENTERTAINMENT: 'bg-pink-100 text-pink-800 border-pink-200',
  SOCIETY: 'bg-slate-100 text-slate-800 border-slate-200',
  OTHERS: 'bg-gray-100 text-gray-700 border-gray-200',
};

export function TrendingClusterCard({ cluster, onClick, compact = false }: Props) {
  const categoryClass = CATEGORY_COLOR[cluster.category] ?? CATEGORY_COLOR.OTHERS;
  const title = cluster.representativeTitle.split('\n')[0].trim().slice(0, 80);
  const summary = cluster.representativeSummary
    ? cluster.representativeSummary.replace(/\n+/g, ' ').slice(0, 130)
    : null;

  const updatedAt = formatDistanceToNow(new Date(cluster.lastUpdatedAt), {
    addSuffix: true,
    locale: ko,
  });

  return (
    <Card
      role="button"
      tabIndex={0}
      onClick={() => onClick?.(cluster)}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onClick?.(cluster);
        }
      }}
      className={`group cursor-pointer border bg-card p-4 shadow-sm transition hover:shadow-md hover:border-primary/30 ${
        compact ? 'min-h-[140px]' : 'min-h-[160px] sm:min-h-[200px]'
      }`}
    >
      <div className="flex items-start justify-between gap-2">
        <Badge variant="outline" className={`text-xs font-medium ${categoryClass}`}>
          {cluster.categoryDisplayName}
        </Badge>
        <div className="flex items-center gap-2 text-xs text-muted-foreground">
          {cluster.disclosureSentiment && (
            <DisclosureSentimentBadge sentiment={cluster.disclosureSentiment} />
          )}
          {cluster.intradayImpact && (
            <IntradayImpactBadge impact={cluster.intradayImpact} />
          )}
          <div className="flex items-center gap-1">
            <Flame className="h-3.5 w-3.5 text-orange-500" aria-hidden />
            <span className="font-medium tabular-nums">
              {cluster.trendingScore.toFixed(2)}
            </span>
          </div>
        </div>
      </div>

      {cluster.aiHook && (
        <p
          className="mt-2 line-clamp-2 text-sm font-bold leading-tight text-foreground group-hover:text-primary"
          title={cluster.aiHook}
        >
          <Sparkles className="mr-1 inline-block h-3.5 w-3.5 -translate-y-0.5 text-amber-500" aria-hidden />
          {cluster.aiHook}
        </p>
      )}

      <h3
        className={`line-clamp-2 leading-snug text-card-foreground ${
          cluster.aiHook
            ? 'mt-1 text-xs font-normal text-muted-foreground'
            : 'mt-2 text-base font-semibold group-hover:text-primary'
        }`}
      >
        {title}
      </h3>

      {!compact && summary && !cluster.aiHook && (
        <p className="mt-1.5 line-clamp-2 text-xs text-muted-foreground">{summary}</p>
      )}

      <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-muted-foreground">
        <span className="inline-flex items-center gap-1">
          <Users className="h-3.5 w-3.5" />
          <strong className="text-foreground">{cluster.memberCount}</strong>건
        </span>
        <span className="inline-flex items-center gap-1">
          <Newspaper className="h-3.5 w-3.5" />
          <strong className="text-foreground">{cluster.sourceCount}</strong>개 소스
        </span>
        {cluster.hasTrustedSource && (
          <span className="inline-flex items-center gap-1 text-blue-600">
            <BadgeCheck className="h-3.5 w-3.5" />
            신뢰 매체
          </span>
        )}
      </div>

      <div className="mt-2 flex items-center justify-between text-[11px] text-muted-foreground">
        <span className="truncate">
          {cluster.topSourceNames.slice(0, 3).join(' · ')}
        </span>
        <span className="inline-flex items-center gap-0.5 whitespace-nowrap">
          {updatedAt}
          <ChevronRight className="h-3.5 w-3.5 opacity-0 transition group-hover:translate-x-0.5 group-hover:opacity-100" />
        </span>
      </div>
    </Card>
  );
}

/**
 * 분봉 임팩트 배지 — UP/DOWN/NEUTRAL 색상 + 가격% + 거래량 배수.
 * 데이터 없거나 sampleSize 0 인 클러스터는 호출 측에서 렌더 안 함.
 */
function IntradayImpactBadge({
  impact,
}: {
  impact: NonNullable<TrendingCluster['intradayImpact']>;
}) {
  if (impact.memberSampleSize === 0) return null;

  const isUp = impact.impactDirection === 'UP';
  const isDown = impact.impactDirection === 'DOWN';
  const color = isUp
    ? 'text-red-600 bg-red-50 border-red-200'
    : isDown
      ? 'text-blue-600 bg-blue-50 border-blue-200'
      : 'text-slate-600 bg-slate-50 border-slate-200';
  const Icon = isUp ? TrendingUp : isDown ? TrendingDown : Minus;
  const sign = impact.priceChangePct > 0 ? '+' : '';
  const priceLabel = `${sign}${impact.priceChangePct.toFixed(1)}%`;
  const volLabel =
    impact.volumeAmplification >= 1.5
      ? `vol ×${impact.volumeAmplification.toFixed(1)}`
      : null;

  const title = `공시 직후 ±${impact.windowMinutes}분 — 가격 ${priceLabel}${
    volLabel ? `, 거래량 ${impact.volumeAmplification.toFixed(2)}배` : ''
  } (n=${impact.memberSampleSize})`;

  return (
    <span
      title={title}
      className={`inline-flex items-center gap-1 rounded-full border px-1.5 py-0.5 text-xs font-semibold tabular-nums ${color}`}
    >
      <Icon className="h-3 w-3" aria-hidden />
      <span>{priceLabel}</span>
      {volLabel && (
        <span className="inline-flex items-center gap-0.5 opacity-90">
          <Activity className="h-2.5 w-2.5" aria-hidden />
          {impact.volumeAmplification.toFixed(1)}×
        </span>
      )}
    </span>
  );
}

/**
 * 공시 클러스터 감성 배지 (B4) — 공시 자체의 호재/악재/중립 + 강도.
 * IntradayImpact 가 "공시 후 시장 반응 가격%"라면, 이 배지는 "공시 자체 분류".
 * 두 신호를 나란히 표시해 사용자가 직관적으로 비교 가능 — 예: "호재(공시) + −1.2%(시장)".
 *
 * 데이터 소스:
 *   - backend DisclosureClusterSentimentAggregator (DisclosureDetail.impactLevel × impactDirection 가중 집계)
 *   - DISCLOSURE contentType 클러스터에만 채워짐 (NEWS 는 null → 비렌더)
 */
function DisclosureSentimentBadge({
  sentiment,
}: {
  sentiment: NonNullable<TrendingCluster['disclosureSentiment']>;
}) {
  if (sentiment.sampleSize === 0) return null;

  const dirLabel = DISCLOSURE_SENTIMENT_DIRECTION_LABEL[sentiment.direction];
  const lvlLabel = DISCLOSURE_SENTIMENT_LEVEL_LABEL[sentiment.level];
  const colorClass = DISCLOSURE_SENTIMENT_DIRECTION_COLOR[sentiment.direction];
  const Icon =
    sentiment.direction === 'UP'
      ? TrendingUp
      : sentiment.direction === 'DOWN'
        ? TrendingDown
        : Minus;
  const title = `공시 ${dirLabel}·${lvlLabel} (멤버 ${sentiment.sampleSize}건, 순신호 ${sentiment.netSignal.toFixed(1)})`;

  return (
    <span
      title={title}
      className={`inline-flex items-center gap-1 rounded-full border px-1.5 py-0.5 text-xs font-semibold ${colorClass}`}
    >
      <Icon className="h-3 w-3" aria-hidden />
      <span>{dirLabel}</span>
      <span className="opacity-70">·{lvlLabel}</span>
    </span>
  );
}
