import { Skeleton } from '@/components/ui/skeleton';

/**
 * 종목 상세 페이지 로딩 스켈레톤 (/stocks/{code})
 */
export default function StockDetailLoading() {
  return (
    <div className="mx-auto max-w-4xl space-y-6 px-4 py-8">
      <Skeleton className="h-4 w-24" />
      <Skeleton className="h-32 w-full rounded-xl" />
      <Skeleton className="h-[400px] w-full rounded-xl" />
      <div className="space-y-3">
        {Array.from({ length: 4 }).map((_, idx) => (
          <Skeleton key={idx} className="h-24 w-full" />
        ))}
      </div>
    </div>
  );
}
