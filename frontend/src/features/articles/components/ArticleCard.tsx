'use client';

import { useState } from 'react';
import type { Article } from '@/entities/article';
import {
  CATEGORY_MAP,
  CATEGORY_GRADIENT_MAP,
  SENTIMENT_MAP,
  CONTENT_TYPE_MAP,
  FALLBACK_CATEGORY_INFO,
  FALLBACK_CATEGORY_GRADIENT,
  FALLBACK_SENTIMENT_INFO,
  FALLBACK_CONTENT_TYPE_INFO,
} from '@/entities/article';
import {
  DISCLOSURE_SENTIMENT_DIRECTION_COLOR,
  DISCLOSURE_SENTIMENT_DIRECTION_LABEL,
  DISCLOSURE_SENTIMENT_LEVEL_LABEL,
} from '@/entities/cluster';
import { Card, CardContent, CardFooter } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { timeAgo } from '@/shared/lib/dateUtils';
import { cn } from '@/lib/utils';
import { TrendingUp, TrendingDown, Minus, Clock, Eye, Zap, ExternalLink } from 'lucide-react';
import Image from 'next/image';
import Link from 'next/link';

interface ArticleCardProps {
  article: Article;
}

export const ArticleCard = ({ article }: ArticleCardProps) => {
  const categoryInfo = CATEGORY_MAP[article.category] ?? FALLBACK_CATEGORY_INFO;
  const sentimentInfo = SENTIMENT_MAP[article.sentiment] ?? FALLBACK_SENTIMENT_INFO;
  const contentTypeInfo = CONTENT_TYPE_MAP[article.contentType] ?? FALLBACK_CONTENT_TYPE_INFO;
  const gradient = CATEGORY_GRADIENT_MAP[article.category] ?? FALLBACK_CATEGORY_GRADIENT;
  const [imgError, setImgError] = useState(false);

  // HEADLINE_ONLY: 상세 페이지 진입 금지, 클릭 시 원문 새 탭
  // BLOCKED: 노출되지 않아야 하지만, 혹시 노출되면 외부 링크만
  const tier = article.sourceLicenseTier ?? 'STANDARD';
  const externalOnly = (tier === 'HEADLINE_ONLY' || tier === 'BLOCKED') && !!article.originalUrl;
  const hasThumbnail = article.thumbnailUrl && !imgError && !externalOnly;

  const cardContent = (
    <Card className="group cursor-pointer overflow-hidden transition-all hover:shadow-md hover:-translate-y-0.5">
        {/* 썸네일 이미지 영역 */}
        <div className="relative h-48 w-full overflow-hidden">
          {hasThumbnail ? (
            <Image
              src={article.thumbnailUrl!}
              alt={article.title || '뉴스 썸네일'}
              fill
              className="object-cover transition-transform duration-300 group-hover:scale-105"
              sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 33vw"
              onError={() => setImgError(true)}
              unoptimized
              referrerPolicy="origin"
            />
          ) : (
            <div
              className={cn(
                'flex h-full w-full items-center justify-center bg-gradient-to-br',
                gradient,
              )}
            >
              <span className="text-4xl opacity-60">{categoryInfo.emoji}</span>
            </div>
          )}
        </div>

        <CardContent className="p-4">
          {/* 상단: 콘텐츠 유형 + 카테고리 + 감성 + 중요도 */}
          <div className="mb-2 flex items-center gap-2 flex-wrap">
            {contentTypeInfo && article.contentType !== 'NEWS' && (
              <Badge
                variant="outline"
                className={cn('text-xs', contentTypeInfo.color, contentTypeInfo.bgColor)}
              >
                {contentTypeInfo.emoji} {contentTypeInfo.label}
              </Badge>
            )}
            <Badge variant="secondary" className="text-xs">
              {categoryInfo.emoji} {categoryInfo.label}
            </Badge>
            <Badge
              variant="outline"
              className={cn('text-xs', sentimentInfo.color)}
            >
              {sentimentInfo.label}
            </Badge>
            {/* 공시 자체의 호재/악재 + 강도 배지 (DISCLOSURE 전용) */}
            {article.contentType === 'DISCLOSURE' &&
              article.disclosureDetail?.impactDirection &&
              article.disclosureDetail?.impactLevel && (
                <DisclosureImpactBadge
                  direction={article.disclosureDetail.impactDirection}
                  level={article.disclosureDetail.impactLevel}
                  disclosureType={article.disclosureDetail.disclosureType}
                />
              )}
            {article.importanceScore >= 0.7 && (
              <Badge variant="destructive" className="text-xs">
                <TrendingUp className="mr-1 h-3 w-3" />
                중요
              </Badge>
            )}
          </div>

          {/* 제목 */}
          <h3 className="mb-1.5 line-clamp-2 text-base font-bold leading-snug text-card-foreground group-hover:text-primary transition-colors">
            {article.title}
          </h3>

          {/* 요약 — HEADLINE_ONLY는 본문 노출 안 함 */}
          {!externalOnly && (
            <p className="line-clamp-2 text-sm leading-relaxed text-muted-foreground">
              {article.summary}
            </p>
          )}

          {/* 출처 + 원문 보기 (AI_RESTRICTED / HEADLINE_ONLY 강조) */}
          {article.sourceName && (tier === 'AI_RESTRICTED' || externalOnly) && (
            <p className="mt-2 flex items-center gap-1 text-xs text-muted-foreground">
              <span>출처: {article.sourceName}</span>
              {article.originalUrl && (
                <>
                  <span>·</span>
                  <span className="inline-flex items-center gap-0.5 font-medium text-primary">
                    원문 보기 <ExternalLink className="h-3 w-3" />
                  </span>
                </>
              )}
            </p>
          )}

          {/* 키워드 태그 */}
          {article.keywords.length > 0 && (
            <div className="mt-2 flex flex-wrap gap-1">
              {article.keywords.slice(0, 4).map((kw) => (
                <span
                  key={kw}
                  className="rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground"
                >
                  #{kw}
                </span>
              ))}
            </div>
          )}
        </CardContent>

        <CardFooter className="flex items-center justify-between px-4 pb-3 pt-0 text-xs text-muted-foreground">
          <div className="flex items-center gap-2">
            <div className="flex items-center gap-1">
              <Clock className="h-3 w-3" />
              <time dateTime={article.publishedAt ?? undefined}>
                {timeAgo(article.publishedAt)}
              </time>
            </div>
            {article.publishedBy === 'AUTO' && (
              <span className="flex items-center gap-0.5 text-blue-500">
                <Zap className="h-3 w-3" />
                자동
              </span>
            )}
          </div>
          <div className="flex items-center gap-2">
            {article.viewCount > 0 && (
              <span className="flex items-center gap-0.5">
                <Eye className="h-3 w-3" />
                {article.viewCount.toLocaleString()}
              </span>
            )}
            <span className="font-medium">
              중요도 {Math.round(article.importanceScore * 100)}%
            </span>
          </div>
        </CardFooter>
      </Card>
  );

  if (externalOnly) {
    return (
      <a
        href={article.originalUrl ?? '#'}
        target="_blank"
        rel="noopener noreferrer"
        referrerPolicy="origin"
      >
        {cardContent}
      </a>
    );
  }
  return <Link href={`/articles/${article.id}`}>{cardContent}</Link>;
};

