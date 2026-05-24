'use client';

import { cn } from '@/lib/utils';

interface Row {
  label: string;
  value: number;
  /** 막대 옆 부가 텍스트 (예: 발행율 %) */
  subLabel?: string;
  color?: string; // tailwind bg-*
}

interface Props {
  rows: Row[];
  /** 0이면 자동 최대값 */
  max?: number;
  emptyText?: string;
}

/**
 * 가로 막대 분포 컴포넌트 — Tailwind 만 사용 (외부 차트 라이브러리 없음)
 */
export function ClusterDistributionBars({
  rows,
  max,
  emptyText = '데이터 없음',
}: Props) {
  if (rows.length === 0) {
    return (
      <div className="py-12 text-center text-sm text-muted-foreground">{emptyText}</div>
    );
  }
  const computedMax = max && max > 0 ? max : Math.max(...rows.map((r) => r.value), 1);

  return (
    <div className="space-y-2">
      {rows.map((r) => {
        const pct = Math.max((r.value / computedMax) * 100, 1);
        return (
          <div key={r.label} className="flex items-center gap-3 text-sm">
            <div className="w-24 shrink-0 truncate text-xs text-muted-foreground">
              {r.label}
            </div>
            <div className="flex flex-1 items-center gap-2">
              <div className="h-6 flex-1 overflow-hidden rounded-md bg-muted/50">
                <div
                  className={cn('h-full transition-all', r.color ?? 'bg-blue-500/80')}
                  style={{ width: `${pct}%` }}
                />
              </div>
              <span className="w-16 shrink-0 text-right text-xs font-medium tabular-nums">
                {r.value.toLocaleString('ko-KR')}
              </span>
              {r.subLabel ? (
                <span className="w-14 shrink-0 text-right text-xs text-muted-foreground tabular-nums">
                  {r.subLabel}
                </span>
              ) : null}
            </div>
          </div>
        );
      })}
    </div>
  );
}
