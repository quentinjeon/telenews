'use client';

import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import {
  CONTENT_TYPE_MAP,
  CATEGORY_MAP,
  SENTIMENT_MAP,
  FALLBACK_CATEGORY_INFO,
  FALLBACK_SENTIMENT_INFO,
  FALLBACK_CONTENT_TYPE_INFO,
} from '@/entities/article';
import { MARKET_MAP } from '@/entities/stock';
import type { StockMarket } from '@/entities/stock';
import { useStockDetail, useStockTimeline } from '../hooks/useStocks';
import { useIntersectionObserver } from '@/shared/hooks/useIntersectionObserver';
import { timeAgo, formatDate } from '@/shared/lib/dateUtils';
import { cn } from '@/lib/utils';
import Link from 'next/link';
import {
  TrendingUp,
  Clock,
  FileText,
  Newspaper,
  BarChart3,
  ArrowLeft,
  ExternalLink,
} from 'lucide-react';

interface StockTimelineProps {
  code: string;
}

/**
 * 종목 타임라인 컴포넌트
 * - 종목 상세 정보 + 관련 뉴스/공시/리서치 타임라인
 *
 * @deprecated Phase 4 (2026-05-17) 이후 `StockOverview` 가 통합 종목 페이지로
 *             자리잡으면서 본 컴포넌트는 어디에서도 import 되지 않는다.
 *             신규 페이지/기능에는 `StockOverview` (`/stocks/[code]`) 를 사용하라.
 *             컴포넌트는 추후 Phase 5 정리 라운드에서 제거 예정 (handoff §4.2 followup-stock-cleanup).
 */
