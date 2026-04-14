'use client';

import { useEffect, useRef, type FC } from 'react';
import {
  createChart,
  type IChartApi,
  type ISeriesApi,
  type CandlestickData,
  type HistogramData,
  type Time,
  ColorType,
  CrosshairMode,
} from 'lightweight-charts';
import type { StockPriceDto, DailySummaryDto } from '@/entities/stock';

interface CandlestickChartProps {
  /** 주가 데이터 배열 */
  prices: StockPriceDto[];
  /** 뉴스 밀도 데이터 (마커용) */
  newsDensity?: DailySummaryDto[];
  /** 캔들 날짜 클릭 핸들러 */
  onDateClick?: (date: string) => void;
  /** 차트 높이 */
  height?: number;
}

/**
 * 캔들스틱 차트 + 거래량 바 + 뉴스 밀도 마커
 * lightweight-charts v4 사용
 */
export const CandlestickChart: FC<CandlestickChartProps> = ({
  prices,
  newsDensity = [],
  onDateClick,
  height = 420,
}) => {
  const chartContainerRef = useRef<HTMLDivElement>(null);
  const chartRef = useRef<IChartApi | null>(null);
  const candleSeriesRef = useRef<ISeriesApi<'Candlestick'> | null>(null);

  useEffect(() => {
    if (!chartContainerRef.current) return;

    // 차트 생성
    const chart = createChart(chartContainerRef.current, {
      width: chartContainerRef.current.clientWidth,
      height,
      layout: {
        background: { type: ColorType.Solid, color: 'transparent' },
        textColor: '#9ca3af',
        fontSize: 12,
      },
      grid: {
        vertLines: { color: 'rgba(156, 163, 175, 0.1)' },
        horzLines: { color: 'rgba(156, 163, 175, 0.1)' },
      },
      crosshair: {
        mode: CrosshairMode.Normal,
      },
      rightPriceScale: {
        borderColor: 'rgba(156, 163, 175, 0.2)',
        scaleMargins: { top: 0.1, bottom: 0.25 },
      },
      timeScale: {
        borderColor: 'rgba(156, 163, 175, 0.2)',
        timeVisible: false,
      },
    });
    chartRef.current = chart;

    // 캔들스틱 시리즈
    const candleSeries = chart.addCandlestickSeries({
      upColor: '#ef4444',
      downColor: '#3b82f6',
      borderUpColor: '#ef4444',
      borderDownColor: '#3b82f6',
      wickUpColor: '#ef4444',
      wickDownColor: '#3b82f6',
    });
    candleSeriesRef.current = candleSeries;

    // 거래량 시리즈 (히스토그램)
    const volumeSeries = chart.addHistogramSeries({
      color: 'rgba(156, 163, 175, 0.3)',
      priceFormat: { type: 'volume' },
      priceScaleId: 'volume',
    });

    chart.priceScale('volume').applyOptions({
      scaleMargins: { top: 0.8, bottom: 0 },
    });

    // 데이터 변환 + 세팅
    if (prices.length > 0) {
      const candleData: CandlestickData<Time>[] = prices.map((p) => ({
        time: p.date as Time,
        open: p.open,
        high: p.high,
        low: p.low,
        close: p.close,
      }));
      candleSeries.setData(candleData);

      const volumeData: HistogramData<Time>[] = prices.map((p) => ({
        time: p.date as Time,
        value: p.volume,
        color: p.close >= p.open ? 'rgba(239, 68, 68, 0.3)' : 'rgba(59, 130, 246, 0.3)',
      }));
      volumeSeries.setData(volumeData);
    }

    // 뉴스 밀도 마커
    if (newsDensity.length > 0) {
      const markers = newsDensity
        .filter((d) => d.totalCount > 0)
        .map((d) => {
          let color = '#6b7280'; // 기본 회색
          let shape: 'arrowUp' | 'arrowDown' | 'circle' = 'circle';

          if (d.hasHighDisclosure) {
            color = '#f59e0b'; // 중요 공시 → 노란색
            shape = 'arrowUp';
          } else if (d.dominantSentiment === 'POSITIVE') {
            color = '#22c55e';
          } else if (d.dominantSentiment === 'NEGATIVE') {
            color = '#ef4444';
          }

          const countText = d.totalCount > 9 ? '9+' : String(d.totalCount);

          return {
            time: d.date as Time,
            position: 'belowBar' as const,
            color,
            shape,
            text: countText,
          };
        });

      candleSeries.setMarkers(markers);
    }

    // 클릭 이벤트 — 캔들 날짜 클릭
    chart.subscribeClick((param) => {
      if (param.time && onDateClick) {
        onDateClick(param.time as string);
      }
    });

    // 차트 전체 표시
    chart.timeScale().fitContent();

    // 반응형 리사이즈
    const handleResize = () => {
      if (chartContainerRef.current) {
        chart.applyOptions({ width: chartContainerRef.current.clientWidth });
      }
    };
    window.addEventListener('resize', handleResize);

    return () => {
      window.removeEventListener('resize', handleResize);
      chart.remove();
      chartRef.current = null;
      candleSeriesRef.current = null;
    };
  }, [prices, newsDensity, onDateClick, height]);

  return (
    <div
      ref={chartContainerRef}
      className="w-full rounded-lg border bg-card"
      style={{ height }}
    />
  );
};
