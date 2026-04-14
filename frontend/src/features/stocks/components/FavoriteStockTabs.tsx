'use client';

import type { FC } from 'react';
import { cn } from '@/lib/utils';
import { useStockAnalysisStore } from '../stores/stockAnalysisStore';
import { StockSearchDialog } from './StockSearchDialog';
import { X, Search } from 'lucide-react';
import { ScrollArea, ScrollBar } from '@/components/ui/scroll-area';

/**
 * 관심 종목 탭 바
 * - 관심 종목 수평 스크롤 탭 + 검색 버튼 + 종목 삭제
 */
export const FavoriteStockTabs: FC = () => {
  const {
    selectedStockCode,
    favoriteStocks,
    setSelectedStockCode,
    removeFavoriteStock,
  } = useStockAnalysisStore();

  return (
    <div className="flex items-center gap-2">
      {/* 종목 검색 버튼 */}
      <StockSearchDialog>
        <Search className="h-3.5 w-3.5" />
        종목 검색
      </StockSearchDialog>

      {/* 관심 종목 탭 */}
      {favoriteStocks.length > 0 && (
        <ScrollArea className="flex-1">
          <div className="flex gap-1.5 pb-1">
            {favoriteStocks.map((code) => (
              <button
                key={code}
                onClick={() => setSelectedStockCode(code)}
                className={cn(
                  'group flex shrink-0 items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium transition-colors',
                  selectedStockCode === code
                    ? 'border-primary bg-primary text-primary-foreground'
                    : 'border-border bg-card text-muted-foreground hover:border-primary/50 hover:text-foreground',
                )}
              >
                <span>{code}</span>
                <span
                  role="button"
                  tabIndex={0}
                  onClick={(e) => {
                    e.stopPropagation();
                    removeFavoriteStock(code);
                    if (selectedStockCode === code) {
                      setSelectedStockCode(null);
                    }
                  }}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.stopPropagation();
                      removeFavoriteStock(code);
                      if (selectedStockCode === code) {
                        setSelectedStockCode(null);
                      }
                    }
                  }}
                  className={cn(
                    'inline-flex cursor-pointer rounded-sm opacity-0 transition-opacity group-hover:opacity-100',
                    selectedStockCode === code ? 'text-primary-foreground/70 hover:text-primary-foreground' : 'text-muted-foreground hover:text-foreground',
                  )}
                >
                  <X className="h-3 w-3" />
                </span>
              </button>
            ))}
          </div>
          <ScrollBar orientation="horizontal" />
        </ScrollArea>
      )}

      {/* 빈 상태 안내 */}
      {favoriteStocks.length === 0 && (
        <span className="text-xs text-muted-foreground">
          종목을 검색하여 관심종목에 추가하세요 (최대 10개)
        </span>
      )}
    </div>
  );
};
