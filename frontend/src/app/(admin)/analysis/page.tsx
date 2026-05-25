'use client';

import { useEffect } from 'react';
import dynamic from 'next/dynamic';
import { FavoriteStockTabs } from '@/features/stocks/components/FavoriteStockTabs';
import { PeriodSelector } from '@/features/stocks/components/PeriodSelector';
import { StockNewsSidebar } from '@/features/stocks/components/StockNewsSidebar';
import { SignalPanel } from '@/features/stocks/components/SignalPanel';
import { useStockAnalysisStore } from '@/features/stocks/stores/stockAnalysisStore';
import { useStockPrices, useNewsDensity } from '@/features/stocks/hooks/useStocks';
import { useMediaQuery } from '@/shared/hooks/useMediaQuery';
import { BarChart3, CandlestickChart as CandlestickIcon, TrendingUp, TrendingDown } from 'lucide-react';
import { cn } from '@/lib/utils';

// lightweight-charts는 DOM API 사용 → SSR 비활성화 필수
const CandlestickChart = dynamic(
  () => import('@/features/stocks/components/CandlestickChart').then((m) => m.CandlestickChart),
  {
    ssr: false,
    loading: () => (
      <div className="flex h-[320px] items-center justify-center rounded-xl border bg-card md:h-[480px]">
        <div className="h-8 w-8 animate-spin rounded-full border-2 border-muted border-t-primary" />
      </div>
    ),
  },
);

/** 차트 영역 높이 (데스크톱) */
const CHART_HEIGHT = 480;
/** 차트 영역 높이 (모바일, md 미만) */
const CHART_HEIGHT_MOBILE = 320;

/**
 * 종목 분석 페이지 (/analysis)
 * byul.ai 레퍼런스: 차트(좌) + 뉴스(우) 사이드바이사이드 레이아웃
 *
 * - 관심종목 탭 + 종목 검색
 * - 캔들스틱 차트 (좌 ~60%) + 뉴스 사이드바 (우 ~40%)
 * - 캔들 클릭 → 우측에 해당 날짜 뉴스/공시/리서치 표시
 * - AI 투자 시그널 패널 (하단)
 */
