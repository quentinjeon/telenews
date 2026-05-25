'use client';

import { useEffect, useRef } from 'react';
import { useArticleFilterStore } from '../stores/articleFilterStore';
import {
  ALL_CATEGORIES,
  CATEGORY_MAP,
  type ArticleCategory,
} from '@/entities/article';
import { cn } from '@/lib/utils';

/**
 * 카테고리 칩 가로 스크롤 row.
 *
 * 디자인: brand canon v2 `ui_kits/mobile/home/MobileHome.jsx` (CategoryPillRow).
 * - 활성 칩이 화면 가운데로 자동 스크롤
 * - 좌우 edge fade gradient
 * - 활성: `bg-foreground text-background border-foreground`
 * - 비활성: `bg-card text-foreground border-border`
 *
 * 모바일/데스크톱 동일 컴포넌트 — 모바일 우선 디자인이지만 데스크톱에서도 동일 패턴 작동.
 */
export const ArticleCategoryTabs = () => {
  const { category, setCategory } = useArticleFilterStore();
  const scrollerRef = useRef<HTMLDivElement>(null);
  const activeRef = useRef<HTMLButtonElement>(null);

  // 활성 칩을 가운데로 자동 스크롤 (모바일 우선 UX)
  useEffect(() => {
    const scroller = scrollerRef.current;
    const active = activeRef.current;
    if (!scroller || !active) return;
    const target =
      active.offsetLeft - scroller.clientWidth / 2 + active.clientWidth / 2;
    scroller.scrollTo({ left: Math.max(0, target), behavior: 'smooth' });
  }, [category]);

  const tabs = [
    { id: null as ArticleCategory | null, label: '전체', emoji: null },
    ...ALL_CATEGORIES.map((cat) => ({
      id: cat,
      label: CATEGORY_MAP[cat].label,
      emoji: CATEGORY_MAP[cat].emoji,
    })),
  ];

  return (
    <div className="relative">
      <div
        ref={scrollerRef}
        className="scrollbar-none -mx-3 flex gap-1.5 overflow-x-auto px-3 py-1 sm:mx-0 sm:px-0"
      >
        {tabs.map((tab) => {
          const active = category === tab.id;
          return (
            <button
              key={tab.id ?? 'all'}
              ref={active ? activeRef : null}
              type="button"
              onClick={() => setCategory(tab.id)}
              className={cn(
                'inline-flex h-8 shrink-0 items-center gap-1 whitespace-nowrap rounded-full border px-3 text-xs font-medium transition active:translate-y-px',
                active
                  ? 'border-foreground bg-foreground text-background'
                  : 'border-border bg-card text-foreground active:bg-muted',
              )}
            >
              {tab.emoji && <span aria-hidden="true">{tab.emoji}</span>}
              {tab.label}
            </button>
          );
        })}
      </div>
      {/* edge fade — 모바일에서 더 효과적, 데스크톱에서도 자연스러움 */}
      <div className="pointer-events-none absolute left-0 top-0 h-full w-3 bg-gradient-to-r from-background to-transparent" />
      <div className="pointer-events-none absolute right-0 top-0 h-full w-6 bg-gradient-to-l from-background to-transparent" />
    </div>
  );
};
