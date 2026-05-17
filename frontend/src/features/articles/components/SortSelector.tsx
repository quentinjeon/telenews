'use client';

import { Clock, Flame, Star, TrendingUp } from 'lucide-react';
import { cn } from '@/lib/utils';
import type { ArticleSortOption } from '@/entities/article';

interface SortSelectorProps {
  value: ArticleSortOption;
  onChange: (sort: ArticleSortOption) => void;
  className?: string;
}

const SORT_ICONS: Record<ArticleSortOption, React.ReactNode> = {
  latest: <Clock className="h-3.5 w-3.5" />,
  ranked: <Star className="h-3.5 w-3.5" />,
  popular: <Flame className="h-3.5 w-3.5" />,
  important: <TrendingUp className="h-3.5 w-3.5" />,
};

const SORT_LABELS: Record<ArticleSortOption, string> = {
  latest: '최신순',
  ranked: '추천순',
  popular: '인기순',
  important: '중요도순',
};

const SORT_OPTIONS: ArticleSortOption[] = ['latest', 'ranked', 'popular', 'important'];

export const SortSelector = ({ value, onChange, className }: SortSelectorProps) => {
  return (
    <div className={cn('flex items-center gap-1 rounded-lg bg-muted p-1', className)}>
      {SORT_OPTIONS.map((option) => (
        <button
          key={option}
          onClick={() => onChange(option)}
          className={cn(
            'flex items-center gap-1.5 rounded-md px-2.5 py-1.5 text-xs font-medium transition-all',
            value === option
              ? 'bg-background text-foreground shadow-sm'
              : 'text-muted-foreground hover:text-foreground',
          )}
        >
          {SORT_ICONS[option]}
          {SORT_LABELS[option]}
        </button>
      ))}
    </div>
  );
};
