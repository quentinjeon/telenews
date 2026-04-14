'use client';

import { useArticleFilterStore } from '../stores/articleFilterStore';
import { ALL_CONTENT_TYPES, CONTENT_TYPE_MAP, type ContentType } from '@/entities/article';
import { cn } from '@/lib/utils';

/**
 * 콘텐츠 유형 2차 필터 (뉴스 | 공시 | 리서치)
 * - 카테고리 탭(1차) 아래에 배치
 * - 선택하지 않으면 전체(ALL) 표시
 */
export const ContentTypeFilter = () => {
  const { contentType, setContentType } = useArticleFilterStore();

  return (
    <div className="flex items-center gap-2">
      <span className="text-xs font-medium text-muted-foreground mr-1">유형</span>
      <button
        onClick={() => setContentType(null)}
        className={cn(
          'rounded-full border px-3 py-1 text-xs font-medium transition-colors',
          contentType === null
            ? 'border-primary bg-primary text-primary-foreground'
            : 'border-border bg-background text-muted-foreground hover:bg-accent hover:text-accent-foreground',
        )}
      >
        전체
      </button>
      {ALL_CONTENT_TYPES.map((ct) => {
        const info = CONTENT_TYPE_MAP[ct];
        const isActive = contentType === ct;
        return (
          <button
            key={ct}
            onClick={() => setContentType(isActive ? null : ct)}
            className={cn(
              'rounded-full border px-3 py-1 text-xs font-medium transition-colors',
              isActive
                ? `border-transparent ${info.bgColor} ${info.color}`
                : 'border-border bg-background text-muted-foreground hover:bg-accent hover:text-accent-foreground',
            )}
          >
            {info.emoji} {info.label}
          </button>
        );
      })}
    </div>
  );
};
