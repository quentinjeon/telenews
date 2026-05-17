'use client';

import { useState } from 'react';
import { toast } from 'sonner';
import { CategoryAnchorCard } from './CategoryAnchorCard';
import { useAnchorList, useAnchorStats, useReclassify, useReembedAll } from '../hooks/useAnchors';

const CONFIDENCE_COLORS: Record<string, string> = {
  high: 'text-emerald-600',
  mid: 'text-amber-600',
  low: 'text-rose-600',
};

function confidenceBucket(conf: number): keyof typeof CONFIDENCE_COLORS {
  if (conf >= 0.7) return 'high';
  if (conf >= 0.4) return 'mid';
  return 'low';
}

export function CategoryAnchorManager() {
  const { data: anchors = [], isLoading } = useAnchorList();
  const { data: stats } = useAnchorStats();
  const reembedAll = useReembedAll();
  const reclassify = useReclassify();
  const [reclassifyLimit, setReclassifyLimit] = useState(5000);

  const onReembed = async () => {
    try {
      const r = await reembedAll.mutateAsync();
      toast.success(
        `재임베딩 완료: ${r?.succeeded ?? 0}/${r?.total ?? 0} (실패 ${r?.failed ?? 0})`,
      );
    } catch (e) {
      toast.error(`재임베딩 실패: ${(e as Error).message}`);
    }
  };

  const onReclassify = async () => {
    if (!confirm(`최대 ${reclassifyLimit}건 기사를 재분류합니다. 진행하시겠습니까?`)) return;
    try {
      const r = await reclassify.mutateAsync(reclassifyLimit);
      toast.success(
        `재분류 완료: 분류=${r?.classified ?? 0}, OTHERS=${r?.lowConfidenceOrOthers ?? 0}, 스킵=${r?.skipped ?? 0} / 전체=${r?.totalProcessed ?? 0}`,
      );
    } catch (e) {
      toast.error(`재분류 실패: ${(e as Error).message}`);
    }
  };

  return (
    <div className="p-6 space-y-6">
      <div className="flex items-start justify-between gap-4 flex-wrap">
        <div>
          <h1 className="text-2xl font-bold">하이브리드 카테고리 분류 관리</h1>
          <p className="text-sm text-muted-foreground mt-1">
            카테고리 anchor 텍스트 + 가중치 편집, 임베딩 갱신, 전체 재분류
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            onClick={onReembed}
            disabled={reembedAll.isPending}
            className="px-3 py-2 text-sm rounded border hover:bg-muted disabled:opacity-50"
          >
            {reembedAll.isPending ? '재임베딩 중...' : '전체 anchor 재임베딩'}
          </button>
          <input
            type="number"
            min={100}
            max={60000}
            step={1000}
            value={reclassifyLimit}
            onChange={(e) => setReclassifyLimit(Number.parseInt(e.target.value) || 5000)}
            className="w-24 px-2 py-2 text-sm rounded border bg-background"
          />
          <button
            onClick={onReclassify}
            disabled={reclassify.isPending}
            className="px-3 py-2 text-sm rounded bg-primary text-primary-foreground hover:opacity-90 disabled:opacity-50"
          >
            {reclassify.isPending ? '재분류 중...' : '전체 재분류 실행'}
          </button>
        </div>
      </div>

      {stats && (
        <div className="rounded-lg border bg-card p-4">
          <h2 className="font-semibold mb-3">분류 통계</h2>
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-6 gap-3 text-sm mb-4">
            <Stat label="총 기사" value={stats.totalArticles.toLocaleString()} />
            <Stat label="HYBRID" value={stats.classifiedHybrid.toLocaleString()} />
            <Stat label="RULE" value={stats.classifiedRule.toLocaleString()} />
            <Stat label="AI" value={stats.classifiedAi.toLocaleString()} />
            <Stat label="NONE" value={stats.notClassified.toLocaleString()} />
            <Stat
              label="평균 신뢰도"
              value={stats.avgConfidence.toFixed(2)}
              valueClass={CONFIDENCE_COLORS[confidenceBucket(stats.avgConfidence)]}
            />
          </div>
          <div className="space-y-1">
            {stats.categoryDistribution.map((c) => (
              <div key={c.category} className="flex items-center gap-3 text-xs">
                <div className="w-20 font-mono">{c.displayName}</div>
                <div className="flex-1 bg-muted rounded h-3 overflow-hidden">
                  <div
                    className="bg-primary h-full transition-all"
                    style={{ width: `${c.percentage.toFixed(1)}%` }}
                  />
                </div>
                <div className="w-32 text-right tabular-nums">
                  {c.count.toLocaleString()} ({c.percentage.toFixed(1)}%)
                </div>
                <div
                  className={`w-16 text-right tabular-nums ${
                    CONFIDENCE_COLORS[confidenceBucket(c.avgConfidence)]
                  }`}
                >
                  {c.avgConfidence.toFixed(2)}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {isLoading ? (
        <div className="text-center py-12 text-muted-foreground">불러오는 중...</div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {anchors.map((a) => (
            <CategoryAnchorCard key={a.category} anchor={a} />
          ))}
        </div>
      )}
    </div>
  );
}

function Stat({
  label,
  value,
  valueClass,
}: {
  label: string;
  value: string;
  valueClass?: string;
}) {
  return (
    <div className="rounded border bg-background p-2">
      <div className="text-xs text-muted-foreground">{label}</div>
      <div className={`text-lg font-bold ${valueClass ?? ''}`}>{value}</div>
    </div>
  );
}
