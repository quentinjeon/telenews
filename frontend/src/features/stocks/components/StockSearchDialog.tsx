'use client';

import { useState, type FC } from 'react';
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { useDebounce } from '@/shared/hooks/useDebounce';
import { useAnalysisStockSearch } from '../hooks/useStocks';
import { useStockAnalysisStore } from '../stores/stockAnalysisStore';
import { cn } from '@/lib/utils';
import { Search, Plus, Check } from 'lucide-react';

interface StockSearchDialogProps {
  /** 다이얼로그 트리거 (children) */
  children: React.ReactNode;
}

/**
 * 종목 검색 다이얼로그
 * - 검색 → 종목 선택 or 관심종목 추가
 */
export const StockSearchDialog: FC<StockSearchDialogProps> = ({ children }) => {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const debouncedQuery = useDebounce(query, 300);

  const { data, isLoading } = useAnalysisStockSearch(debouncedQuery);
  const stocks = data?.data ?? [];

  const { setSelectedStockCode, addFavoriteStock, favoriteStocks } = useStockAnalysisStore();

  const handleSelectStock = (code: string) => {
    setSelectedStockCode(code);
    setOpen(false);
    setQuery('');
  };

  const handleAddFavorite = (e: React.MouseEvent, code: string) => {
    e.stopPropagation();
    addFavoriteStock(code);
  };

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger render={<Button variant="outline" size="sm" className="shrink-0 gap-1.5" />}>
        {children}
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>종목 검색</DialogTitle>
        </DialogHeader>

        {/* 검색 입력 */}
        <div className="relative">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            placeholder="종목명 또는 코드 검색..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            className="pl-10"
            autoFocus
          />
        </div>

        {/* 검색 결과 */}
        <div className="max-h-72 overflow-y-auto">
          {isLoading ? (
            <div className="flex justify-center py-6">
              <div className="h-5 w-5 animate-spin rounded-full border-2 border-muted border-t-primary" />
            </div>
          ) : query.length === 0 ? (
            <div className="py-6 text-center text-sm text-muted-foreground">
              종목명 또는 코드를 입력하세요
            </div>
          ) : stocks.length === 0 ? (
            <div className="py-6 text-center text-sm text-muted-foreground">검색 결과가 없습니다</div>
          ) : (
            <div className="space-y-1">
              {stocks.map((stock) => {
                const isFavorite = favoriteStocks.includes(stock.code);
                return (
                  <button
                    key={stock.code}
                    onClick={() => handleSelectStock(stock.code)}
                    className="flex w-full items-center justify-between rounded-lg px-3 py-2.5 text-left transition-colors hover:bg-accent"
                  >
                    <div className="flex items-center gap-3">
                      <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-primary/10 text-xs font-bold text-primary">
                        {stock.code.slice(0, 3)}
                      </div>
                      <div>
                        <p className="text-sm font-medium">{stock.name}</p>
                        <p className="text-xs text-muted-foreground">{stock.code}</p>
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      <Badge variant="outline" className="text-[10px]">
                        {stock.marketDisplayName}
                      </Badge>
                      {stock.latestPrice != null && (
                        <span className="text-xs font-medium">{stock.latestPrice.toLocaleString()}</span>
                      )}
                      <span
                        role="button"
                        tabIndex={0}
                        onClick={(e) => handleAddFavorite(e, stock.code)}
                        onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') handleAddFavorite(e as unknown as React.MouseEvent, stock.code); }}
                        className={cn(
                          'inline-flex cursor-pointer rounded-md p-1 transition-colors',
                          isFavorite ? 'text-yellow-500' : 'text-muted-foreground hover:text-yellow-500',
                        )}
                      >
                        {isFavorite ? <Check className="h-3.5 w-3.5" /> : <Plus className="h-3.5 w-3.5" />}
                      </span>
                    </div>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
};
