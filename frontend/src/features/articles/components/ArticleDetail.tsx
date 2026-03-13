'use client';

import { useArticleDetail } from '../hooks/useArticleDetail';
import { CATEGORY_MAP, SENTIMENT_MAP } from '@/entities/article';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Button } from '@/components/ui/button';
import { formatDate } from '@/shared/lib/dateUtils';
import { cn } from '@/lib/utils';
import { ArrowLeft, TrendingUp, Clock, Tag } from 'lucide-react';
import Link from 'next/link';

interface ArticleDetailProps {
  articleId: number;
}

export const ArticleDetail = ({ articleId }: ArticleDetailProps) => {
  const { data, isLoading, isError } = useArticleDetail(articleId);
  const article = data?.data;

  if (isLoading) {
    return <ArticleDetailSkeleton />;
  }

  if (isError || !article) {
    return (
      <div className="flex flex-col items-center justify-center gap-4 py-20">
        <h2 className="text-xl font-bold">뉴스를 찾을 수 없습니다</h2>
        <p className="text-muted-foreground">삭제되었거나 존재하지 않는 뉴스입니다.</p>
        <Link href="/">
          <Button variant="outline">
            <ArrowLeft className="mr-2 h-4 w-4" />
            뉴스 목록으로
          </Button>
        </Link>
      </div>
    );
  }

  const categoryInfo = CATEGORY_MAP[article.category];
  const sentimentInfo = SENTIMENT_MAP[article.sentiment];

  return (
    <article className="mx-auto max-w-3xl">
      {/* 뒤로가기 */}
      <Link href="/">
        <Button variant="ghost" size="sm" className="mb-4">
          <ArrowLeft className="mr-2 h-4 w-4" />
          뉴스 목록
        </Button>
      </Link>

      {/* 메타 정보 */}
      <div className="mb-4 flex flex-wrap items-center gap-2">
        <Badge variant="secondary">
          {categoryInfo.emoji} {categoryInfo.label}
        </Badge>
        <Badge variant="outline" className={cn(sentimentInfo.color)}>
          {sentimentInfo.label}
        </Badge>
        {article.importanceScore >= 0.7 && (
          <Badge variant="destructive">
            <TrendingUp className="mr-1 h-3 w-3" />
            중요 뉴스
          </Badge>
        )}
      </div>

      {/* 제목 */}
      <h1 className="mb-4 text-2xl font-bold leading-tight tracking-tight sm:text-3xl">
        {article.title}
      </h1>

      {/* 시간 정보 */}
      <div className="mb-6 flex items-center gap-4 text-sm text-muted-foreground">
        <div className="flex items-center gap-1">
          <Clock className="h-4 w-4" />
          {formatDate(article.publishedAt)}
        </div>
        <span>중요도 {Math.round(article.importanceScore * 100)}%</span>
      </div>

      <Separator className="mb-6" />

      {/* AI 요약 */}
      <Card className="mb-6 border-primary/20 bg-primary/5">
        <CardContent className="p-5">
          <h2 className="mb-2 flex items-center gap-2 text-sm font-bold text-primary">
            🤖 AI 요약
          </h2>
          <p className="leading-relaxed text-foreground">{article.summary}</p>
        </CardContent>
      </Card>

      {/* 키워드 */}
      {article.keywords.length > 0 && (
        <div className="mb-6">
          <h3 className="mb-2 flex items-center gap-2 text-sm font-semibold text-muted-foreground">
            <Tag className="h-4 w-4" />
            핵심 키워드
          </h3>
          <div className="flex flex-wrap gap-2">
            {article.keywords.map((kw) => (
              <Badge key={kw} variant="outline" className="rounded-full">
                #{kw}
              </Badge>
            ))}
          </div>
        </div>
      )}

      <Separator className="mb-6" />

      {/* 원본 내용 */}
      <div className="mb-8">
        <h3 className="mb-3 text-sm font-semibold text-muted-foreground">
          📝 원본 메시지
        </h3>
        <div className="rounded-lg border bg-muted/30 p-5">
          <p className="whitespace-pre-wrap leading-relaxed text-foreground/90">
            {article.originalContent}
          </p>
        </div>
      </div>

      {/* 하단 네비 */}
      <div className="flex justify-center pb-8">
        <Link href="/">
          <Button variant="outline">
            <ArrowLeft className="mr-2 h-4 w-4" />
            뉴스 목록으로 돌아가기
          </Button>
        </Link>
      </div>
    </article>
  );
};

const ArticleDetailSkeleton = () => (
  <div className="mx-auto max-w-3xl">
    <Skeleton className="mb-4 h-8 w-24" />
    <div className="mb-4 flex gap-2">
      <Skeleton className="h-6 w-20 rounded-full" />
      <Skeleton className="h-6 w-16 rounded-full" />
    </div>
    <Skeleton className="mb-2 h-10 w-full" />
    <Skeleton className="mb-4 h-10 w-3/4" />
    <Skeleton className="mb-6 h-4 w-48" />
    <Skeleton className="mb-6 h-px w-full" />
    <Skeleton className="mb-6 h-32 w-full rounded-lg" />
    <Skeleton className="h-48 w-full rounded-lg" />
  </div>
);
