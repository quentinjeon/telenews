'use client';

import { use } from 'react';
import { StockTimeline } from '@/features/stocks/components/StockTimeline';

/**
 * 종목 상세 페이지 (타임라인)
 * - /stocks/{code}
 */
export default function StockDetailPage({
  params,
}: {
  params: Promise<{ code: string }>;
}) {
  const { code } = use(params);

  return (
    <div className="mx-auto max-w-3xl px-4 py-8">
      <StockTimeline code={code} />
    </div>
  );
}
