'use client';

import { useMemo, type FC } from 'react';
import dynamic from 'next/dynamic';
import Link from 'next/link';
import { format, parseISO } from 'date-fns';
import { ko } from 'date-fns/locale';
import {
  ArrowLeft,
  Bot,
  Clock,
  ExternalLink,
  FileText,
  Newspaper,
  BarChart3,
  TrendingUp,
  TrendingDown,
  Minus,
} from 'lucide-react';
import { cn } from '@/lib/utils';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import {
  CATEGORY_MAP,
  CONTENT_TYPE_MAP,
  FALLBACK_CATEGORY_INFO,
  FALLBACK_CONTENT_TYPE_INFO,
  FALLBACK_SENTIMENT_INFO,
  FALLBACK_SOURCE_TYPE_INFO,
  SENTIMENT_MAP,
  SOURCE_TYPE_MAP,
} from '@/entities/article';
import type { Article, SourceType } from '@/entities/article';
import { MARKET_MAP, PERIOD_MAP } from '@/entities/stock';
import type { ChartPeriod, StockMarket } from '@/entities/stock';
import { timeAgo } from '@/shared/lib/dateUtils';
import { useIntersectionObserver } from '@/shared/hooks/useIntersectionObserver';
import { useNewsDensity, useSignalHistory, useStockClusters, useStockDetail, useStockPrices, useStockTimeline } from '../hooks/useStocks';
import { useChartPeriod } from '../hooks/useStockTimeline';
import { SignalCard } from './SignalCard';

const CandlestickChart = dynamic(
  () => import('./CandlestickChart').then((m) => m.CandlestickChart),
  {
    ssr: false,
    loading: () => (
      <div className="flex h-[360px] items-center justify-center rounded-lg border bg-card">
        <div className="h-8 w-8 animate-spin rounded-full border-2 border-muted border-t-primary" />
      </div>
    ),
  },
);

const CHART_HEIGHT = 360;
const TIMELINE_PERIODS: ChartPeriod[] = ['1M', '6M', '1Y'];

interface StockOverviewProps {
  code: string;
}

/**
 * 종목 상세 페이지 메인 컴포넌트 (/stocks/{code})
 * - 단일 종목 영구 링크용 (분석 페이지 /analysis 와 차별화)
 * - 헤더 + 캔들 차트 + 최근 AI 시그널 + 날짜별 그룹화 타임라인
 */
