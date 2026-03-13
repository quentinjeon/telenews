'use client';

import type { Article } from '@/entities/article';
import { CATEGORY_MAP, SENTIMENT_MAP } from '@/entities/article';
import { Card, CardContent, CardFooter } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { timeAgo } from '@/shared/lib/dateUtils';
import { cn } from '@/lib/utils';
import { TrendingUp, Clock } from 'lucide-react';
import Link from 'next/link';

interface ArticleCardProps {
  article: Article;
}

export const ArticleCard = ({ article }: ArticleCardProps) => {
  const categoryInfo = CATEGORY_MAP[article.category];
  const sentimentInfo = SENTIMENT_MAP[article.sentiment];

  return (
    <Link href={`/articles/${article.id}`}>
      <Card className="group cursor-pointer transition-all hover:shadow-md hover:-translate-y-0.5">
        <CardContent className="p-5">
          {/* 상단: 카테고리 + 감성 + 중요도 */}
          <div className="mb-3 flex items-center gap-2 flex-wrap">
            <Badge variant="secondary" className="text-xs">
              {categoryInfo.emoji} {categoryInfo.label}
            </Badge>
            <Badge
              variant="outline"
              className={cn('text-xs', sentimentInfo.color)}
            >
              {sentimentInfo.label}
            </Badge>
            {article.importanceScore >= 0.7 && (
              <Badge variant="destructive" className="text-xs">
                <TrendingUp className="mr-1 h-3 w-3" />
                중요
              </Badge>
            )}
          </div>

          {/* 제목 */}
          <h3 className="mb-2 line-clamp-2 text-base font-bold leading-snug text-card-foreground group-hover:text-primary transition-colors">
            {article.title}
          </h3>

          {/* 요약 */}
          <p className="line-clamp-3 text-sm leading-relaxed text-muted-foreground">
            {article.summary}
          </p>

          {/* 키워드 태그 */}
          {article.keywords.length > 0 && (
            <div className="mt-3 flex flex-wrap gap-1">
              {article.keywords.slice(0, 5).map((kw) => (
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

        <CardFooter className="flex items-center justify-between px-5 pb-4 pt-0 text-xs text-muted-foreground">
          <div className="flex items-center gap-1">
            <Clock className="h-3 w-3" />
            <time dateTime={article.publishedAt ?? undefined}>
              {timeAgo(article.publishedAt)}
            </time>
          </div>
          <div className="flex items-center gap-1">
            <span className="font-medium">
              중요도 {Math.round(article.importanceScore * 100)}%
            </span>
          </div>
        </CardFooter>
      </Card>
    </Link>
  );
};
