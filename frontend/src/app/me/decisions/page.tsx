'use client';

import { useState } from 'react';
import { Loader2, Plus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { DecisionHistoryTable } from '@/features/decisions/components/DecisionHistoryTable';
import { RecordDecisionModal } from '@/features/decisions/components/RecordDecisionModal';
import { useDecisions } from '@/features/decisions/hooks/useDecisions';

export default function DecisionsPage() {
  const [open, setOpen] = useState(false);
  const { data, isLoading, isError } = useDecisions();

  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">의사결정 이력</h1>
          <p className="text-sm text-muted-foreground">
            매수/매도/보류 결정과 결과 손익을 추적합니다. 결과는 평일 18시에 자동으로 평가됩니다.
          </p>
        </div>
        <Button onClick={() => setOpen(true)}>
          <Plus className="mr-2 h-4 w-4" /> 의사결정 기록
        </Button>
      </header>

      {isLoading && (
        <div className="flex items-center justify-center py-12">
          <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
        </div>
      )}

      {isError && (
        <div className="rounded-lg border border-destructive/40 bg-destructive/10 p-4 text-sm text-destructive">
          의사결정 이력을 불러오지 못했습니다.
        </div>
      )}

      {data?.success && data.data && <DecisionHistoryTable items={data.data} />}

      <RecordDecisionModal open={open} onOpenChange={setOpen} />
    </div>
  );
}
