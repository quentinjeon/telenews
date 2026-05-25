'use client';

import { useState } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { Clock, Zap, TrendingUp } from 'lucide-react';
import type { Article } from '@/entities/article';
import {
  CATEGORY_MAP,
  CATEGORY_GRADIENT_MAP,
  CONTENT_TYPE_MAP,
  SENTIMENT_MAP,
  FALLBACK_CATEGORY_INFO,
  FALLBACK_CATEGORY_GRADIENT,
  FALLBACK_CONTENT_TYPE_INFO,
  FALLBACK_SENTIMENT_INFO,
} from '@/entities/article';
import { Badge } from '@/components/ui/badge';
import { timeAgo } from '@/shared/lib/dateUtils';
import { cn } from '@/lib/utils';

interface MobileArticleRowProps {
  article: Article;
}

/**
 * 모바일 전용 기사 row.
 *
 * 디자인: brand canon v2 `ui_kits/mobile/home/MobileHome.jsx` (MobileArticleRow).
 * - 좌측 80×80 썸네일 (없으면 카테고리 gradient + emoji)
 * - 우측 메타 chip + 제목 line-clamp-2 + 시각·자동·중요도
 * - 카드 = ring-1 ring-foreground/10 (브랜드 시그니처)
 * - active:translate-y-px (브랜드의 유일한 tactile cue)
 *
 * 사용처: ArticleList 에서 md 미만일 때 (`md:hidden`).
 * 데스크톱(md+)은 기존 ArticleCard 가 grid 로 표시.
 */
export const MobileArticleRow = ({ article }: MobileArticleRowProps) => {
  const categoryInfo = CATEGORY_MAP[article.category] ?? FALLBACK_CATEGORY_INFO;
  const sentimentInfo =
    SENTIMENT_MAP[article.sentiment] ?? FALLBACK_SENTIMENT_INFO;
  const contentTypeInfo =
    CONTENT_TYPE_MAP[article.contentType] ?? FALLBACK_CONTENT_TYPE_INFO;
  const gradient =
    CATEGORY_GRADIENT_MAP[article.category] ?? FALLBACK_CATEGORY_GRADIENT;
  const [imgError, setImgError] = useState(false);
  const hasThumbnail = article.thumbnailUrl && !imgError;

  return (
    <Link
      href={`/articles/${article.id}`}
      className="group flex w-full gap-3 rounded-xl bg-card p-2.5 text-left ring-1 ring-foreground/10 transition-all active:translate-y-px active:shadow-sm"
    >
      {/* 썸네일 영역 (80×80) */}
      <div
        className={cn(
          'relative grid h-20 w-20 shrink-0 place-items-center overflow-hidden rounded-lg',
          !hasThumbnail && 'bg-gradient-to-br',
          !hasThumbnail && gradient,
        )}
      >
        {hasThumbnail ? (
          <Image
            src={article.thumbnailUrl!}
            alt={article.title || '뉴스 썸네일'}
            fill
            className="object-cover"
            sizes="80px"
            onError={() => setImgError(true)}
            unoptimized
          />
        ) : (
          <span className="text-2xl opacity-70">{categoryInfo.emoji}</span>
        )}
      </div>

      {/* 텍스트 영역 */}
      <div className="min-w-0 flex-1">
        {/* chip 행 */}
        <div className="flex flex-wrap items-center gap-1">
          {article.contentType !== 'NEWS' && (
            <Badge
              variant="outline"
              className={cn('text-[10px]', contentTypeInfo.color, contentTypeInfo.bgColor)}
            >
              {contentTypeInfo.emoji} {contentTypeInfo.label}
            </Badge>
          )}
          <Badge variant="secondary" className="text-[10px]">
            {categoryInfo.emoji} {categoryInfo.label}
          </Badge>
          <Badge
            variant="outline"
            className={cn('text-[10px]', sentimentInfo.color)}
          >
            {sentimentInfo.label}
          </Badge>
          {article.importanceScore >= 0.85 && (
            <Badge variant="destructive" className="text-[10px]">
              <TrendingUp className="mr-0.5 h-2.5 w-2.5" />
              중요
            </Badge>
          )}
        </div>

        {/* 제목 */}
        <h3 className="mt-1 line-clamp-2 text-[14px] font-semibold leading-snug text-card-foreground group-active:text-primary">
          {article.title}
        </h3>

        {/* 메타 행 */}
        <div className="mt-1.5 flex items-center gap-2 text-[11px] text-muted-foreground">
          <span className="inline-flex items-center gap-0.5">
            <Clock className="h-2.5 w-2.5" />
            <time dateTime={article.publishedAt ?? undefined}>
              {timeAgo(article.publishedAt)}
            </time>
          </span>
          {article.publishedBy === 'AUTO' && (
            <span className="inline-flex items-center gap-0.5 text-blue-500">
              <Zap className="h-2.5 w-2.5" />
              자동
            </span>
          )}
          <span className="ml-auto inline-flex items-center gap-0.5 tabular-nums">
            중요도 {Math.round(article.importanceScore * 100)}%
          </span>
        </div>
      </div>
    </Link>
  );
};
