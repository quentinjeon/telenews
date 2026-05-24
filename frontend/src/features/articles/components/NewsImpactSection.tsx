'use client';

import { useMemo } from 'react';
import { Activity, Clock, Loader2, TrendingDown, TrendingUp } from 'lucide-react';
import { useNewsImpact } from '../hooks/useNewsImpact';
import type { IntradayCandle } from '@/entities/newsImpact';
import { cn } from '@/lib/utils';

interface Props {
  articleId: number;
  windowMinutes?: number;
}

/**
 * 뉴스 송출 시각 ± 윈도우 분봉 임팩트 분석 섹션.
 * - 뉴스 상세 페이지 inline 삽입용
 * - SVG 라인+볼륨 차트 (외부 라이브러리 없이 자체 렌더)
 */
export function NewsImpactSection({ articleId, windowMinutes = 60 }: Props) {
  const { data, isLoading, isError, error } = useNewsImpact(articleId, { windowMinutes });
  const impact = data?.data;

  if (isLoading) {
    return (
      <SectionCard>
        <div className="flex items-center justify-center gap-2 py-8 text-sm text-muted-foreground">
          <Loader2 className="h-4 w-4 animate-spin" />
          분봉 임팩트 분석 중... (첫 호출은 ~30초 소요)
        </div>
      </SectionCard>
    );
  }

  if (isError) {
    const msg = (error as { response?: { data?: { error?: { message?: string } } } })
      ?.response?.data?.error?.message;
    return (
      <SectionCard>
        <div className="rounded-md border border-amber-300 bg-amber-50 p-3 text-sm text-amber-900 dark:bg-amber-950/40 dark:text-amber-100">
          {msg ?? '임팩트 분석을 불러올 수 없습니다.'}
        </div>
      </SectionCard>
    );
  }

  if (!impact) return null;

  if (impact.candles.length === 0) {
    return (
      <SectionCard
        title={`${impact.stockName} (${impact.stockCode})`}
        subtitle={`송출 ${impact.publishedAt}`}
      >
        <p className="text-sm text-muted-foreground">
          {impact.message ?? '해당 시점 분봉 데이터가 없습니다.'}
        </p>
      </SectionCard>
    );
  }

  return (
    <SectionCard
      title={`${impact.stockName} (${impact.stockCode}) · ${impact.market}`}
      subtitle={`송출 ${impact.publishedAt} · ${impact.interval === 'MIN_1' ? '1분봉' : '5분봉'} · ±${impact.windowMinutes}분`}
      badge={impact.cacheHit ? 'cached' : 'fresh'}
    >
      {impact.message ? (
        <div className="mb-3 rounded-md border border-amber-300 bg-amber-50 px-3 py-2 text-xs text-amber-900 dark:bg-amber-950/40 dark:text-amber-100">
          ⚠️ {impact.message}
        </div>
      ) : null}
      <MetricsRow
        spike={impact.impact.volumeSpikeRatio}
        priceChange={impact.impact.priceChangePct}
        peakMin={impact.impact.peakMinutesAfter}
        baselineVol={impact.baseline.avgVolume}
        afterMaxVol={impact.impact.maxVolumeAfter}
      />
      <div className="mt-4 space-y-1">
        <ImpactChart candles={impact.candles} />
      </div>
      <LegendRow />
    </SectionCard>
  );
}

function SectionCard({
  title,
  subtitle,
  badge,
  children,
}: {
  title?: string;
  subtitle?: string;
  badge?: string;
  children: React.ReactNode;
}) {
  return (
    <section className="mt-8 rounded-xl border bg-card">
      <header className="flex items-center justify-between gap-3 border-b px-4 py-3">
        <div>
          <h3 className="text-sm font-semibold">📈 종목 임팩트 분석</h3>
          {title ? (
            <p className="mt-0.5 text-xs text-muted-foreground">
              {title}
              {subtitle ? <span className="ml-2 opacity-70">· {subtitle}</span> : null}
            </p>
          ) : null}
        </div>
        {badge ? (
          <span
            className={cn(
              'rounded-full px-2 py-0.5 text-[10px] font-medium uppercase tracking-wide',
              badge === 'cached'
                ? 'bg-emerald-100 text-emerald-700'
                : 'bg-blue-100 text-blue-700',
            )}
          >
            {badge}
          </span>
        ) : null}
      </header>
      <div className="p-4">{children}</div>
    </section>
  );
}