export const StockOverview: FC<StockOverviewProps> = ({ code }) => {
  const { period, setPeriod } = useChartPeriod('1Y');

  const { data: detailData, isLoading: isDetailLoading } = useStockDetail(code);
  const { data: priceData, isLoading: isPriceLoading } = useStockPrices(code, period);
  const { data: densityData } = useNewsDensity(code, period);
  const { data: signalsData } = useSignalHistory(code);
  const { data: clustersData } = useStockClusters(code);

  const {
    data: timelineData,
    isLoading: isTimelineLoading,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
  } = useStockTimeline(code);

  const { ref: sentinelRef } = useIntersectionObserver<HTMLDivElement>({
    threshold: 0.1,
    rootMargin: '200px',
  });

  const handleSentinelMount = (node: HTMLDivElement | null) => {
    sentinelRef(node);
    if (node && hasNextPage && !isFetchingNextPage) {
      void fetchNextPage();
    }
  };

  const stock = detailData?.data?.stock;
  const contentTypeCounts = detailData?.data?.contentTypeCounts ?? {};
  const totalArticleCount = detailData?.data?.totalArticleCount ?? 0;

  const prices = priceData?.data?.prices ?? [];
  const latestPrice = priceData?.data?.latestPrice;
  const dailySummaries = densityData?.data?.dailySummaries ?? [];

  const latestAggregatorSignal = useMemo(() => {
    const signals = signalsData?.data ?? [];
    return signals.find((s) => s.agentType === 'AGGREGATED') ?? null;
  }, [signalsData]);

  const allArticles: Article[] = useMemo(
    () => timelineData?.pages.flatMap((page) => page.data?.articles ?? []) ?? [],
    [timelineData],
  );

  const dateGroups = useMemo(() => groupArticlesByDate(allArticles), [allArticles]);

  if (isDetailLoading) {
    return <StockOverviewSkeleton />;
  }

  if (!stock) {
    return (
      <div className="py-20 text-center">
        <p className="text-lg font-medium text-muted-foreground">종목을 찾을 수 없습니다</p>
        <Link href="/stocks" className="mt-4 inline-block text-sm text-primary hover:underline">
          ← 종목 목록으로 돌아가기
        </Link>
      </div>
    );
  }

  const marketInfo = MARKET_MAP[stock.market as StockMarket] ?? MARKET_MAP.KOSPI;

  return (
    <div className="space-y-6">
      <Link
        href="/stocks"
        className="inline-flex items-center gap-1 text-sm text-muted-foreground transition-colors hover:text-primary"
      >
        <ArrowLeft className="h-4 w-4" />
        종목 목록
      </Link>

      <section className="rounded-xl border bg-card p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <div className="mb-1 flex items-center gap-3">
              <h1 className="text-2xl font-bold">{stock.name}</h1>
              <Badge variant="outline" className={cn('text-xs', marketInfo.color, marketInfo.bgColor)}>
                {marketInfo.label}
              </Badge>
            </div>
            <p className="text-sm text-muted-foreground">
              종목코드: <span className="font-mono">{stock.code}</span>
              {stock.sector && <span className="ml-3">섹터: {stock.sector}</span>}
              {stock.dartCorpCode && <span className="ml-3">DART: {stock.dartCorpCode}</span>}
            </p>
          </div>

          {latestPrice && (
            <div className="text-right">
              <div className="text-2xl font-bold tabular-nums">
                {latestPrice.close.toLocaleString()}
              </div>
              {latestPrice.changePct != null && (
                <PriceChange changePct={latestPrice.changePct} />
              )}
              <div className="mt-0.5 text-[11px] text-muted-foreground">
                기준일: {latestPrice.date}
              </div>
            </div>
          )}
        </div>

        <div className="mt-4 flex flex-wrap gap-2">
          <StatChip label="전체" count={totalArticleCount} />
          {Object.entries(contentTypeCounts).map(([type, count]) => {
            const info = CONTENT_TYPE_MAP[type as keyof typeof CONTENT_TYPE_MAP];
            if (!info) return null;
            return (
              <StatChip
                key={type}
                label={`${info.emoji} ${info.label}`}
                count={count as number}
              />
            );
          })}
        </div>
      </section>

      <section className="rounded-xl border bg-card p-4 shadow-sm">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-sm font-semibold">캔들 차트</h2>
          <div className="flex gap-1 rounded-lg bg-muted p-1">
            {TIMELINE_PERIODS.map((p) => (
              <button
                key={p}
                type="button"
                onClick={() => setPeriod(p)}
                className={cn(
                  'rounded-md px-3 py-1.5 text-xs font-medium transition-colors',
                  period === p
                    ? 'bg-background text-foreground shadow-sm'
                    : 'text-muted-foreground hover:text-foreground',
                )}
              >
                {PERIOD_MAP[p].label}
              </button>
            ))}
          </div>
        </div>

        {isPriceLoading ? (
          <Skeleton className="h-[360px] w-full" />
        ) : prices.length === 0 ? (
          <div
            className="flex flex-col items-center justify-center rounded-lg border-2 border-dashed text-center"
            style={{ height: CHART_HEIGHT }}
          >
            <BarChart3 className="mb-3 h-10 w-10 text-muted-foreground/30" />
            <p className="text-sm font-medium text-muted-foreground">
              주가 데이터가 아직 수집되지 않았습니다
            </p>
            <p className="mt-1 text-xs text-muted-foreground/70">
              장 마감 후 일일 배치가 완료되면 캔들이 표시됩니다
            </p>
          </div>
        ) : (
          <CandlestickChart prices={prices} newsDensity={dailySummaries} height={CHART_HEIGHT} />
        )}
      </section>

      {clustersData?.data && clustersData.data.length > 0 && (
        <section>
          <div className="mb-2 flex items-center gap-2">
            <Newspaper className="h-4 w-4 text-primary" />
            <h2 className="text-sm font-semibold">관련 클러스터</h2>
            <span className="text-[11px] text-muted-foreground/70">
              {clustersData.data.length}건
            </span>
          </div>
          <div className="grid gap-2 sm:grid-cols-2">
            {clustersData.data.slice(0, 6).map((cluster) => (
              <Link key={cluster.clusterId} href={`/clusters/${cluster.clusterId}`} className="block">
                <Card className="transition-all hover:-translate-y-0.5 hover:shadow-md">
                  <CardContent className="p-3">
                    <div className="mb-1 flex items-center gap-2">
                      <Badge variant="secondary" className="text-[10px]">
                        관련도 {(cluster.relevanceScore * 100).toFixed(0)}%
                      </Badge>
                      <span className="text-[11px] text-muted-foreground">
                        기사 {cluster.articleCount} / 전체 {cluster.memberCount}
                      </span>
                    </div>
                    <p className="line-clamp-2 text-sm font-medium">
                      {cluster.label || cluster.representativeTitle || `클러스터 #${cluster.clusterId}`}
                    </p>
                  </CardContent>
                </Card>
              </Link>
            ))}
          </div>
        </section>
      )}

      {latestAggregatorSignal && (
        <section>
          <div className="mb-2 flex items-center gap-2">
            <Bot className="h-4 w-4 text-primary" />
            <h2 className="text-sm font-semibold">최근 AI 시그널</h2>
          </div>
          <SignalCard signal={latestAggregatorSignal} />
        </section>
      )}

      <section>
        <h2 className="mb-4 text-lg font-bold">관련 콘텐츠 타임라인</h2>

        {isTimelineLoading ? (
          <TimelineSkeleton />
        ) : dateGroups.length === 0 ? (
          <div className="py-16 text-center text-muted-foreground">
            <FileText className="mx-auto mb-3 h-10 w-10 opacity-30" />
            <p>이 종목과 관련된 콘텐츠가 없습니다</p>
          </div>
        ) : (
          <div className="space-y-6">
            {dateGroups.map((group) => (
              <DateGroupSection key={group.key} group={group} />
            ))}

            {hasNextPage && (
              <div ref={handleSentinelMount} className="flex justify-center py-4">
                {isFetchingNextPage && (
                  <div className="h-5 w-5 animate-spin rounded-full border-2 border-muted border-t-primary" />
                )}
              </div>
            )}
          </div>
        )}
      </section>
    </div>
  );
};

