'use client';

import { Button } from '@/components/ui/button';
import { AlertTriangle } from 'lucide-react';

export default function Error({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  return (
    <div className="flex flex-col items-center justify-center gap-6 py-20">
      <AlertTriangle className="h-16 w-16 text-destructive" />
      <div className="text-center">
        <h2 className="text-xl font-bold">오류가 발생했습니다</h2>
        <p className="mt-2 text-sm text-muted-foreground">
          {error.message || '알 수 없는 오류가 발생했습니다.'}
        </p>
      </div>
      <Button onClick={reset} variant="outline">
        다시 시도
      </Button>
    </div>
  );
}