export default function AnalysisPage() {
  const {
    selectedStockCode,
    chartPeriod,
    selectedDate,
    setChartPeriod,
    setSelectedDate,
  } = useStockAnalysisStore();

  // 모바일(<768px)에서는 차트·플레이스홀더 높이 축소
  const isMobile = useMediaQuery('(max-width: 767px)');
  const chartHeight = isMobile ? CHART_HEIGHT_MOBILE : CHART_HEIGHT;

  // 주가 데이터
  const { data: priceData, isLoading: priceLoading } = useStockPrices(
    selectedStockCode ?? '',
    chartPeriod,
  );

  // 뉴스 밀도 데이터
  const { data: densityData } = useNewsDensity(
    selectedStockCode ?? '',
    chartPeriod,
  );

  const stockInfo = priceData?.data?.stock ?? densityData?.data?.stock;
  const prices = priceData?.data?.prices ?? [];
  const latestPrice = priceData?.data?.latestPrice;
  const dailySummaries = densityData?.data?.dailySummaries ?? [];

  // 뉴스 밀도에서 가장 최신 날짜 (주가 데이터 없을 때 fallback)
  const latestDensityDate = dailySummaries.length > 0
    ? dailySummaries[dailySummaries.length - 1]?.date ?? null
    : null;

  // 종목이 선택되고 날짜가 없을 때, 자동으로 날짜 설정
  // 우선순위: 1) 최신 주가 날짜 → 2) 뉴스 밀도 최신 날짜 → 3) 오늘
  useEffect(() => {
    if (selectedStockCode && !selectedDate) {
      const fallbackDate =
        latestPrice?.date ??
        latestDensityDate ??
        new Date().toISOString().slice(0, 10);
      setSelectedDate(fallbackDate);
    }
  }, [selectedStockCode, selectedDate, latestPrice?.date, latestDensityDate, setSelectedDate]);

  return (
    <div className="mx-auto max-w-7xl px-3 py-4 sm:px-4 sm:py-6">
      {/* 페이지 헤더 — 모바일 압축 */}
      <div className="mb-4 sm:mb-6">
        <div className="mb-0.5 flex items-center gap-2 sm:mb-1">
          <BarChart3 className="h-5 w-5 text-primary sm:h-6 sm:w-6" />
          <h1 className="text-xl font-bold sm:text-2xl">종목 분석</h1>
        </div>
        <p className="text-xs text-muted-foreground sm:text-sm">
          종목별 차트 위에서 뉴스·공시·리서치를 한눈에 확인하세요
        </p>
      </div>

      {/* 관심종목 탭 + 검색 */}
      <div className="mb-4">
        <FavoriteStockTabs />
      </div>

      {/* 종목 미선택 상태 */}
      {!selectedStockCode && (
        <div className="flex flex-col items-center justify-center rounded-xl border-2 border-dashed py-24">
          <BarChart3 className="mb-4 h-12 w-12 text-muted-foreground/30" />
          <h2 className="mb-2 text-lg font-semibold text-muted-foreground">종목을 선택하세요</h2>
          <p className="text-sm text-muted-foreground">
            위 &quot;종목 검색&quot; 버튼으로 분석할 종목을 선택하거나
            <br />
            관심종목 탭에서 종목을 클릭하세요
          </p>
        </div>
      )}

      {/* 종목 선택 상태 */}
      {selectedStockCode && (
        <div className="space-y-4">
          {/* 종목 정보 + 기간 선택 — 모바일 압축 (한 줄 fit), 데스크톱 양 끝 spread */}
          <div className="flex flex-col gap-2 sm:flex-row sm:flex-wrap sm:items-center sm:justify-between sm:gap-3">
            {/* 종목 정보 — 모바일 한 줄 (name·code 좌측, 가격·등락률 우측) */}
            <div className="flex items-center gap-2 sm:gap-3">
              {stockInfo && (
                <>
                  <h2 className="text-lg font-bold sm:text-xl">{stockInfo.name}</h2>
                  <span className="text-xs tabular-nums text-muted-foreground sm:text-sm">
                    {stockInfo.code}
                  </span>
                  {latestPrice && (
                    <div className="ml-auto flex items-baseline gap-1.5 sm:ml-0 sm:items-center sm:gap-2">
                      <span className="text-base font-bold tabular-nums sm:text-lg">
                        {latestPrice.close.toLocaleString()}
                      </span>
                      {latestPrice.changePct != null && (
                        <span
                          className={cn(
                            'inline-flex items-center gap-0.5 text-xs font-semibold tabular-nums sm:text-sm',
                            latestPrice.changePct > 0
                              ? 'text-red-500'
                              : latestPrice.changePct < 0
                                ? 'text-blue-500'
                                : 'text-gray-500',
                          )}
                        >
                          {latestPrice.changePct > 0 ? (
                            <TrendingUp className="h-3 w-3 sm:h-4 sm:w-4" />
                          ) : latestPrice.changePct < 0 ? (
                            <TrendingDown className="h-3 w-3 sm:h-4 sm:w-4" />
                          ) : null}
                          {latestPrice.changePct > 0 ? '+' : ''}
                          {latestPrice.changePct}%
                        </span>
                      )}
                    </div>
                  )}
                </>
              )}
              {priceLoading && <div className="h-6 w-40 animate-pulse rounded bg-muted" />}
            </div>

            {/* 기간 선택 — 모바일 풀폭 segmented, 데스크톱 inline */}
            <PeriodSelector selected={chartPeriod} onChange={setChartPeriod} />
          </div>

          {/* =============================================== */}
          {/* 핵심: 차트 (좌 ~60%) + 뉴스 사이드바 (우 ~40%) */}
          {/* byul.ai 레퍼런스 레이아웃                        */}
          {/* 모바일: 세로 스택 (차트 → 뉴스), md 이상: 좌우 배치 */}
          {/* =============================================== */}
          <div className="flex flex-col gap-4 md:flex-row">
            {/* 좌측(데스크톱) / 상단(모바일): 캔들스틱 차트 */}
            <div className="min-w-0 md:flex-[3]">
              {priceLoading ? (
                <div
                  className="flex items-center justify-center rounded-xl border bg-card"
                  style={{ height: `${chartHeight}px` }}
                >
                  <div className="h-8 w-8 animate-spin rounded-full border-2 border-muted border-t-primary" />
                </div>
              ) : prices.length === 0 ? (
                <div
                  className="flex flex-col items-center justify-center rounded-xl border bg-card"
                  style={{ height: `${chartHeight}px` }}
                >
                  <CandlestickIcon className="mb-3 h-10 w-10 text-muted-foreground/20" />
                  <p className="text-sm font-medium text-muted-foreground">
                    주가 데이터가 아직 수집되지 않았습니다
                  </p>
                  <p className="mt-1 text-xs text-muted-foreground/70">
                    KRX 주가 수집이 완료되면 캔들 차트가 표시됩니다
                  </p>
                  {dailySummaries.length > 0 && (
                    <p className="mt-3 text-xs text-primary">
                      📋 관련 뉴스/공시 {dailySummaries.reduce((sum, d) => sum + d.totalCount, 0)}건이 오른쪽에 표시됩니다
                    </p>
                  )}
                </div>
              ) : (
                <CandlestickChart
                  prices={prices}
                  newsDensity={dailySummaries}
                  onDateClick={setSelectedDate}
                  height={chartHeight}
                />
              )}
            </div>

            {/* 우측(데스크톱) / 하단(모바일): 뉴스 사이드바 */}
            <div className="w-full md:w-[380px] md:shrink-0">
              {selectedDate ? (
                <StockNewsSidebar
                  stockCode={selectedStockCode}
                  date={selectedDate}
                  height={chartHeight}
                />
              ) : (
                <div
                  className="flex flex-col items-center justify-center rounded-xl border-2 border-dashed"
                  style={{ height: `${chartHeight}px` }}
                >
                  <CandlestickIcon className="mb-3 h-8 w-8 text-muted-foreground/20" />
                  <p className="text-sm text-muted-foreground">
                    차트에서 캔들을 클릭하면
                  </p>
                  <p className="text-sm text-muted-foreground">
                    해당 날짜의 뉴스가 표시됩니다
                  </p>
                </div>
              )}
            </div>
          </div>

          {/* 뉴스 밀도 범례 */}
          {dailySummaries.length > 0 && (
            <div className="flex items-center gap-4 rounded-lg border bg-card px-4 py-2 text-xs text-muted-foreground">
              <span className="font-medium">차트 마커:</span>
              <div className="flex items-center gap-1">
                <div className="h-2.5 w-2.5 rounded-full bg-green-500" />
                <span>긍정</span>
              </div>
              <div className="flex items-center gap-1">
                <div className="h-2.5 w-2.5 rounded-full bg-red-500" />
                <span>부정</span>
              </div>
              <div className="flex items-center gap-1">
                <div className="h-2.5 w-2.5 rounded-full bg-gray-500" />
                <span>중립</span>
              </div>
              <div className="flex items-center gap-1">
                <div className="h-2.5 w-2.5 rounded-full bg-amber-500" />
                <span>중요 공시</span>
              </div>
              <span className="ml-2 text-muted-foreground/60">
                캔들 또는 마커를 클릭하면 해당 날짜의 뉴스를 확인할 수 있습니다
              </span>
            </div>
          )}

          {/* AI 투자 시그널 패널 */}
          <SignalPanel
            stockCode={selectedStockCode}
            stockName={stockInfo?.name}
          />
        </div>
      )}
    </div>
  );
}