interface DateGroup {
  key: string;
  label: string;
  articles: Article[];
}

function groupArticlesByDate(articles: Article[]): DateGroup[] {
  const map = new Map<string, Article[]>();
  for (const article of articles) {
    const key = article.publishedAt ? article.publishedAt.slice(0, 10) : 'unknown';
    const bucket = map.get(key);
    if (bucket) {
      bucket.push(article);
    } else {
      map.set(key, [article]);
    }
  }

  return Array.from(map.entries())
    .sort((a, b) => b[0].localeCompare(a[0]))
    .map(([key, items]) => ({
      key,
      label: key === 'unknown' ? '발행일 미상' : formatGroupDate(key),
      articles: items,
    }));
}

function formatGroupDate(yyyyMmDd: string): string {
  try {
    return format(parseISO(yyyyMmDd), 'yyyy년 M월 d일 (EEEE)', { locale: ko });
  } catch {
    return yyyyMmDd;
  }
}

interface StatChipProps {
  label: string;
  count: number;
}

const StatChip: FC<StatChipProps> = ({ label, count }) => (
  <div className="flex items-center gap-2 rounded-lg bg-muted px-3 py-1.5">
    <span className="text-xs font-medium">{label}</span>
    <Badge variant="secondary" className="text-[11px]">
      {count}
    </Badge>
  </div>
);

interface PriceChangeProps {
  changePct: number;
}

const PriceChange: FC<PriceChangeProps> = ({ changePct }) => {
  const isUp = changePct > 0;
  const isDown = changePct < 0;
  const Icon = isUp ? TrendingUp : isDown ? TrendingDown : Minus;
  return (
    <div
      className={cn(
        'flex items-center justify-end gap-0.5 text-sm font-medium',
        isUp ? 'text-red-500' : isDown ? 'text-blue-500' : 'text-gray-500',
      )}
    >
      <Icon className="h-3.5 w-3.5" />
      {isUp ? '+' : ''}
      {changePct.toFixed(2)}%
    </div>
  );
};

interface DateGroupSectionProps {
  group: DateGroup;
}