export const StockTimeline = ({ code }: StockTimelineProps) => {
  const { data: detailData, isLoading: isDetailLoading } = useStockDetail(code);
  const {
    data: timelineData,
    isLoading: isTimelineLoading,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
  } = useStockTimeline(code);

  const { ref: bottomRef } = useIntersectionObserver<HTMLDivElement>({
    threshold: 0.1,
    rootMargin: '200px',
  });

  // 무한스크롤 트리거
  const observerRef = (node: HTMLDivElement | null) => {
    bottomRef(node);
    if (node && hasNextPage && !isFetchingNextPage) {
      fetchNextPage();
    }
  };

  const stock = detailData?.data?.stock;
  const contentTypeCounts = detailData?.data?.contentTypeCounts ?? {};
  const totalArticleCount = detailData?.data?.totalArticleCount ?? 0;

  const allArticles = timelineData?.pages.flatMap((p) => p.data?.articles ?? []) ?? [];

  if (isDetailLoading) {
    return (
      <div className="flex justify-center py-20">
        <div className="h-8 w-8 animate-spin rounded-full border-2 border-muted border-t-primary" />
      </div>
    );
  }

  if (!stock) {
    return (
      <div className="py-20 text-center">
        <p className="text-lg font-medium text-muted-foreground">종목을 찾을 수 없습니다</p>
        <Link href="/stocks" className="mt-4 inline-block text-primary hover:underline">
          ← 종목 목록으로 돌아가기
        </Link>
      </div>
    );
  }

  const marketInfo = MARKET_MAP[stock.market as StockMarket] ?? MARKET_MAP.KOSPI;

  return (
    <div className="space-y-6">
      {/* 뒤로가기 */}
      <Link
        href="/stocks"
        className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-primary transition-colors"
      >
        <ArrowLeft className="h-4 w-4" />
        종목 목록
      </Link>

      {/* 종목 헤더 */}
      <div className="rounded-xl border bg-card p-6 shadow-sm">
        <div className="flex items-start justify-between">
          <div>
            <div className="flex items-center gap-3 mb-2">
              <h1 className="text-2xl font-bold">{stock.name}</h1>
              <Badge variant="outline" className={cn('text-sm', marketInfo.color, marketInfo.bgColor)}>
                {marketInfo.label}
              </Badge>
            </div>
            <p className="text-sm text-muted-foreground">
              종목코드: {stock.code}
              {stock.sector && <span className="ml-3">섹터: {stock.sector}</span>}
              {stock.dartCorpCode && <span className="ml-3">DART: {stock.dartCorpCode}</span>}
            </p>
          </div>
        </div>

        {/* 콘텐츠 유형별 통계 */}
        <div className="mt-4 flex gap-4 flex-wrap">
          <div className="flex items-center gap-2 rounded-lg bg-muted px-3 py-2">
            <span className="text-sm font-medium">전체</span>
            <Badge variant="secondary">{totalArticleCount}</Badge>
          </div>
          {Object.entries(contentTypeCounts).map(([type, count]) => {
            const info = CONTENT_TYPE_MAP[type as keyof typeof CONTENT_TYPE_MAP];
            if (!info) return null;
            return (
              <div key={type} className="flex items-center gap-2 rounded-lg bg-muted px-3 py-2">
                <span className="text-sm">{info.emoji} {info.label}</span>
                <Badge variant="secondary">{count}</Badge>
              </div>
            );
          })}
        </div>
      </div>

      {/* 타임라인 */}
      <div>
        <h2 className="mb-4 text-lg font-bold">관련 콘텐츠 타임라인</h2>

        {isTimelineLoading ? (
          <div className="flex justify-center py-8">
            <div className="h-6 w-6 animate-spin rounded-full border-2 border-muted border-t-primary" />
          </div>
        ) : allArticles.length === 0 ? (
          <div className="py-12 text-center text-muted-foreground">
            <FileText className="mx-auto mb-3 h-10 w-10 opacity-30" />
            <p>이 종목과 관련된 콘텐츠가 없습니다</p>
          </div>
        ) : (
          <div className="relative space-y-0">
            {/* 타임라인 세로선 */}
            <div className="absolute left-5 top-0 bottom-0 w-px bg-border" />

            {allArticles.map((article, index) => {
              const contentTypeInfo = CONTENT_TYPE_MAP[article.contentType] ?? FALLBACK_CONTENT_TYPE_INFO;
              const categoryInfo = CATEGORY_MAP[article.category] ?? FALLBACK_CATEGORY_INFO;
              const sentimentInfo = SENTIMENT_MAP[article.sentiment] ?? FALLBACK_SENTIMENT_INFO;

              const Icon =
                article.contentType === 'DISCLOSURE'
                  ? FileText
                  : article.contentType === 'RESEARCH'
                    ? BarChart3
                    : Newspaper;

              return (
                <div key={article.id} className="relative flex gap-4 pb-6">
                  {/* 타임라인 아이콘 */}
                  <div
                    className={cn(
                      'relative z-10 flex h-10 w-10 shrink-0 items-center justify-center rounded-full border-2 bg-background',
                      contentTypeInfo?.color ?? 'text-gray-500',
                    )}
                  >
                    <Icon className="h-4 w-4" />
                  </div>

                  {/* 기사 카드 */}
                  <Link href={`/articles/${article.id}`} className="flex-1 min-w-0">
                    <Card className="transition-all hover:shadow-md hover:-translate-y-0.5 cursor-pointer">
                      <CardContent className="p-4">
                        <div className="flex items-center gap-2 mb-2 flex-wrap">
                          {contentTypeInfo && (
                            <Badge
                              variant="outline"
                              className={cn('text-xs', contentTypeInfo.color, contentTypeInfo.bgColor)}
                            >
                              {contentTypeInfo.emoji} {contentTypeInfo.label}
                            </Badge>
                          )}
                          <Badge variant="secondary" className="text-xs">
                            {categoryInfo.emoji} {categoryInfo.label}
                          </Badge>
                          <Badge variant="outline" className={cn('text-xs', sentimentInfo.color)}>
                            {sentimentInfo.label}
                          </Badge>
                          {article.importanceScore >= 0.7 && (
                            <Badge variant="destructive" className="text-xs">
                              <TrendingUp className="mr-1 h-3 w-3" />
                              중요
                            </Badge>
                          )}
                        </div>

                        <h3 className="line-clamp-2 font-semibold text-card-foreground group-hover:text-primary">
                          {article.title}
                        </h3>
                        <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">
                          {article.summary}
                        </p>

                        <div className="mt-2 flex items-center justify-between text-xs text-muted-foreground">
                          <div className="flex items-center gap-1">
                            <Clock className="h-3 w-3" />
                            <span>{timeAgo(article.publishedAt)}</span>
                          </div>
                          {article.originalUrl && (
                            <ExternalLink className="h-3 w-3" />
                          )}
                        </div>
                      </CardContent>
                    </Card>
                  </Link>
                </div>
              );
            })}

            {/* 무한스크롤 센티넬 */}
            {hasNextPage && (
              <div ref={observerRef} className="flex justify-center py-4">
                {isFetchingNextPage && (
                  <div className="h-5 w-5 animate-spin rounded-full border-2 border-muted border-t-primary" />
                )}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
};
