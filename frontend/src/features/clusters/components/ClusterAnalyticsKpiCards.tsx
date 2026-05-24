'use client';

import { Card, CardContent } from '@/components/ui/card';
import {
  Activity,
  CheckCircle2,
  Clock,
  Layers,
  TrendingUp,
} from 'lucide-react';
import type { ClusterAnalyticsSummary } from '@/entities/cluster';

interface Props {
  summary: ClusterAnalyticsSummary;
}

export function ClusterAnalyticsKpiCards({ summary }: Props) {
  const items = [
    {
      title: '전체 클러스터',
      value: summary.totalClusters.toLocaleString('ko-KR'),
      hint: `최근 ${summary.windowHours}h 기준`,
      icon: <Layers className="h-5 w-5 text-blue-600" />,
      color: 'bg-blue-50',
    },
    {
      title: '활성 클러스터',
      value: summary.activeClusters.toLocaleString('ko-KR'),
      hint: '검토 대기 + 발행 + 자동 발행',
      icon: <Activity className="h-5 w-5 text-emerald-600" />,
      color: 'bg-emerald-50',
    },
    {
      title: '검토 대기',
      value: summary.pendingReview.toLocaleString('ko-KR'),
      hint: '큐레이션 필요',
      icon: <Clock className="h-5 w-5 text-amber-600" />,
      color: 'bg-amber-50',
    },
    {
      title: '발행 완료',
      value: (summary.published + summary.autoPublished).toLocaleString('ko-KR'),
      hint: `자동 ${summary.autoPublished.toLocaleString('ko-KR')} · 수동 ${summary.published.toLocaleString('ko-KR')}`,
      icon: <CheckCircle2 className="h-5 w-5 text-green-600" />,
      color: 'bg-green-50',
    },
    {
      title: '평균 멤버 수',
      value: summary.avgMembers.toFixed(2),
      hint: `평균 출처 ${summary.avgSources.toFixed(2)}개`,
      icon: <Layers className="h-5 w-5 text-violet-600" />,
      color: 'bg-violet-50',
    },
    {
      title: '평균 트렌딩 점수',
      value: summary.avgTrendingScore.toFixed(2),
      hint: `신뢰 매체 비율 ${(summary.trustedSourceRatio * 100).toFixed(0)}%`,
      icon: <TrendingUp className="h-5 w-5 text-rose-600" />,
      color: 'bg-rose-50',
    },
  ];

  return (
    <div className="grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-6">
      {items.map((item) => (
        <Card key={item.title} className={item.color}>
          <CardContent className="py-4">
            <div className="flex items-center gap-3">
              <div className="rounded-md bg-background/60 p-2">{item.icon}</div>
              <div className="min-w-0">
                <div className="truncate text-xs text-muted-foreground">{item.title}</div>
                <div className="text-2xl font-bold">{item.value}</div>
                <div className="mt-0.5 truncate text-[10px] text-muted-foreground">
                  {item.hint}
                </div>
              </div>
            </div>
          </CardContent>
        </Card>
      ))}
    </div>
  );
}

