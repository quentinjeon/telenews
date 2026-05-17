'use client';

import { useState } from 'react';
import Image from 'next/image';
import { Card, CardContent, CardHeader } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import {
  CheckCircle,
  XCircle,
  Pause,
  Eye,
  ExternalLink,
  Building2,
  ImageOff,
} from 'lucide-react';
import type { AdminArticle } from '@/entities/article';
import {
  STATUS_MAP,
  CATEGORY_MAP,
  SOURCE_TYPE_MAP,
  CONTENT_TYPE_MAP,
  FALLBACK_CATEGORY_INFO,
  FALLBACK_SOURCE_TYPE_INFO,
  FALLBACK_CONTENT_TYPE_INFO,
} from '@/entities/article';
import type { ArticleCategory, SourceType, ContentType } from '@/entities/article';
import { timeAgo } from '@/shared/lib/dateUtils';

interface CurationArticleCardProps {
  article: AdminArticle;
  /** 소스(채널) 이름 — CurationQueue에서 매핑하여 전달 */
  channelName?: string;
  onStartReview: (id: number) => void;
  onPublish: (id: number) => void;
  onReject: (id: number) => void;
  onHold: (id: number) => void;
  isSelected?: boolean;
  onSelect?: (id: number) => void;
}

export function CurationArticleCard({
  article,
  channelName,
  onStartReview,
  onPublish,
  onReject,
  onHold,
  isSelected,
  onSelect,
}: CurationArticleCardProps) {
  const [imgError, setImgError] = useState(false);

  const statusInfo = STATUS_MAP[article.status] ?? STATUS_MAP.DRAFT;
  const categoryInfo = CATEGORY_MAP[article.category as ArticleCategory] ?? FALLBACK_CATEGORY_INFO;
  const sourceInfo = SOURCE_TYPE_MAP[article.sourceType as SourceType] ?? FALLBACK_SOURCE_TYPE_INFO;
  const contentTypeInfo = CONTENT_TYPE_MAP[article.contentType as ContentType] ?? FALLBACK_CONTENT_TYPE_INFO;

  // DRAFT 포함: 모든 대기 상태에서 다음 단계로 전환 가능
  const canStartReview =
    article.status === 'DRAFT' ||
    article.status === 'SUMMARIZED' ||
    article.status === 'REVIEW_PENDING' ||
    article.status === 'ON_HOLD';
  const canPublish =
    article.status === 'DRAFT' ||
    article.status === 'SUMMARIZED' ||
    article.status === 'IN_REVIEW' ||
    article.status === 'ON_HOLD';
  const canReject =
    article.status === 'DRAFT' ||
    article.status === 'SUMMARIZED' ||
    article.status === 'IN_REVIEW' ||
    article.status === 'REVIEW_PENDING';
  const canHold =
    article.status === 'DRAFT' ||
    article.status === 'SUMMARIZED' ||
    article.status === 'IN_REVIEW' ||
    article.status === 'REVIEW_PENDING';

  const hasThumbnail = article.thumbnailUrl && !imgError;

  return (
    <Card
      className={`transition-all hover:shadow-md ${
        isSelected ? 'ring-2 ring-primary' : ''
      }`}
    >
      <CardHeader className="pb-3">
        <div className="flex items-start justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            {/* 상태 배지 */}
            <Badge
              variant="secondary"
              className={`${statusInfo.bgColor} ${statusInfo.color} border-0`}
            >
              {statusInfo.label}
            </Badge>
            {/* 콘텐츠 유형 배지 */}
            {contentTypeInfo && (
              <Badge
                variant="secondary"
                className={`${contentTypeInfo.bgColor} ${contentTypeInfo.color} border-0`}
              >
                {contentTypeInfo.emoji} {contentTypeInfo.label}
              </Badge>
            )}
            {/* 소스명 (채널/언론사) */}
            {channelName && (
              <Badge variant="outline" className="gap-1 text-xs font-medium">
                <Building2 className="h-3 w-3" />
                {channelName}
              </Badge>
            )}
            {/* 소스 타입 */}
            {sourceInfo && (
              <Badge variant="outline" className="text-xs">
                {sourceInfo.emoji} {sourceInfo.label}
              </Badge>
            )}
            {/* 카테고리 */}
            {categoryInfo && (
              <Badge variant="outline" className="text-xs">
                {categoryInfo.emoji} {categoryInfo.label}
              </Badge>
            )}
            {/* 중요도 */}
            {article.importanceScore >= 0.7 && (
              <Badge variant="destructive" className="text-xs">
                중요
              </Badge>
            )}
          </div>
          {/* 선택 체크박스 */}
          {onSelect && (
            <input
              type="checkbox"
              checked={isSelected}
              onChange={() => onSelect(article.id)}
              className="mt-1 h-4 w-4 rounded border-gray-300"
            />
          )}
        </div>
      </CardHeader>
      <CardContent className="space-y-3">
        {/* 썸네일 + 제목/요약 영역 */}
        <div className="flex gap-3">
          {/* 썸네일 이미지 */}
          <div className="relative h-20 w-20 shrink-0 overflow-hidden rounded-md bg-muted">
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
              <div className="flex h-full w-full items-center justify-center text-muted-foreground">
                <ImageOff className="h-6 w-6" />
              </div>
            )}
          </div>
          {/* 제목 + 요약 */}
          <div className="min-w-0 flex-1">
            <h3 className="line-clamp-2 text-base font-semibold leading-tight">
              {article.title || '(제목 없음)'}
            </h3>
            {article.summary && (
              <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">
                {article.summary}
              </p>
            )}
          </div>
        </div>

        {/* 키워드 */}
        {article.keywords.length > 0 && (
          <div className="flex flex-wrap gap-1">
            {article.keywords.slice(0, 5).map((keyword) => (
              <span
                key={keyword}
                className="inline-flex items-center rounded-full bg-muted px-2 py-0.5 text-xs"
              >
                #{keyword}
              </span>
            ))}
          </div>
        )}

        {/* 메타 정보 */}
        <div className="flex flex-wrap items-center gap-3 text-xs text-muted-foreground">
          <span>수집: {timeAgo(article.createdAt)}</span>
          {article.author && <span>작성자: {article.author}</span>}
          {article.reviewedBy && (
            <span>검토자: {article.reviewedBy}</span>
          )}
          {article.originalUrl && (
            <a
              href={article.originalUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-0.5 text-primary hover:underline"
            >
              원본 <ExternalLink className="h-3 w-3" />
            </a>
          )}
        </div>

        {/* 편집자 노트 */}
        {article.editorNote && (
          <div className="rounded-md border border-amber-200 bg-amber-50 p-2 text-xs text-amber-800 dark:border-amber-800 dark:bg-amber-950 dark:text-amber-300">
            <strong>노트:</strong> {article.editorNote}
          </div>
        )}

        {/* 반려 사유 */}
        {article.rejectReason && (
          <div className="rounded-md border border-red-200 bg-red-50 p-2 text-xs text-red-800 dark:border-red-800 dark:bg-red-950 dark:text-red-300">
            <strong>반려 사유:</strong> {article.rejectReason}
          </div>
        )}

        {/* 액션 버튼 */}
        <div className="flex flex-wrap gap-2 pt-1">
          {canStartReview && (
            <Button
              size="sm"
              variant="outline"
              onClick={() => onStartReview(article.id)}
              className="gap-1"
            >
              <Eye className="h-3.5 w-3.5" />
              검토 시작
            </Button>
          )}
          {canPublish && (
            <Button
              size="sm"
              onClick={() => onPublish(article.id)}
              className="gap-1 bg-green-600 text-white hover:bg-green-700"
            >
              <CheckCircle className="h-3.5 w-3.5" />
              발행
            </Button>
          )}
          {canReject && (
            <Button
              size="sm"
              variant="outline"
              onClick={() => onReject(article.id)}
              className="gap-1 text-red-600 hover:bg-red-50 hover:text-red-700"
            >
              <XCircle className="h-3.5 w-3.5" />
              반려
            </Button>
          )}
          {canHold && (
            <Button
              size="sm"
              variant="outline"
              onClick={() => onHold(article.id)}
              className="gap-1 text-orange-600 hover:bg-orange-50 hover:text-orange-700"
            >
              <Pause className="h-3.5 w-3.5" />
              보류
            </Button>
          )}
        </div>
      </CardContent>
    </Card>
  );
}
