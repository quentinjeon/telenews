'use client';

import { useMemo, useState } from 'react';
import { Flame, Loader2, RefreshCw, TrendingUp } from 'lucide-react';
import type { TrendingCluster } from '@/entities/cluster';
import { Button } from '@/components/ui/button';
import { useArticleFilterStore } from '@/features/articles/stores/articleFilterStore';
import { useTrendingClusters } from '../hooks/useClusters';
import { TrendingClusterCard } from './TrendingClusterCard';
import { ClusterDetailDialog } from './ClusterDetailDialog';

const WINDOW_OPTIONS = [
  { value: 6, label: '6시간' },
  { value: 12, label: '12시간' },
  { value: 24, label: '24시간' },
];

/**
 * 메인 피드 상단 "🔥 지금 뜨는 이슈" 섹션
 * - articleFilterStore.category와 자동 연동
 * - 시간 윈도우 선택 (6/12/24h)
 * - 카드 클릭 시 클러스터 멤버 다이얼로그 표시
 */
export function TrendingClustersSection() {
  const { category } = useArticleFilterStore();
  const [windowHours, setWindowHours] = useState<number>(12);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [dialogOpen, setDialogOpen] = useState(false);

  const filters = useMemo(
    () => ({
      category: category ?? undefined,
      windowHours,
      minMembers: 2,
      limit: 12,
    }),
    [category, windowHours],
  );

  const { data, isLoading, isFetching, refetch } = useTrendingClusters(filters);
  const clusters: TrendingCluster[] = data?.data ?? [];

  const handleClick = (c: TrendingCluster) => {
    setSelectedId(c.id);
    setDialogOpen(true);
  };

  return (
    <section
      aria-labelledby="trending-heading"
      className="mb-6 rounded-xl border bg-gradient-to-br from-orange-50/60 via-amber-50/40 to-rose-50/30 p-4 dark:from-orange-950/20 dark:via-amber-950/10 dark:to-rose-950/10"
    >
      <header className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Flame className="h-5 w-5 text-orange-500" aria-hidden />
          <h2 id="trending-heading" className="text-base font-bold text-foreground">
            지금 뜨는 이슈
            {category && (
              <span className="ml-2 text-sm font-medium text-muted-foreground">
                · {category}
              </span>
            )}
          </h2>
          {clusters.length > 0 && (
            <span className="rounded-full bg-orange-100 px-2 py-0.5 text-[11px] font-semibold text-orange-700 dark:bg-orange-900/30 dark:text-orange-300">
              {clusters.length}
            </span>
          )}
        </div>

        <div className="flex items-center gap-1">
          <div className="flex rounded-md border bg-background p-0.5">
            {WINDOW_OPTIONS.map((opt) => (
              <button
                key={opt.value}
                type="button"
                onClick={() => setWindowHours(opt.value)}
                className={`px-2 py-0.5 text-xs font-medium transition ${
                  windowHours === opt.value
                    ? 'rounded bg-primary text-primary-foreground'
                    : 'text-muted-foreground hover:text-foreground'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
          <Button
            variant="ghost"
            size="icon"
            className="h-7 w-7"
            onClick={() => refetch()}
            disabled={isFetching}
            aria-label="새로고침"
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${isFetching ? 'animate-spin' : ''}`}
            />
          </Button>
        </div>
      </header>

      {isLoading && (
        <div className="flex h-24 items-center justify-center text-sm text-muted-foreground">
          <Loader2 className="mr-2 h-4 w-4 animate-spin" /> 트렌딩 분석 중...
        </div>
      )}

      {!isLoading && clusters.length === 0 && (
        <div className="flex h-24 flex-col items-center justify-center gap-1 text-center text-sm text-muted-foreground">
          <TrendingUp className="h-5 w-5 opacity-60" />
          최근 {windowHours}시간 내 활성 클러스터가 없습니다.
        </div>
      )}

      {!isLoading && clusters.length > 0 && (
        <>
          {/* 모바일: 가로 스크롤 카루젤
              -mx-3 / px-3 — 부모(app/page.tsx) 의 모바일 root padding `px-3` (12px) 과 정확히 매칭.
              이전 -mx-4(16px) 였을 때 4px each side viewport 초과 → 페이지 가로 overflow 발생. */}
          <div className="-mx-3 flex gap-3 overflow-x-auto px-3 pb-1 sm:hidden">
            {clusters.map((c) => (
              <div key={c.id} className="w-[72vw] shrink-0">
                <TrendingClusterCard cluster={c} onClick={handleClick} compact />
              </div>
            ))}
          </div>
          {/* sm 이상: 그리드 */}
          <div className="hidden gap-3 sm:grid sm:grid-cols-2 lg:grid-cols-3">
            {clusters.map((c) => (
              <TrendingClusterCard key={c.id} cluster={c} onClick={handleClick} />
            ))}
          </div>
        </>
      )}

      <ClusterDetailDialog
        clusterId={selectedId}
        open={dialogOpen}
        onOpenChange={(o) => {
          setDialogOpen(o);
          if (!o) setSelectedId(null);
        }}
      />
    </section>
  );
}