/**
 * 공시 자체의 호재/악재/중립 + 강도 배지.
 *
 * 트렌딩 클러스터 카드(`TrendingClusterCard.DisclosureSentimentBadge`)와 동일한 시각 언어를 사용 —
 * 사용자가 단일 기사 카드와 묶음 클러스터 카드를 같은 색/형식으로 인지할 수 있도록.
 *
 * 데이터 소스:
 *   - DisclosureDetail.impactLevel  (HIGH/MEDIUM/LOW) — DisclosureTypeWeights 매핑
 *   - DisclosureDetail.impactDirection (UP/DOWN/NEUTRAL)
 *
 * NEWS / RESEARCH 카드는 렌더 안 함 (호출 측에서 contentType 가드).
 */
function DisclosureImpactBadge({
  direction,
  level,
  disclosureType,
}: {
  direction: 'UP' | 'DOWN' | 'NEUTRAL';
  level: 'HIGH' | 'MEDIUM' | 'LOW';
  disclosureType: string | null;
}) {
  const dirLabel = DISCLOSURE_SENTIMENT_DIRECTION_LABEL[direction];
  const lvlLabel = DISCLOSURE_SENTIMENT_LEVEL_LABEL[level];
  const colorClass = DISCLOSURE_SENTIMENT_DIRECTION_COLOR[direction];
  const Icon = direction === 'UP' ? TrendingUp : direction === 'DOWN' ? TrendingDown : Minus;
  const title = disclosureType
    ? `${disclosureType} → ${dirLabel}·${lvlLabel}`
    : `공시 ${dirLabel}·${lvlLabel}`;
  return (
    <span
      title={title}
      className={cn(
        'inline-flex items-center gap-1 rounded-full border px-1.5 py-0.5 text-xs font-semibold',
        colorClass,
      )}
    >
      <Icon className="h-3 w-3" aria-hidden />
      <span>{dirLabel}</span>
      <span className="opacity-70">·{lvlLabel}</span>
    </span>
  );
}
