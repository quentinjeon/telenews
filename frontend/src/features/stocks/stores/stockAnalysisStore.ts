'use client';

import { create } from 'zustand';
import { devtools, persist } from 'zustand/middleware';
import type { ChartPeriod } from '@/entities/stock';

/**
 * 종목 분석 스토어
 * - 선택된 종목, 관심종목, 차트 기간, 선택된 날짜 관리
 */
interface StockAnalysisState {
  /** 현재 선택된 종목 코드 */
  selectedStockCode: string | null;
  /** 관심 종목 코드 목록 (최대 10개) */
  favoriteStocks: string[];
  /** 차트 기간 */
  chartPeriod: ChartPeriod;
  /** 선택된 날짜 (캔들 클릭 시) */
  selectedDate: string | null;

  setSelectedStockCode: (code: string | null) => void;
  addFavoriteStock: (code: string) => void;
  removeFavoriteStock: (code: string) => void;
  setChartPeriod: (period: ChartPeriod) => void;
  setSelectedDate: (date: string | null) => void;
  reset: () => void;
}

export const useStockAnalysisStore = create<StockAnalysisState>()(
  devtools(
    persist(
      (set, get) => ({
        selectedStockCode: '005930',
        favoriteStocks: ['005930', '000660'],
        chartPeriod: '1M',
        selectedDate: null,

        setSelectedStockCode: (code) => set({ selectedStockCode: code, selectedDate: null }),

        addFavoriteStock: (code) => {
          const { favoriteStocks } = get();
          if (favoriteStocks.includes(code)) return;
          if (favoriteStocks.length >= 10) return; // 최대 10개
          set({ favoriteStocks: [...favoriteStocks, code] });
        },

        removeFavoriteStock: (code) => {
          const { favoriteStocks } = get();
          set({ favoriteStocks: favoriteStocks.filter((c) => c !== code) });
        },

        setChartPeriod: (period) => set({ chartPeriod: period }),
        setSelectedDate: (date) => set({ selectedDate: date }),

        reset: () =>
          set({
            selectedStockCode: null,
            chartPeriod: '1M',
            selectedDate: null,
          }),
      }),
      { name: 'stock-analysis' },
    ),
    { name: 'stock-analysis' },
  ),
);