function MetricsRow({
  spike,
  priceChange,
  peakMin,
  baselineVol,
  afterMaxVol,
}: {
  spike: number;
  priceChange: number;
  peakMin: number;
  baselineVol: number;
  afterMaxVol: number;
}) {
  const priceUp = priceChange > 0;
  const priceFlat = Math.abs(priceChange) < 0.05;

  return (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
      <MetricCard
        icon={<Activity className="h-4 w-4 text-blue-600" />}
        label="거래량 spike"
        value={spike > 0 ? `${spike.toFixed(2)}×` : '—'}
        hint={`기준 ${formatVolume(baselineVol)}`}
      />
      <MetricCard
        icon={
          priceFlat ? (
            <Activity className="h-4 w-4 text-muted-foreground" />
          ) : priceUp ? (
            <TrendingUp className="h-4 w-4 text-rose-600" />
          ) : (
            <TrendingDown className="h-4 w-4 text-blue-600" />
          )
        }
        label="가격 변화"
        value={`${priceChange >= 0 ? '+' : ''}${priceChange.toFixed(2)}%`}
        hint="송출 직후 ~ 윈도우 끝"
        valueClass={priceFlat ? '' : priceUp ? 'text-rose-600' : 'text-blue-600'}
      />
      <MetricCard
        icon={<Clock className="h-4 w-4 text-amber-600" />}
        label="피크 시점"
        value={peakMin >= 0 ? `송출 +${peakMin}분` : '—'}
        hint="최대 거래량 분봉"
      />
      <MetricCard
        icon={<Activity className="h-4 w-4 text-violet-600" />}
        label="피크 거래량"
        value={formatVolume(afterMaxVol)}
        hint="이후 윈도우 내 최대"
      />
    </div>
  );
}

function MetricCard({
  icon,
  label,
  value,
  hint,
  valueClass,
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
  hint?: string;
  valueClass?: string;
}) {
  return (
    <div className="rounded-lg border bg-muted/30 p-3">
      <div className="mb-1 flex items-center gap-1.5 text-[10px] uppercase tracking-wide text-muted-foreground">
        {icon} {label}
      </div>
      <div className={cn('text-xl font-bold tabular-nums', valueClass)}>{value}</div>
      {hint ? <div className="mt-0.5 text-[10px] text-muted-foreground">{hint}</div> : null}
    </div>
  );
}

function LegendRow() {
  return (
    <div className="mt-3 flex flex-wrap items-center gap-3 text-[10px] text-muted-foreground">
      <span className="flex items-center gap-1">
        <span className="inline-block h-2 w-3 rounded-sm bg-slate-400" />
        송출 전 종가
      </span>
      <span className="flex items-center gap-1">
        <span className="inline-block h-2 w-3 rounded-sm bg-blue-600" />
        송출 후 종가
      </span>
      <span className="flex items-center gap-1">
        <span className="inline-block h-2 w-3 rounded-sm bg-rose-400/70" />
        거래량
      </span>
      <span className="ml-auto flex items-center gap-1">
        <span className="inline-block h-3 w-px bg-foreground" />
        뉴스 송출 시점
      </span>
    </div>
  );
}

const W = 720;
const H = 240;
const PAD_L = 48;
const PAD_R = 16;
const PAD_T = 12;
const PAD_B = 28;
const VOL_H = 60; // 하단 거래량 막대 영역 높이

function ImpactChart({ candles }: { candles: IntradayCandle[] }) {
  const { priceBeforeD, priceAfterD, volBars, publishX, priceTicks, xTicks, prices } =
    useMemo(() => computeChart(candles), [candles]);

  if (candles.length === 0 || !prices.length) {
    return <div className="text-sm text-muted-foreground">차트 데이터 없음</div>;
  }

  return (
    <svg
      viewBox={`0 0 ${W} ${H}`}
      preserveAspectRatio="xMidYMid meet"
      className="block h-[240px] w-full min-w-[480px]"
      role="img"
      aria-label="뉴스 임팩트 분봉 차트"
    >
      {/* 가격 그리드 */}
      {priceTicks.map((t) => (
        <g key={`pt-${t.y}`}>
          <line
            x1={PAD_L}
            x2={W - PAD_R}
            y1={t.y}
            y2={t.y}
            stroke="currentColor"
            className="text-muted-foreground/15"
            strokeWidth={1}
          />
          <text
            x={PAD_L - 6}
            y={t.y + 4}
            textAnchor="end"
            fontSize={10}
            className="fill-muted-foreground"
          >
            {t.label}
          </text>
        </g>
      ))}

      {/* X축 라벨 */}
      {xTicks.map((t, i) => (
        <text
          key={i}
          x={t.x}
          y={H - 10}
          textAnchor="middle"
          fontSize={10}
          className="fill-muted-foreground"
        >
          {t.label}
        </text>
      ))}

      {/* 송출 시점 수직선 */}
      <line
        x1={publishX}
        x2={publishX}
        y1={PAD_T}
        y2={H - PAD_B}
        stroke="currentColor"
        strokeDasharray="3,3"
        strokeWidth={1.5}
        className="text-foreground"
      />

      {/* 거래량 막대 (하단) */}
      {volBars.map((v, i) => (
        <rect
          key={i}
          x={v.x - v.w / 2}
          y={H - PAD_B - v.h}
          width={Math.max(v.w, 1)}
          height={v.h}
          fill={v.after ? '#f43f5e' : '#94a3b8'}
          opacity={0.7}
        />
      ))}

      {/* 가격 라인 — 송출 전 (회색) */}
      <path d={priceBeforeD} fill="none" stroke="#94a3b8" strokeWidth={2} />
      {/* 가격 라인 — 송출 후 (파랑) */}
      <path d={priceAfterD} fill="none" stroke="#2563eb" strokeWidth={2.5} />
    </svg>
  );
}

