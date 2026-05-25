'use client';

import { useArticleFilterStore } from '../stores/articleFilterStore';
import {
  ALL_CONTENT_TYPES,
  CONTENT_TYPE_MAP,
  type ContentType,
} from '@/entities/article';
import { cn } from '@/lib/utils';

/**
 * 콘텐츠 유형 2차 필터 (전체 | 뉴스 | 공시 | 리서치).
 *
 * 모바일: iOS segmented control — brand canon v2 MobileSegmentedControl.
 * 데스크톱: 기존 pill row 유지.
 */
export const ContentTypeFilter = () => {
  const { contentType, setContentType } = useArticleFilterStore();

  const options: Array<{ id: ContentType | null; emoji?: string; label: string }> = [
    { id: null, label: '전체' },
    ...ALL_CONTENT_TYPES.map((ct) => ({
      id: ct,
      emoji: CONTENT_TYPE_MAP[ct].emoji,
      label: CONTENT_TYPE_MAP[ct].label,
    })),
  ];

  return (
    <>
      {/* 모바일: segmented control */}
      <div className="flex h-8 w-full rounded-md border bg-muted/40 p-0.5 md:hidden">
        {options.map((o) => {
          const active = contentType === o.id;
          return (
            <button
              key={o.id ?? 'all'}
              type="button"
              onClick={() => setContentType(o.id)}
              className={cn(
                'inline-flex flex-1 items-center justify-center gap-1 whitespace-nowrap rounded-[6px] px-1 text-xs font-medium transition',
                active
                  ? 'bg-background text-foreground shadow-sm ring-1 ring-foreground/10'
                  : 'text-muted-foreground active:text-foreground',
              )}
            >
              {o.emoji && <span aria-hidden="true">{o.emoji}</span>}
              {o.label}
            </button>
          );
        })}
      </div>

      {/* 데스크톱: pill row */}
      <div className="hidden items-center gap-2 md:flex">
        <span className="mr-1 text-xs font-medium text-muted-foreground">유형</span>
        {options.map((o) => {
          const active = contentType === o.id;
          const info = o.id ? CONTENT_TYPE_MAP[o.id] : null;
          return (
            <button
              key={o.id ?? 'all'}
              type="button"
              onClick={() => setContentType(o.id)}
              className={cn(
                'rounded-full border px-3 py-1 text-xs font-medium transition-colors',
                active && o.id === null
                  ? 'border-primary bg-primary text-primary-foreground'
                  : active && info
                    ? `border-transparent ${info.bgColor} ${info.color}`
                    : 'border-border bg-background text-muted-foreground hover:bg-accent hover:text-accent-foreground',
              )}
            >
              {o.emoji && <>{o.emoji} </>}
              {o.label}
            </button>
          );
        })}
      </div>
    </>
  );
};
