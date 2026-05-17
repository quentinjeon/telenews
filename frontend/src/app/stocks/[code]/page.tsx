import { StockOverview } from '@/features/stocks/components/StockOverview';

interface StockDetailPageProps {
  params: Promise<{ code: string }>;
}

/**
 * 종목 상세 페이지 (/stocks/{code})
 * - 단일 종목 영구 링크용 (분석 페이지 /analysis 와 차별화)
 * - 헤더 + 캔들 차트 + 최근 AI 시그널 + 날짜별 그룹화 타임라인
 */
export default async function StockDetailPage({ params }: StockDetailPageProps) {
  const { code } = await params;

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <StockOverview code={code} />
    </div>
  );
}
