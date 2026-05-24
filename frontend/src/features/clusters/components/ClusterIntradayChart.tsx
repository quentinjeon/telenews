'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import {
  ColorType,
  CrosshairMode,
  createChart,
  type IChartApi,
  type ISeriesApi,
  type UTCTimestamp,
  LineStyle,
} from 'lightweight-charts';
import { Activity, Loader2, TrendingDown, TrendingUp } from 'lucide-react';
import type { ClusterMemberIntraday } from '@/entities/cluster';

interface Props {
  members: ClusterMemberIntraday[];
}

/**
 * 클러스터 분봉 차트 (Area 7) — 멤버 선택 드롭다운 + 캔들 차트 + 거래량 히스토그램.
 *
 * - 선택된 멤버의 발행 시각 ±윈도우 캔들을 lightweight-charts 로 렌더.
 * - 발행 시각을 priceScale 마커(수직 라인)로 표시 ("이 시점에 공시").
 * - 캔들 색상: afterPublish 구간을 더 진하게.
 * - 멤버가 비어 있으면 안내 메시지.
 */
export function ClusterIntradayChart({ members }: Props) {
  const validMembers = useMemo(
    () => members.filter((m) => m.candles.length > 0),
    [members],
  );

  const [selectedId, setSelectedId] = useState<number | null>(
    validMembers[0]?.articleId ?? null,
  );

  const selected = useMemo(
    () => validMembers.find((m) => m.articleId === selectedId) ?? null,
    [validMembers, selectedId],
  );

  if (validMembers.length === 0) {
    return (
      <div className="rounded-lg border bg-muted/30 p-6 text-center text-sm text-muted-foreground">
        분봉 데이터가 아직 수집되지 않았습니다. (장 외 시간이거나 분봉 캐시 미적재)
      </div>
    );
  }

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <label className="text-xs font-medium text-muted-foreground">
          종목 선택
        </label>
        <select
          value={selectedId ?? ''}
          onChange={(e) => setSelectedId(Number(e.target.value))}
          className="rounded-md border bg-background px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-1 focus:ring-primary"
        >
          {validMembers.map((m) => (
            <option key={m.articleId} value={m.articleId}>
              {m.stockName ?? m.stockCode} ({m.stockCode}) · {m.disclosureType ?? '공시'}
            </option>
          ))}
        </select>
      </div>

      {selected && <MemberMetricsRow member={selected} />}
      {selected && <CandlestickChart member={selected} />}
    </div>
  );
}

function MemberMetricsRow({ member }: { member: ClusterMemberIntraday }) {
  const isUp = member.priceChangePct > 0.5;
  const isDown = member.priceChangePct < -0.5;
  const color = isUp ? 'text-red-600' : isDown ? 'text-blue-600' : 'text-slate-600';
  const Icon = isUp ? TrendingUp : isDown ? TrendingDown : Activity;
  const sign = member.priceChangePct > 0 ? '+' : '';

  return (
    <div className="grid grid-cols-2 gap-2 rounded-md border bg-muted/20 p-3 text-xs sm:grid-cols-4">
      <Metric
        label="가격 변화"
        value={`${sign}${member.priceChangePct.toFixed(2)}%`}
        accent={color}
        icon={<Icon className="h-3.5 w-3.5" />}
      />
      <Metric
        label="거래량 증폭"
        value={`×${member.volumeAmplification.toFixed(2)}`}
        accent={member.volumeAmplification >= 2 ? 'text-amber-600' : 'text-slate-700'}
      />
      <Metric
        label="피크 시점"
        value={
          member.peakVolumeMinute >= 0
            ? `+${member.peakVolumeMinute}분`
            : `${member.peakVolumeMinute}분`
        }
      />
      <Metric
        label="평균 거래량 (전/후)"
        value={`${formatVol(member.baselineAvgVolume)} → ${formatVol(member.avgVolumeAfter)}`}
      />
    </div>
  );
}

function Metric({
  label,
  value,
  accent,
  icon,
}: {
  label: string;
  value: string;
  accent?: string;
  icon?: React.ReactNode;
}) {
  return (
    <div>
      <div className="text-[10px] uppercase tracking-wide text-muted-foreground">
        {label}
      </div>
      <div className={`mt-0.5 inline-flex items-center gap-1 text-sm font-semibold tabular-nums ${accent ?? 'text-foreground'}`}>
        {icon}
        {value}
      </div>
    </div>
  );
}

function formatVol(n: number): string {
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
  if (n >= 1_000) return `${(n / 1_000).toFixed(0)}K`;
  return Math.round(n).toLocaleString('ko-KR');
}

/**
 * lightweight-charts 캔들 + 거래량 히스토그램.
 * - 발행 시각 마커(수직선) 표시
 */
