'use client';

import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import { Flame, Users, Newspaper, BadgeCheck, ChevronRight } from 'lucide-react';
import type { TrendingCluster } from '@/entities/cluster';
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
        compact ? 'min-h-[140px]' : 'min-h-[180px]'
      }`}
    >
      <div className="flex items-start justify-between gap-2">
        <Badge variant="outline" className={`text-xs font-medium ${categoryClass}`}>
          {cluster.categoryDisplayName}
        </Badge>
        <div className="flex items-center gap-1 text-xs text-muted-foreground">
          <Flame className="h-3.5 w-3.5 text-orange-500" aria-hidden />
          <span className="font-medium tabular-nums">
            {cluster.trendingScore.toFixed(2)}
          </span>
        </div>
      </div>

      <h3 className="mt-2 line-clamp-2 text-base font-semibold leading-snug text-card-foreground group-hover:text-primary">
        {title}
      </h3>

      {!compact && summary && (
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
