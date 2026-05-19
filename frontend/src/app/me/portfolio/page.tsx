'use client';

import { useState } from 'react';
import { Loader2, Plus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { PortfolioTable } from '@/features/portfolio/components/PortfolioTable';
import { AddPositionModal } from '@/features/portfolio/components/AddPositionModal';
import { usePortfolio } from '@/features/portfolio/hooks/usePortfolio';

export default function PortfolioPage() {
  const [open, setOpen] = useState(false);
  const { data, isLoading, isError } = usePortfolio();

  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">포트폴리오</h1>
          <p className="text-sm text-muted-foreground">
            보유 종목과 평균 매수가, 평가 손익을 한눈에 확인합니다.
          </p>
        </div>
        <Button onClick={() => setOpen(true)}>
          <Plus className="mr-2 h-4 w-4" /> 매수 기록 추가
        </Button>
      </header>

      {isLoading && (
        <div className="flex items-center justify-center py-12">
          <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
        </div>
      )}

      {isError && (
        <div className="rounded-lg border border-destructive/40 bg-destructive/10 p-4 text-sm text-destructive">
          포트폴리오를 불러오지 못했습니다.
        </div>
      )}

      {data?.success && data.data && <PortfolioTable items={data.data} />}

      <AddPositionModal open={open} onOpenChange={setOpen} />
    </div>
  );
}
