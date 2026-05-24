'use client';

import { useMemo } from 'react';
import type { TimelinePoint } from '@/entities/cluster';

interface Props {
  points: TimelinePoint[];
  interval: 'DAY' | 'HOUR';
}

const W = 720;
const H = 220;
const PAD_L = 40;
const PAD_R = 16;
const PAD_T = 16;
const PAD_B = 28;

export function ClusterTimelineChart({ points, interval }: Props) {
  const { paths, ticks, maxY } = useMemo(() => {
    if (points.length === 0) {
      return { paths: null, ticks: [] as Tick[], maxY: 0 };
    }
    const max = Math.max(
      ...points.map((p) => Math.max(p.createdCount, p.publishedCount)),
      1,
    );
    const xStep = points.length > 1 ? (W - PAD_L - PAD_R) / (points.length - 1) : 0;

    const toPath = (key: 'createdCount' | 'publishedCount') =>
      points
        .map((p, i) => {
          const x = PAD_L + i * xStep;
          const ratio = p[key] / max;
          const y = H - PAD_B - ratio * (H - PAD_B - PAD_T);
          return `${i === 0 ? 'M' : 'L'} ${x.toFixed(1)} ${y.toFixed(1)}`;
        })
        .join(' ');

    const created = toPath('createdCount');
    const published = toPath('publishedCount');

    const ticks: Tick[] = points.map((p, i) => {
      const x = PAD_L + i * xStep;
      // Label every Nth (max ~8 labels)
      const labelEvery = Math.max(1, Math.ceil(points.length / 8));
      const show = i === 0 || i === points.length - 1 || i % labelEvery === 0;
      return {
        x,
        label: show ? shortLabel(p.bucket, interval) : '',
        createdCount: p.createdCount,
        publishedCount: p.publishedCount,
      };
    });

    return { paths: { created, published }, ticks, maxY: max };
  }, [points, interval]);

  if (!paths) {
    return (
      <div className="flex h-[220px] items-center justify-center text-sm text-muted-foreground">
        시계열 데이터가 없습니다.
      </div>
    );
  }

  return (
    <div className="w-full overflow-x-auto">
      <svg
        viewBox={`0 0 ${W} ${H}`}
        preserveAspectRatio="xMidYMid meet"
        className="block h-[220px] w-full min-w-[480px]"
        role="img"
        aria-label="클러스터 시계열"
      >
        {/* Y축 그리드 + 라벨 (0, max/2, max) */}
        {[0, 0.5, 1].map((r) => {
          const y = H - PAD_B - r * (H - PAD_B - PAD_T);
          const label = Math.round(maxY * r);
          return (
            <g key={r}>
              <line
                x1={PAD_L}
                x2={W - PAD_R}
                y1={y}
                y2={y}
                stroke="currentColor"
                className="text-muted-foreground/20"
                strokeWidth={1}
              />
              <text
                x={PAD_L - 6}
                y={y + 4}
                textAnchor="end"
                fontSize={10}
                className="fill-muted-foreground"
              >
                {label.toLocaleString('ko-KR')}
              </text>
            </g>
          );
        })}

        {/* X축 라벨 */}
        {ticks.map((t, i) =>
          t.label ? (
            <text
              key={i}
              x={t.x}
              y={H - 8}
              textAnchor="middle"
              fontSize={10}
              className="fill-muted-foreground"
            >
              {t.label}
            </text>
          ) : null,
        )}

        {/* 발행 라인 (녹색) */}
        <path d={paths.published} fill="none" stroke="#16a34a" strokeWidth={2} />
        {/* 신규 생성 라인 (파랑) */}
        <path d={paths.created} fill="none" stroke="#2563eb" strokeWidth={2} />

        {/* 데이터 포인트 (마우스 호버 친화 — 약식) */}
        {ticks.map((t, i) => {
          const yCreated =
            H - PAD_B - (t.createdCount / maxY) * (H - PAD_B - PAD_T);
          const yPublished =
            H - PAD_B - (t.publishedCount / maxY) * (H - PAD_B - PAD_T);
          return (
            <g key={`pt-${i}`}>
              <circle cx={t.x} cy={yCreated} r={3} fill="#2563eb">
                <title>{`${t.label || ''} 신규 ${t.createdCount.toLocaleString('ko-KR')}건`}</title>
              </circle>
              <circle cx={t.x} cy={yPublished} r={3} fill="#16a34a">
                <title>{`${t.label || ''} 발행 ${t.publishedCount.toLocaleString('ko-KR')}건`}</title>
              </circle>
            </g>
          );
        })}
      </svg>

      <div className="mt-2 flex items-center justify-end gap-4 text-xs text-muted-foreground">
        <span className="flex items-center gap-1.5">
          <span className="inline-block h-2 w-3 rounded-sm bg-[#2563eb]" /> 신규 생성
        </span>
        <span className="flex items-center gap-1.5">
          <span className="inline-block h-2 w-3 rounded-sm bg-[#16a34a]" /> 발행
        </span>
      </div>
    </div>
  );
}

interface Tick {
  x: number;
  label: string;
  createdCount: number;
  publishedCount: number;
}

function shortLabel(bucket: string, interval: 'DAY' | 'HOUR'): string {
  if (interval === 'HOUR') {
    // "2026-05-19 14:00:00" → "5/19 14h"
    const m = bucket.match(/^(\d{4})-(\d{2})-(\d{2}) (\d{2})/);
    if (m) return `${Number(m[2])}/${Number(m[3])} ${Number(m[4])}h`;
    return bucket;
  }
  // "2026-05-19" → "5/19"
  const m = bucket.match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (m) return `${Number(m[2])}/${Number(m[3])}`;
  return bucket;
}