interface ChartTick {
  x: number;
  label: string;
}
interface PriceTick {
  y: number;
  label: string;
}
interface VolBar {
  x: number;
  w: number;
  h: number;
  after: boolean;
}

function computeChart(candles: IntradayCandle[]) {
  if (candles.length === 0) {
    return {
      priceBeforeD: '',
      priceAfterD: '',
      volBars: [],
      publishX: PAD_L,
      priceTicks: [] as PriceTick[],
      xTicks: [] as ChartTick[],
      prices: [] as number[],
    };
  }
  const closes = candles.map((c) => c.close);
  const minP = Math.min(...closes);
  const maxP = Math.max(...closes);
  const range = Math.max(maxP - minP, 1);
  const innerH = H - PAD_B - PAD_T - VOL_H;
  const xStep =
    candles.length > 1 ? (W - PAD_L - PAD_R) / (candles.length - 1) : 0;

  // 가격 path — 송출 전/후로 분리
  const points = candles.map((c, i) => {
    const x = PAD_L + i * xStep;
    const ratio = (c.close - minP) / range;
    const y = PAD_T + (1 - ratio) * innerH;
    return { x, y, after: c.afterPublish };
  });

  let priceBeforeD = '';
  let priceAfterD = '';
  const firstAfterIdx = candles.findIndex((c) => c.afterPublish);

  points.forEach((p, i) => {
    if (firstAfterIdx === -1 || i < firstAfterIdx) {
      priceBeforeD += (priceBeforeD ? ' L' : 'M') + ` ${p.x.toFixed(1)} ${p.y.toFixed(1)}`;
    } else if (i === firstAfterIdx) {
      // 송출 직전 점에서 시작해서 송출 후 라인을 그어 시각적 연속성 유지
      if (firstAfterIdx > 0) {
        const prev = points[firstAfterIdx - 1];
        priceAfterD = `M ${prev.x.toFixed(1)} ${prev.y.toFixed(1)} L ${p.x.toFixed(1)} ${p.y.toFixed(1)}`;
      } else {
        priceAfterD = `M ${p.x.toFixed(1)} ${p.y.toFixed(1)}`;
      }
    } else {
      priceAfterD += ` L ${p.x.toFixed(1)} ${p.y.toFixed(1)}`;
    }
  });

  // 거래량 막대
  const maxVol = Math.max(...candles.map((c) => c.volume), 1);
  const volBars: VolBar[] = candles.map((c, i) => {
    const x = PAD_L + i * xStep;
    const ratio = c.volume / maxVol;
    return {
      x,
      w: Math.max(xStep * 0.6, 1),
      h: ratio * VOL_H,
      after: c.afterPublish,
    };
  });

  // 송출 시점 X — 첫 after 직전과 첫 after 사이 중간
  const publishX =
    firstAfterIdx > 0
      ? (points[firstAfterIdx - 1].x + points[firstAfterIdx].x) / 2
      : firstAfterIdx === 0
        ? PAD_L
        : W - PAD_R;

  // Y 라벨
  const priceTicks: PriceTick[] = [0, 0.5, 1].map((r) => {
    const y = PAD_T + r * innerH;
    const value = maxP - r * range;
    return { y, label: Math.round(value).toLocaleString('ko-KR') };
  });

  // X 라벨 — 처음/중간/끝
  const xTicks: ChartTick[] = [];
  if (candles.length > 0) {
    const idxs = [
      0,
      Math.floor(candles.length / 4),
      Math.floor(candles.length / 2),
      Math.floor((candles.length * 3) / 4),
      candles.length - 1,
    ];
    new Set(idxs).forEach((idx) => {
      const p = points[idx];
      const c = candles[idx];
      xTicks.push({ x: p.x, label: shortTime(c.time) });
    });
    xTicks.sort((a, b) => a.x - b.x);
  }

  return {
    priceBeforeD,
    priceAfterD,
    volBars,
    publishX,
    priceTicks,
    xTicks,
    prices: closes,
  };
}

function shortTime(iso: string): string {
  // "2026-05-19T14:17:00" → "14:17"
  const m = iso.match(/T(\d{2}):(\d{2})/);
  return m ? `${m[1]}:${m[2]}` : iso;
}

function formatVolume(v: number): string {
  if (!Number.isFinite(v) || v <= 0) return '0';
  if (v >= 1_000_000) return `${(v / 1_000_000).toFixed(1)}M`;
  if (v >= 1_000) return `${(v / 1_000).toFixed(1)}K`;
  return Math.round(v).toLocaleString('ko-KR');
}
