'use client';

import { StockSearch } from '@/features/stocks/components/StockSearch';
import { TrendingUp } from 'lucide-react';

/**
 * 종목 목록 페이지
 * - 종목 검색 + 목록 조회
 */
export default function StocksPage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-8">
      {/* 페이지 헤더 */}
      <div className="mb-6">
        <div className="flex items-center gap-2 mb-2">
          <TrendingUp className="h-6 w-6 text-primary" />
          <h1 className="text-2xl font-bold">종목 탐색</h1>
        </div>
        <p className="text-sm text-muted-foreground">
          종목을 검색하고 관련 뉴스·공시·리서치를 한눈에 확인하세요
        </p>
      </div>

      {/* 종목 검색 + 목록 */}
      <StockSearch />
    </div>
  );
}
