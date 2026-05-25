'use client';

import type { FC } from 'react';
import { cn } from '@/lib/utils';
import type { ChartPeriod } from '@/entities/stock';
import { PERIOD_MAP } from '@/entities/stock';

const PERIODS: ChartPeriod[] = ['1D', '5D', '1M', '6M', 'YTD', '1Y'];

interface PeriodSelectorProps {
  selected: ChartPeriod;
  onChange: (period: ChartPeriod) => void;
}

/**
 * 차트 기간 선택 버튼 그룹
 */
export const PeriodSelector: FC<PeriodSelectorProps> = ({ selected, onChange }) => {
  return (
    <div className="flex gap-0.5 rounded-lg bg-muted p-0.5 sm:gap-1 sm:p-1">
      {PERIODS.map((period) => (
        <button
          key={period}
          onClick={() => onChange(period)}
          className={cn(
            'rounded-md px-2 py-1 text-[11px] font-medium transition-colors sm:px-3 sm:py-1.5 sm:text-xs',
            selected === period
              ? 'bg-background text-foreground shadow-sm ring-1 ring-foreground/10'
              : 'text-muted-foreground hover:text-foreground active:text-foreground',
          )}
        >
          {PERIOD_MAP[period].label}
        </button>
      ))}
    </div>
  );
};