function CandlestickChart({ member }: { member: ClusterMemberIntraday }) {
  const containerRef = useRef<HTMLDivElement>(null);
  const chartRef = useRef<IChartApi | null>(null);
  const candleSeriesRef = useRef<ISeriesApi<'Candlestick'> | null>(null);
  const volumeSeriesRef = useRef<ISeriesApi<'Histogram'> | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    if (!containerRef.current) return;

    const chart = createChart(containerRef.current, {
      layout: {
        background: { type: ColorType.Solid, color: 'transparent' },
        textColor: '#64748b',
        fontSize: 11,
      },
      grid: {
        vertLines: { color: 'rgba(148, 163, 184, 0.1)' },
        horzLines: { color: 'rgba(148, 163, 184, 0.1)' },
      },
      crosshair: { mode: CrosshairMode.Normal },
      timeScale: {
        timeVisible: true,
        secondsVisible: false,
        borderColor: 'rgba(148, 163, 184, 0.2)',
      },
      rightPriceScale: {
        borderColor: 'rgba(148, 163, 184, 0.2)',
        scaleMargins: { top: 0.05, bottom: 0.3 },
      },
      width: containerRef.current.clientWidth,
      height: 320,
    });

    const candleSeries = chart.addCandlestickSeries({
      upColor: '#dc2626',
      downColor: '#2563eb',
      borderVisible: false,
      wickUpColor: '#dc2626',
      wickDownColor: '#2563eb',
    });

    const volumeSeries = chart.addHistogramSeries({
      priceFormat: { type: 'volume' },
      priceScaleId: '',
      color: 'rgba(148, 163, 184, 0.4)',
    });
    volumeSeries.priceScale().applyOptions({
      scaleMargins: { top: 0.75, bottom: 0 },
    });

    chartRef.current = chart;
    candleSeriesRef.current = candleSeries;
    volumeSeriesRef.current = volumeSeries;

    const handleResize = () => {
      if (containerRef.current) {
        chart.applyOptions({ width: containerRef.current.clientWidth });
      }
    };
    window.addEventListener('resize', handleResize);

    return () => {
      window.removeEventListener('resize', handleResize);
      chart.remove();
      chartRef.current = null;
      candleSeriesRef.current = null;
      volumeSeriesRef.current = null;
    };
  }, []);

  useEffect(() => {
    if (!candleSeriesRef.current || !volumeSeriesRef.current || !chartRef.current) return;
    setIsLoading(true);

    const candleData = member.candles.map((c) => ({
      time: kstToUtcTimestamp(c.time),
      open: c.open,
      high: c.high,
      low: c.low,
      close: c.close,
    }));

    const volumeData = member.candles.map((c) => ({
      time: kstToUtcTimestamp(c.time),
      value: c.volume,
      color: c.afterPublish
        ? c.close >= c.open
          ? 'rgba(220, 38, 38, 0.55)'
          : 'rgba(37, 99, 235, 0.55)'
        : 'rgba(148, 163, 184, 0.35)',
    }));

    candleSeriesRef.current.setData(candleData);
    volumeSeriesRef.current.setData(volumeData);

    // 발행 시각 수직 마커 (priceLine 으로는 시간축 라인이 안 되므로
    // candleSeries 의 setMarkers + Line ID 활용)
    candleSeriesRef.current.setMarkers([
      {
        time: kstToUtcTimestamp(member.filingTime),
        position: 'aboveBar',
        color: '#f59e0b',
        shape: 'arrowDown',
        text: '공시',
      },
    ]);

    // 발행 시각 수직선 — addPriceLine 은 가격축, addVerticalLine 은 없으므로
    // overlay 로 처리 가능하나 단순화를 위해 marker 만으로 충분.
    // 추가로 가격 라인으로 발행 시점 첫 캔들 open 가격 라인 표시.
    const firstAfter = member.candles.find((c) => c.afterPublish);
    if (firstAfter) {
      candleSeriesRef.current.createPriceLine({
        price: firstAfter.open,
        color: '#f59e0b',
        lineWidth: 1,
        lineStyle: LineStyle.Dashed,
        axisLabelVisible: true,
        title: '공시 시점',
      });
    }

    chartRef.current.timeScale().fitContent();
    setIsLoading(false);
  }, [member]);

  return (
    <div className="relative rounded-lg border bg-card">
      {isLoading && (
        <div className="absolute inset-0 z-10 flex items-center justify-center bg-background/60 backdrop-blur-sm">
          <Loader2 className="h-4 w-4 animate-spin text-muted-foreground" />
        </div>
      )}
      <div ref={containerRef} className="h-[320px] w-full" />
      <div className="border-t bg-muted/20 px-3 py-2 text-[11px] text-muted-foreground">
        {member.stockName ?? member.stockCode} · {member.interval === 'MIN_1' ? '1분봉' : '5분봉'} ·{' '}
        공시 시각 <span className="font-semibold tabular-nums text-foreground">
          {formatKst(member.filingTime)}
        </span>{' '}
        — 노란 점선이 공시 시점
      </div>
    </div>
  );
}

/**
 * 백엔드에서 KST LocalDateTime ISO 문자열 (예: "2026-05-21T14:30:00") 을
 * lightweight-charts 가 요구하는 UTC epoch second 로 변환.
 *
 * 입력은 항상 KST (백엔드 SEOUL_ZONE 기준). KST -> UTC = -9시간.
 */
function kstToUtcTimestamp(kstIso: string): UTCTimestamp {
  // "2026-05-21T14:30:00" 또는 "2026-05-21T14:30" 형식
  const normalized = kstIso.includes(':') && kstIso.split(':').length === 2
    ? `${kstIso}:00`
    : kstIso;
  // KST 로 해석한 후 UTC epoch 로 변환
  const kstDate = new Date(`${normalized}+09:00`);
  return Math.floor(kstDate.getTime() / 1000) as UTCTimestamp;
}

function formatKst(kstIso: string): string {
  const [date, time] = kstIso.split('T');
  if (!time) return kstIso;
  const [hh, mm] = time.split(':');
  return `${date.slice(5)} ${hh}:${mm}`;
}
