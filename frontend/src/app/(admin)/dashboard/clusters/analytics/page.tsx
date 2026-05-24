'use client';

import { useState } from 'react';
import Link from 'next/link';
import { Loader2, ListChecks, RefreshCw } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import {
  useClusterAnalyticsByCategory,
  useClusterAnalyticsSummary,
  useClusterAnalyticsTimeline,
} from '@/features/clusters/hooks/useClusters';
import { ClusterAnalyticsKpiCards } from '@/features/clusters/components/ClusterAnalyticsKpiCards';
import { ClusterDistributionBars } from '@/features/clusters/components/ClusterDistributionBars';
import { ClusterTimelineChart } from '@/features/clusters/components/ClusterTimelineChart';
import { CLUSTER_STATUS_LABEL } from '@/entities/cluster';

const WINDOW_OPTIONS: { label: string; hours: number }[] = [
  { label: '24시간', hours: 24 },
  { label: '7일', hours: 168 },
  { label: '30일', hours: 720 },
];

const TIMELINE_OPTIONS: { label: string; hours: number; interval: 'DAY' | 'HOUR' }[] = [
  { label: '24시간 (시간별)', hours: 24, interval: 'HOUR' },
  { label: '7일 (일별)', hours: 168, interval: 'DAY' },
  { label: '30일 (일별)', hours: 720, interval: 'DAY' },
];

const STATUS_COLOR: Record<string, string> = {
  PENDING_REVIEW: 'bg-amber-500/80',
  AUTO_PUBLISHED: 'bg-blue-500/80',
  PUBLISHED: 'bg-green-500/80',
  REJECTED: 'bg-red-500/80',
  ARCHIVED: 'bg-gray-500/70',
};

