'use client';

import { useState } from 'react';
import { Loader2, Plus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { WatchlistTable } from '@/features/watchlist/components/WatchlistTable';
import { AddStockModal } from '@/features/watchlist/components/AddStockModal';
import { useWatchlist } from '@/features/watchlist/hooks/useWatchlist';

export default function WatchlistPage() {
  const [open, setOpen] = useState(false);
  const { data, isLoading, isError } = useWatchlist();

  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">관심종목</h1>
          <p className="text-sm text-muted-foreground">
            관심 있는 종목을 등록하고 알림 설정을 관리합니다 (최대 50개).
          </p>
        </div>
        <Button onClick={() => setOpen(true)}>
          <Plus className="mr-2 h-4 w-4" /> 관심종목 추가
        </Button>
      </header>

      {isLoading && (
        <div className="flex items-center justify-center py-12">
          <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
        </div>
      )}

      {isError && (
        <div className="rounded-lg border border-destructive/40 bg-destructive/10 p-4 text-sm text-destructive">
          관심종목을 불러오지 못했습니다.
        </div>
      )}

      {data?.success && data.data && <WatchlistTable items={data.data} />}

      <AddStockModal open={open} onOpenChange={setOpen} />
    </div>
  );
}
