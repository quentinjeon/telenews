'use client';

import type { FC } from 'react';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';
import type { StockDateArticle } from '@/entities/stock';
import {
  ExternalLink,
  FileText,
  TrendingUp,
  TrendingDown,
  Minus,
  AlertTriangle,
  BarChart3,
} from 'lucide-react';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';

interface StockNewsCardProps {
  article: StockDateArticle;
}

/** 콘텐츠 유형별 색상 */
const CONTENT_TYPE_COLORS: Record<string, { bg: string; text: string; icon: typeof FileText }> = {
  NEWS: { bg: 'bg-blue-50', text: 'text-blue-700', icon: FileText },
  DISCLOSURE: { bg: 'bg-amber-50', text: 'text-amber-700', icon: AlertTriangle },
  RESEARCH: { bg: 'bg-purple-50', text: 'text-purple-700', icon: BarChart3 },
};

/** 감성별 아이콘 */
const SENTIMENT_CONFIG: Record<string, { icon: typeof TrendingUp; color: string }> = {
  POSITIVE: { icon: TrendingUp, color: 'text-green-500' },
  NEGATIVE: { icon: TrendingDown, color: 'text-red-500' },
  NEUTRAL: { icon: Minus, color: 'text-gray-400' },
};

/**
 * 종목 관련 뉴스 카드
 * - 콘텐츠 유형 뱃지 + 감성 아이콘 + 중요도 바
 */
export const StockNewsCard: FC<StockNewsCardProps> = ({ article }) => {
  const typeConfig = CONTENT_TYPE_COLORS[article.contentType] ?? CONTENT_TYPE_COLORS.NEWS;
  const sentimentConfig = SENTIMENT_CONFIG[article.sentiment] ?? SENTIMENT_CONFIG.NEUTRAL;
  const TypeIcon = typeConfig.icon;
  const SentimentIcon = sentimentConfig.icon;

  const publishedDate = article.publishedAt
    ? formatDistanceToNow(new Date(article.publishedAt), { addSuffix: true, locale: ko })
    : '';

  return (
    <article className="group rounded-lg border bg-card p-4 transition-all hover:shadow-md">
      <div className="flex items-start gap-3">
        {/* 콘텐츠 유형 아이콘 */}
        <div className={cn('flex h-9 w-9 shrink-0 items-center justify-center rounded-lg', typeConfig.bg)}>
          <TypeIcon className={cn('h-4 w-4', typeConfig.text)} />
        </div>

        {/* 본문 */}
        <div className="min-w-0 flex-1">
          {/* 헤더 */}
          <div className="mb-1 flex items-center gap-2">
            <Badge variant="outline" className={cn('text-[10px]', typeConfig.text, typeConfig.bg)}>
              {article.contentTypeDisplayName}
            </Badge>
            <SentimentIcon className={cn('h-3.5 w-3.5', sentimentConfig.color)} />
            {article.importanceScore >= 0.8 && (
              <Badge variant="destructive" className="text-[10px]">
                HIGH
              </Badge>
            )}
          </div>

          {/* 제목 */}
          <h3 className="mb-1 text-sm font-semibold leading-snug text-card-foreground line-clamp-2">
            {article.title}
          </h3>

          {/* 요약 */}
          <p className="text-xs text-muted-foreground line-clamp-2">{article.summary}</p>

          {/* 공시 상세 */}
          {article.disclosureDetail && (
            <div className="mt-2 flex items-center gap-2 text-[10px]">
              {article.disclosureDetail.disclosureType && (
                <Badge variant="outline" className="text-[10px] bg-amber-50 text-amber-700">
                  {article.disclosureDetail.disclosureType}
                </Badge>
              )}
              {article.disclosureDetail.impactLevel && (
                <span
                  className={cn(
                    'font-medium',
                    article.disclosureDetail.impactLevel === 'HIGH'
                      ? 'text-red-600'
                      : article.disclosureDetail.impactLevel === 'MEDIUM'
                        ? 'text-amber-600'
                        : 'text-gray-500',
                  )}
                >
                  영향: {article.disclosureDetail.impactLevel}
                </span>
              )}
            </div>
          )}

          {/* 리서치 상세 */}
          {article.researchDetail && (
            <div className="mt-2 flex items-center gap-2 text-[10px]">
              {article.researchDetail.securitiesFirm && (
                <Badge variant="outline" className="text-[10px] bg-purple-50 text-purple-700">
                  {article.researchDetail.securitiesFirm}
                </Badge>
              )}
              {article.researchDetail.targetPrice != null && (
                <span className="font-medium text-purple-600">
                  목표가: {article.researchDetail.targetPrice.toLocaleString()}원
                </span>
              )}
              {article.researchDetail.investmentOpinion && (
                <Badge
                  variant="outline"
                  className={cn(
                    'text-[10px]',
                    article.researchDetail.investmentOpinion === 'BUY' || article.researchDetail.investmentOpinion === 'STRONG_BUY'
                      ? 'bg-red-50 text-red-700'
                      : article.researchDetail.investmentOpinion === 'SELL' || article.researchDetail.investmentOpinion === 'UNDERPERFORM'
                        ? 'bg-blue-50 text-blue-700'
                        : 'bg-gray-50 text-gray-700',
                  )}
                >
                  {article.researchDetail.investmentOpinion}
                </Badge>
              )}
            </div>
          )}

          {/* 푸터 */}
          <div className="mt-2 flex items-center justify-between text-[10px] text-muted-foreground">
            <div className="flex items-center gap-2">
              <span>{article.sourceName}</span>
              <span>·</span>
              <span>{publishedDate}</span>
            </div>
            <div className="flex items-center gap-2">
              {/* 중요도 바 */}
              <div className="flex items-center gap-1">
                <div className="h-1.5 w-12 rounded-full bg-muted">
                  <div
                    className={cn(
                      'h-full rounded-full',
                      article.importanceScore >= 0.8
                        ? 'bg-red-500'
                        : article.importanceScore >= 0.5
                          ? 'bg-amber-500'
                          : 'bg-gray-400',
                    )}
                    style={{ width: `${article.importanceScore * 100}%` }}
                  />
                </div>
              </div>
              {/* 외부 링크 */}
              {article.originalUrl && (
                <a
                  href={article.originalUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="opacity-0 transition-opacity group-hover:opacity-100"
                >
                  <ExternalLink className="h-3 w-3" />
                </a>
              )}
            </div>
          </div>
        </div>
      </div>
    </article>
  );
};
