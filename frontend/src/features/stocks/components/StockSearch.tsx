'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { useStockList } from '../hooks/useStocks';
import { useDebounce } from '@/shared/hooks/useDebounce';
import { MARKET_MAP } from '@/entities/stock';
import type { StockMarket } from '@/entities/stock';
import { Search, TrendingUp } from 'lucide-react';
import { cn } from '@/lib/utils';

type MarketFilter = 'ALL' | StockMarket;
const MARKET_FILTERS: { value: MarketFilter; label: string }[] = [
  { value: 'ALL', label: '전체' },
  { value: 'KOSPI', label: '코스피' },
  { value: 'KOSDAQ', label: '코스닥' },
  { value: 'NASDAQ', label: 'NASDAQ' },
  { value: 'NYSE', label: 'NYSE' },
];

/**
 * 종목 검색 컴포넌트
 * - 검색어 입력 → 종목 목록 필터링 → 클릭 시 종목 상세 페이지 이동
 * - 시장 필터 (전체/코스피/코스닥/NASDAQ/NYSE)
 */
export const StockSearch = () => {
  const [query, setQuery] = useState('');
  const [marketFilter, setMarketFilter] = useState<MarketFilter>('ALL');
  const debouncedQuery = useDebounce(query, 300);
  const router = useRouter();

  const { data, isLoading } = useStockList(
    debouncedQuery || undefined,
    marketFilter === 'ALL' ? undefined : marketFilter,
  );
  const stocks = data?.data ?? [];

  return (
    <div className="space-y-4">
      {/* 검색 입력 */}
      <div className="relative">
        <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
        <Input
          placeholder="종목명 또는 종목코드 검색..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          className="pl-10"
        />
      </div>

      {/* 시장 필터 (검색어 없을 때만 의미 있음) */}
      <div className="flex flex-wrap gap-1.5">
        {MARKET_FILTERS.map((m) => (
          <button
            key={m.value}
            onClick={() => setMarketFilter(m.value)}
            className={cn(
              'rounded-full border px-3 py-1 text-xs font-medium transition-colors',
              marketFilter === m.value
                ? 'border-primary bg-primary text-primary-foreground'
                : 'border-input bg-background text-muted-foreground hover:bg-accent',
            )}
            disabled={!!debouncedQuery}
            title={debouncedQuery ? '검색어 입력 중에는 필터가 적용되지 않습니다' : undefined}
          >
            {m.label}
          </button>
        ))}
      </div>

      {/* 종목 목록 */}
      {isLoading ? (
        <div className="flex justify-center py-8">
          <div className="h-6 w-6 animate-spin rounded-full border-2 border-muted border-t-primary" />
        </div>
      ) : stocks.length === 0 ? (
        <div className="py-12 text-center text-muted-foreground">
          <TrendingUp className="mx-auto mb-3 h-10 w-10 opacity-30" />
          <p className="text-sm">
            {query ? '검색 결과가 없습니다' : '등록된 종목이 없습니다'}
          </p>
        </div>
      ) : (
        <div className="grid gap-2">
          {stocks.map((stock) => {
            const marketInfo = MARKET_MAP[stock.market as StockMarket] ?? MARKET_MAP.KOSPI;
            return (
              <button
                key={stock.id}
                onClick={() => router.push(`/stocks/${stock.code}`)}
                className="flex items-center justify-between rounded-lg border p-3 text-left transition-colors hover:bg-accent"
              >
                <div className="flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-primary/10 text-sm font-bold text-primary">
                    {stock.code.slice(0, 3)}
                  </div>
                  <div>
                    <p className="font-medium">{stock.name}</p>
                    <p className="text-xs text-muted-foreground">{stock.code}</p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  {stock.sector && (
                    <span className="text-xs text-muted-foreground">{stock.sector}</span>
                  )}
                  <Badge
                    variant="outline"
                    className={cn('text-xs', marketInfo.color, marketInfo.bgColor)}
                  >
                    {marketInfo.label}
                  </Badge>
                </div>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
};