export default function ClusterAnalyticsPage() {
  const [summaryWindow, setSummaryWindow] = useState(24);
  const [timelineOpt, setTimelineOpt] = useState(TIMELINE_OPTIONS[1]);

  const summaryQ = useClusterAnalyticsSummary(summaryWindow);
  const categoryQ = useClusterAnalyticsByCategory();
  const timelineQ = useClusterAnalyticsTimeline(
    timelineOpt.hours,
    timelineOpt.interval,
  );

  const summary = summaryQ.data?.data;
  const categories = categoryQ.data?.data ?? [];
  const timeline = timelineQ.data?.data;

  const handleRefresh = () => {
    summaryQ.refetch();
    categoryQ.refetch();
    timelineQ.refetch();
  };

  return (
    <div className="space-y-6">
      {/* 헤더 */}
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">클러스터링 대시보드</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            지나간 클러스터링 결과를 한눈에 — KPI, 시계열, 카테고리 분포, 멤버 수 분포.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Link href="/dashboard/clusters">
            <Button variant="outline" className="gap-2 whitespace-nowrap">
              <ListChecks className="h-4 w-4" />
              큐레이션
            </Button>
          </Link>
          <Button
            variant="outline"
            className="gap-2"
            onClick={handleRefresh}
            disabled={summaryQ.isFetching || categoryQ.isFetching || timelineQ.isFetching}
          >
            <RefreshCw
              className={cn(
                'h-4 w-4',
                (summaryQ.isFetching || categoryQ.isFetching || timelineQ.isFetching) &&
                  'animate-spin',
              )}
            />
            새로고침
          </Button>
        </div>
      </div>

      {/* 윈도우 셀렉터 */}
      <div className="flex flex-wrap items-center gap-2 text-sm">
        <span className="text-muted-foreground">요약 윈도우:</span>
        {WINDOW_OPTIONS.map((opt) => (
          <button
            key={opt.hours}
            onClick={() => setSummaryWindow(opt.hours)}
            className={cn(
              'rounded-full px-3 py-1 text-xs font-medium transition-colors',
              summaryWindow === opt.hours
                ? 'bg-primary text-primary-foreground'
                : 'bg-muted text-muted-foreground hover:bg-muted/80',
            )}
          >
            {opt.label}
          </button>
        ))}
      </div>

      {/* KPI 카드 */}
      {summaryQ.isLoading ? (
        <div className="flex items-center justify-center py-12">
          <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
        </div>
      ) : summary ? (
        <ClusterAnalyticsKpiCards summary={summary} />
      ) : summaryQ.isError ? (
        <ErrorCard message="KPI 를 불러오지 못했습니다." />
      ) : null}

      {/* 시계열 차트 */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between gap-2 pb-2">
          <CardTitle className="text-base">신규 vs 발행 시계열</CardTitle>
          <div className="flex items-center gap-1 rounded-lg bg-muted p-1 text-xs">
            {TIMELINE_OPTIONS.map((opt) => {
              const active = timelineOpt.label === opt.label;
              return (
                <button
                  key={opt.label}
                  onClick={() => setTimelineOpt(opt)}
                  className={cn(
                    'rounded-md px-2.5 py-1 font-medium transition-colors',
                    active
                      ? 'bg-background shadow-sm'
                      : 'text-muted-foreground hover:text-foreground',
                  )}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </CardHeader>
        <CardContent>
          {timelineQ.isLoading ? (
            <div className="flex h-[220px] items-center justify-center">
              <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
            </div>
          ) : timeline ? (
            <ClusterTimelineChart points={timeline.points} interval={timeline.interval} />
          ) : (
            <ErrorCard message="시계열 데이터를 불러오지 못했습니다." />
          )}
        </CardContent>
      </Card>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* 상태 분포 */}
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-base">상태별 분포</CardTitle>
          </CardHeader>
          <CardContent>
            {summary ? (
              <ClusterDistributionBars
                rows={summary.statusDistribution.map((s) => ({
                  label: CLUSTER_STATUS_LABEL[s.status] ?? s.statusDisplayName,
                  value: s.count,
                  color: STATUS_COLOR[s.status],
                }))}
              />
            ) : (
              <SkeletonRows />
            )}
          </CardContent>
        </Card>

        {/* 멤버 수 분포 */}
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-base">멤버 수 분포</CardTitle>
          </CardHeader>
          <CardContent>
            {summary ? (
              <ClusterDistributionBars
                rows={summary.memberDistribution.map((b) => ({
                  label: `${b.bucket}명`,
                  value: b.count,
                  color: bucketColor(b.bucket),
                }))}
              />
            ) : (
              <SkeletonRows />
            )}
            <p className="mt-3 text-xs text-muted-foreground">
              1명 단독 클러스터가 많을수록 흡수율(같은 토픽 결합)이 낮다는 의미입니다.
            </p>
          </CardContent>
        </Card>
      </div>

      {/* 카테고리별 분포 */}
      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-base">카테고리별 분포 + 발행율</CardTitle>
        </CardHeader>
        <CardContent>
          {categoryQ.isLoading ? (
            <SkeletonRows />
          ) : categories.length > 0 ? (
            <ClusterDistributionBars
              rows={categories.map((c) => ({
                label: c.categoryDisplayName,
                value: c.total,
                subLabel: `${(c.publishRate * 100).toFixed(0)}% 발행`,
                color: 'bg-indigo-500/80',
              }))}
            />
          ) : (
            <p className="py-8 text-center text-sm text-muted-foreground">
              카테고리 데이터가 없습니다.
            </p>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

function SkeletonRows() {
  return (
    <div className="space-y-2">
      {Array.from({ length: 5 }).map((_, i) => (
        <div key={i} className="h-7 animate-pulse rounded-md bg-muted" />
      ))}
    </div>
  );
}

function ErrorCard({ message }: { message: string }) {
  return (
    <div className="rounded-lg border border-destructive/40 bg-destructive/10 p-4 text-sm text-destructive">
      {message}
    </div>
  );
}

function bucketColor(bucket: string): string {
  switch (bucket) {
    case '1':
      return 'bg-gray-500/70';
    case '2-5':
      return 'bg-blue-500/80';
    case '6-10':
      return 'bg-emerald-500/80';
    case '11+':
      return 'bg-amber-500/80';
    default:
      return 'bg-blue-500/80';
  }
}
