'use client';

import { useState, type FC } from 'react';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';
import { useStockNewsByDate } from '../hooks/useStocks';
import { StockNewsCard } from './StockNewsCard';
import type { ContentType } from '@/entities/article';
import { CONTENT_TYPE_MAP, ALL_CONTENT_TYPES } from '@/entities/article';
import { format, parseISO } from 'date-fns';
import { ko } from 'date-fns/locale';
import { CalendarDays, X, TrendingUp, TrendingDown } from 'lucide-react';

interface StockNewsByDateProps {
  stockCode: string;
  date: string;
  onClose?: () => void;
}

/**
 * 특정 날짜의 종목 관련 뉴스 패널
 * - 캔들 클릭 시 표시
 * - 콘텐츠 유형 필터 (전체 | 뉴스 | 공시 | 리서치)
 */
export const StockNewsByDate: FC<StockNewsByDateProps> = ({ stockCode, date, onClose }) => {
  const [contentTypeFilter, setContentTypeFilter] = useState<ContentType | undefined>(undefined);
  const { data, isLoading, isError } = useStockNewsByDate(stockCode, date, contentTypeFilter);

  const response = data?.data;
  const articles = response?.articles ?? [];
  const priceInfo = response?.priceInfo;

  const formattedDate = (() => {
    try {
      return format(parseISO(date), 'yyyy년 M월 d일 (EEE)', { locale: ko });
    } catch {
      return date;
    }
  })();

  return (
    <div className="rounded-xl border bg-card shadow-sm">
      {/* 헤더 */}
      <div className="flex items-center justify-between border-b px-4 py-3">
        <div className="flex items-center gap-2">
          <CalendarDays className="h-4 w-4 text-primary" />
          <span className="text-sm font-semibold">{formattedDate}</span>
          <Badge variant="secondary" className="text-[10px]">
            {articles.length}건
          </Badge>
        </div>
        {onClose && (
          <button onClick={onClose} className="rounded-md p-1 hover:bg-muted">
            <X className="h-4 w-4 text-muted-foreground" />
          </button>
        )}
      </div>

      {/* 당일 주가 정보 */}
      {priceInfo && (
        <div className="flex items-center gap-4 border-b px-4 py-2 text-xs">
          <span className="font-semibold">{priceInfo.close.toLocaleString()}원</span>
          {priceInfo.changePct != null && (
            <span
              className={cn(
                'flex items-center gap-0.5 font-medium',
                priceInfo.changePct > 0 ? 'text-red-500' : priceInfo.changePct < 0 ? 'text-blue-500' : 'text-gray-500',
              )}
            >
              {priceInfo.changePct > 0 ? (
                <TrendingUp className="h-3 w-3" />
              ) : priceInfo.changePct < 0 ? (
                <TrendingDown className="h-3 w-3" />
              ) : null}
              {priceInfo.changePct > 0 ? '+' : ''}
              {priceInfo.changePct}%
            </span>
          )}
          <span className="text-muted-foreground">
            시 {priceInfo.open.toLocaleString()} / 고 {priceInfo.high.toLocaleString()} / 저{' '}
            {priceInfo.low.toLocaleString()}
          </span>
        </div>
      )}

      {/* 콘텐츠 유형 필터 */}
      <div className="flex items-center gap-1 border-b px-4 py-2">
        <button
          onClick={() => setContentTypeFilter(undefined)}
          className={cn(
            'rounded-md px-2.5 py-1 text-xs font-medium transition-colors',
            contentTypeFilter === undefined ? 'bg-primary text-primary-foreground' : 'text-muted-foreground hover:bg-muted',
          )}
        >
          전체
        </button>
        {ALL_CONTENT_TYPES.map((ct) => (
          <button
            key={ct}
            onClick={() => setContentTypeFilter(ct)}
            className={cn(
              'rounded-md px-2.5 py-1 text-xs font-medium transition-colors',
              contentTypeFilter === ct ? 'bg-primary text-primary-foreground' : 'text-muted-foreground hover:bg-muted',
            )}
          >
            {CONTENT_TYPE_MAP[ct].emoji} {CONTENT_TYPE_MAP[ct].label}
          </button>
        ))}
      </div>

      {/* 뉴스 목록 */}
      <div className="max-h-[500px] overflow-y-auto p-3">
        {isLoading ? (
          <div className="flex justify-center py-8">
            <div className="h-6 w-6 animate-spin rounded-full border-2 border-muted border-t-primary" />
          </div>
        ) : isError ? (
          <div className="py-8 text-center text-sm text-muted-foreground">데이터를 불러오지 못했습니다</div>
        ) : articles.length === 0 ? (
          <div className="py-8 text-center text-sm text-muted-foreground">해당 날짜에 관련 뉴스가 없습니다</div>
        ) : (
          <div className="space-y-2">
            {articles.map((article) => (
              <StockNewsCard key={article.id} article={article} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