const DateGroupSection: FC<DateGroupSectionProps> = ({ group }) => (
  <div>
    <div className="sticky top-0 z-10 -mx-2 mb-3 flex items-center gap-2 bg-background/95 px-2 py-1 backdrop-blur supports-[backdrop-filter]:bg-background/60">
      <Clock className="h-3.5 w-3.5 text-muted-foreground" />
      <span className="text-xs font-semibold text-muted-foreground">{group.label}</span>
      <span className="text-[11px] text-muted-foreground/70">{group.articles.length}건</span>
    </div>

    <div className="space-y-2">
      {group.articles.map((article) => (
        <TimelineArticleCard key={article.id} article={article} />
      ))}
    </div>
  </div>
);

interface TimelineArticleCardProps {
  article: Article;
}

const TimelineArticleCard: FC<TimelineArticleCardProps> = ({ article }) => {
  const contentTypeInfo = CONTENT_TYPE_MAP[article.contentType] ?? FALLBACK_CONTENT_TYPE_INFO;
  const categoryInfo = CATEGORY_MAP[article.category] ?? FALLBACK_CATEGORY_INFO;
  const sentimentInfo = SENTIMENT_MAP[article.sentiment] ?? FALLBACK_SENTIMENT_INFO;
  const sourceTypeInfo =
    SOURCE_TYPE_MAP[article.sourceType as SourceType] ?? FALLBACK_SOURCE_TYPE_INFO;
  const isSns = article.sourceType === 'TELEGRAM';

  const Icon =
    article.contentType === 'DISCLOSURE'
      ? FileText
      : article.contentType === 'RESEARCH'
        ? BarChart3
        : Newspaper;

  return (
    <Link href={`/articles/${article.id}`} className="block">
      <Card className="group transition-all hover:-translate-y-0.5 hover:shadow-md">
        <CardContent className="flex gap-3 p-4">
          <div
            className={cn(
              'flex h-9 w-9 shrink-0 items-center justify-center rounded-full border bg-background',
              contentTypeInfo.color,
            )}
          >
            <Icon className="h-4 w-4" />
          </div>

          <div className="min-w-0 flex-1">
            <div className="mb-1 flex flex-wrap items-center gap-1.5">
              <Badge variant="outline" className={cn('text-[10px]', contentTypeInfo.color, contentTypeInfo.bgColor)}>
                {contentTypeInfo.emoji} {contentTypeInfo.label}
              </Badge>
              <Badge
                variant={isSns ? 'outline' : 'secondary'}
                className={cn('text-[10px]', isSns && 'border-amber-300 bg-amber-50 text-amber-800')}
              >
                {sourceTypeInfo.emoji} {sourceTypeInfo.label}
                {isSns && ' · 참고용'}
              </Badge>
              <Badge variant="secondary" className="text-[10px]">
                {categoryInfo.emoji} {categoryInfo.label}
              </Badge>
              <Badge variant="outline" className={cn('text-[10px]', sentimentInfo.color)}>
                {sentimentInfo.label}
              </Badge>
              {article.importanceScore >= 0.7 && (
                <Badge variant="destructive" className="text-[10px]">
                  <TrendingUp className="mr-0.5 h-3 w-3" />
                  중요
                </Badge>
              )}
            </div>

            <h3 className="line-clamp-2 text-sm font-semibold text-card-foreground group-hover:text-primary">
              {article.title}
            </h3>
            {article.summary && (
              <p className="mt-1 line-clamp-2 text-xs text-muted-foreground">{article.summary}</p>
            )}

            <div className="mt-2 flex items-center justify-between text-[11px] text-muted-foreground">
              <span>{timeAgo(article.publishedAt)}</span>
              {article.originalUrl && <ExternalLink className="h-3 w-3" />}
            </div>
          </div>
        </CardContent>
      </Card>
    </Link>
  );
};

const TimelineSkeleton: FC = () => (
  <div className="space-y-3">
    {Array.from({ length: 4 }).map((_, idx) => (
      <Skeleton key={idx} className="h-24 w-full" />
    ))}
  </div>
);

const StockOverviewSkeleton: FC = () => (
  <div className="space-y-6">
    <Skeleton className="h-4 w-24" />
    <Skeleton className="h-32 w-full rounded-xl" />
    <Skeleton className="h-[400px] w-full rounded-xl" />
    <div className="space-y-3">
      {Array.from({ length: 4 }).map((_, idx) => (
        <Skeleton key={idx} className="h-24 w-full" />
      ))}
    </div>
  </div>
);
