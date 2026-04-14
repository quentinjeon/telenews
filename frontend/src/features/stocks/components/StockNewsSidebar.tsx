'use client';

import { type FC, useState } from 'react';
import { cn } from '@/lib/utils';
import { useStockNewsByDate } from '../hooks/useStocks';
import { SidebarNewsCard } from './SidebarNewsCard';
import type { ContentType } from '@/entities/article';
import { CONTENT_TYPE_MAP, ALL_CONTENT_TYPES } from '@/entities/article';
import { format, parseISO } from 'date-fns';
import { ko } from 'date-fns/locale';
import { CalendarDays, Newspaper } from 'lucide-react';

interface StockNewsSidebarProps {
  stockCode: string;
  /** 표시할 날짜 (yyyy-MM-dd) */
  date: string;
  /** 차트 높이에 맞추기 위한 높이 */
  height?: number;
}

/**
 * byul.ai 스타일 뉴스 사이드바
 * - 날짜 헤더 + 콘텐츠 유형 필터
 * - 뉴스 카드 스크롤 리스트
 * - 차트 오른쪽에 배치
 */
export const StockNewsSidebar: FC<StockNewsSidebarProps> = ({
  stockCode,
  date,
  height = 520,
}) => {
  const [contentTypeFilter, setContentTypeFilter] = useState<ContentType | undefined>(undefined);
  const { data, isLoading, isError } = useStockNewsByDate(stockCode, date, contentTypeFilter);

  const response = data?.data;
  const articles = response?.articles ?? [];

  const formattedDate = (() => {
    try {
      return format(parseISO(date), 'yyyy년 M월 d일', { locale: ko });
    } catch {
      return date;
    }
  })();

  return (
    <div
      className="flex flex-col rounded-xl border bg-card"
      style={{ height: `${height}px` }}
    >
      {/* 날짜 헤더 (byul.ai 스타일) */}
      <div className="shrink-0 border-b px-4 py-3">
        <div className="flex items-center gap-2">
          <CalendarDays className="h-4 w-4 text-muted-foreground" />
          <span className="text-sm font-semibold">{formattedDate}</span>
        </div>
      </div>

      {/* 콘텐츠 유형 필터 (소형) */}
      <div className="flex shrink-0 items-center gap-1 overflow-x-auto border-b px-3 py-1.5">
        <button
          onClick={() => setContentTypeFilter(undefined)}
          className={cn(
            'whitespace-nowrap rounded px-2 py-0.5 text-[11px] font-medium transition-colors',
            contentTypeFilter === undefined
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:bg-muted',
          )}
        >
          전체
        </button>
        {ALL_CONTENT_TYPES.map((ct) => (
          <button
            key={ct}
            onClick={() => setContentTypeFilter(ct)}
            className={cn(
              'whitespace-nowrap rounded px-2 py-0.5 text-[11px] font-medium transition-colors',
              contentTypeFilter === ct
                ? 'bg-primary text-primary-foreground'
                : 'text-muted-foreground hover:bg-muted',
            )}
          >
            {CONTENT_TYPE_MAP[ct].emoji} {CONTENT_TYPE_MAP[ct].label}
          </button>
        ))}
      </div>

      {/* 뉴스 카드 리스트 (스크롤) */}
      <div className="flex-1 overflow-y-auto p-3">
        {isLoading ? (
          <div className="flex h-full items-center justify-center">
            <div className="h-6 w-6 animate-spin rounded-full border-2 border-muted border-t-primary" />
          </div>
        ) : isError ? (
          <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
            데이터를 불러오지 못했습니다
          </div>
        ) : articles.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center gap-2">
            <Newspaper className="h-8 w-8 text-muted-foreground/20" />
            <p className="text-xs text-muted-foreground">
              해당 날짜에 관련 뉴스가 없습니다
            </p>
          </div>
        ) : (
          <div className="space-y-2.5">
            {articles.map((article) => (
              <SidebarNewsCard key={article.id} article={article} />
            ))}
          </div>
        )}
      </div>

      {/* 건수 표시 */}
      {articles.length > 0 && (
        <div className="shrink-0 border-t px-4 py-1.5 text-center text-[10px] text-muted-foreground">
          {articles.length}건의 관련 뉴스
        </div>
      )}
    </div>
  );
};
