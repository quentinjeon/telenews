'use client';

import type { FC } from 'react';
import { cn } from '@/lib/utils';
import type { StockDateArticle } from '@/entities/stock';
import {
  FileText,
  AlertTriangle,
  BarChart3,
  ExternalLink,
} from 'lucide-react';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';

interface SidebarNewsCardProps {
  article: StockDateArticle;
}

/** 콘텐츠 유형별 아이콘 + 색상 */
const CONTENT_ICON: Record<string, { icon: typeof FileText; color: string }> = {
  NEWS: { icon: FileText, color: 'text-blue-500' },
  DISCLOSURE: { icon: AlertTriangle, color: 'text-amber-500' },
  RESEARCH: { icon: BarChart3, color: 'text-purple-500' },
};

/**
 * byul.ai 스타일 사이드바 뉴스 카드
 * - 제목 (볼드, 2줄)
 * - 소스 아이콘 + 소스명 + 시간
 * - 미니멀 디자인
 */
export const SidebarNewsCard: FC<SidebarNewsCardProps> = ({ article }) => {
  const typeConfig = CONTENT_ICON[article.contentType] ?? CONTENT_ICON.NEWS;
  const TypeIcon = typeConfig.icon;

  const publishedDate = article.publishedAt
    ? formatDistanceToNow(new Date(article.publishedAt), { addSuffix: true, locale: ko })
    : '';

  const handleClick = () => {
    if (article.originalUrl) {
      window.open(article.originalUrl, '_blank', 'noopener,noreferrer');
    }
  };

  return (
    <article
      onClick={handleClick}
      className={cn(
        'group rounded-lg border bg-card p-4 transition-all',
        article.originalUrl && 'cursor-pointer hover:border-primary/30 hover:shadow-md',
      )}
    >
      {/* 제목 */}
      <h3 className="text-sm font-semibold leading-snug text-card-foreground line-clamp-2">
        {article.title}
      </h3>

      {/* 소스 정보 */}
      <div className="mt-2.5 flex items-center gap-1.5 text-xs text-muted-foreground">
        <TypeIcon className={cn('h-3.5 w-3.5 shrink-0', typeConfig.color)} />
        <span className="truncate">{article.sourceName}</span>
        <span className="shrink-0">·</span>
        <span className="shrink-0">{publishedDate}</span>
        {article.originalUrl && (
          <ExternalLink className="ml-auto h-3 w-3 shrink-0 opacity-0 transition-opacity group-hover:opacity-100" />
        )}
      </div>

      {/* 공시 중요도 태그 (HIGH일 때만) */}
      {article.disclosureDetail?.impactLevel === 'HIGH' && (
        <div className="mt-2 flex items-center gap-1">
          <span className="rounded bg-red-100 px-1.5 py-0.5 text-[10px] font-semibold text-red-700">
            중요 공시
          </span>
          {article.disclosureDetail.disclosureType && (
            <span className="text-[10px] text-muted-foreground">
              {article.disclosureDetail.disclosureType}
            </span>
          )}
        </div>
      )}

      {/* 리서치 목표가 (있을 때만) */}
      {article.researchDetail?.targetPrice != null && (
        <div className="mt-2 flex items-center gap-2 text-[10px]">
          <span className="rounded bg-purple-100 px-1.5 py-0.5 font-semibold text-purple-700">
            목표가 {article.researchDetail.targetPrice.toLocaleString()}원
          </span>
          {article.researchDetail.investmentOpinion && (
            <span className={cn(
              'font-semibold',
              article.researchDetail.investmentOpinion === 'BUY' ? 'text-red-600' :
              article.researchDetail.investmentOpinion === 'SELL' ? 'text-blue-600' :
              'text-gray-600',
            )}>
              {article.researchDetail.investmentOpinion}
            </span>
          )}
        </div>
      )}
    </article>
  );
};
