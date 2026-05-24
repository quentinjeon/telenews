'use client';

import { useEffect, useRef, useState } from 'react';
import { useArticleDetail } from '../hooks/useArticleDetail';
import { useRecordArticleView } from '../hooks/useArticleList';
import {
  CATEGORY_MAP,
  SENTIMENT_MAP,
  CONTENT_TYPE_MAP,
  FALLBACK_CATEGORY_INFO,
  FALLBACK_SENTIMENT_INFO,
  FALLBACK_CONTENT_TYPE_INFO,
} from '@/entities/article';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Button } from '@/components/ui/button';
import { formatDate } from '@/shared/lib/dateUtils';
import { contentToParagraphs } from '@/shared/lib/htmlUtils';
import { cn } from '@/lib/utils';
import { ArrowLeft, Eye, TrendingUp, Clock, Tag, ExternalLink, FileText } from 'lucide-react';
import Image from 'next/image';
import Link from 'next/link';
import { NewsImpactSection } from './NewsImpactSection';

interface ArticleDetailProps {
  articleId: number;
}

/** localStorage 기반 viewerId 생성 (익명 사용자 추적) */
function getOrCreateViewerId(): string {
  if (typeof window === 'undefined') return 'ssr';
  const key = 'tele_viewer_id';
  let id = localStorage.getItem(key);
  if (!id) {
    id = `anon_${Date.now()}_${Math.random().toString(36).slice(2)}`;
    localStorage.setItem(key, id);
  }
  return id;
}

export const ArticleDetail = ({ articleId }: ArticleDetailProps) => {
  const { data, isLoading, isError } = useArticleDetail(articleId);
  const article = data?.data;
  const [imgError, setImgError] = useState(false);
  const recordView = useRecordArticleView();
  const hasRecorded = useRef(false);

  // 기사 로드 완료 시 열람 기록 (한 번만)
  useEffect(() => {
    if (article && !hasRecorded.current) {
      hasRecorded.current = true;
      const viewerId = getOrCreateViewerId();
      recordView.mutate({ id: articleId, viewerId, referrer: 'DIRECT' });
    }
  }, [article, articleId, recordView]);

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

  const categoryInfo = CATEGORY_MAP[article.category] ?? FALLBACK_CATEGORY_INFO;
  const sentimentInfo = SENTIMENT_MAP[article.sentiment] ?? FALLBACK_SENTIMENT_INFO;
  const contentTypeInfo = CONTENT_TYPE_MAP[article.contentType] ?? FALLBACK_CONTENT_TYPE_INFO;
  const hasThumbnail = article.thumbnailUrl && !imgError;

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
        {contentTypeInfo && article.contentType !== 'NEWS' && (
          <Badge
            variant="outline"
            className={cn(contentTypeInfo.color, contentTypeInfo.bgColor)}
          >
            {contentTypeInfo.emoji} {contentTypeInfo.label}
          </Badge>
        )}
        <Badge variant="secondary">
          {categoryInfo.emoji} {categoryInfo.label}
        </Badge>
        <Badge variant="outline" className={cn(sentimentInfo.color)}>
          {sentimentInfo.label}
        </Badge>
        {article.importanceScore >= 0.7 && (
          <Badge variant="destructive">
            <TrendingUp className="mr-1 h-3 w-3" />
            중요
          </Badge>
        )}
      </div>

      {/* 제목 */}
      <h1 className="mb-4 text-2xl font-bold leading-tight tracking-tight sm:text-3xl">
        {article.title}
      </h1>

      {/* 시간 정보 + 조회수 */}
      <div className="mb-6 flex items-center gap-4 text-sm text-muted-foreground">
        <div className="flex items-center gap-1">
          <Clock className="h-4 w-4" />
          {formatDate(article.publishedAt)}
        </div>
        {article.viewCount > 0 && (
          <div className="flex items-center gap-1">
            <Eye className="h-4 w-4" />
            {article.viewCount.toLocaleString()}회 열람
          </div>
        )}
        <span>중요도 {Math.round(article.importanceScore * 100)}%</span>
      </div>

      <Separator className="mb-6" />

      {/* 히어로 이미지 */}
      {hasThumbnail && (
        <div className="relative mb-6 w-full overflow-hidden rounded-xl" style={{ maxHeight: '400px' }}>
          <Image
            src={article.thumbnailUrl!}
            alt={article.title || '뉴스 이미지'}
            width={768}
            height={400}
            className="h-auto w-full rounded-xl object-cover"
            sizes="(max-width: 768px) 100vw, 768px"
            onError={() => setImgError(true)}
            unoptimized
            priority
          />
        </div>
      )}

      {/* AI 요약 */}
      <Card className="mb-6 border-primary/20 bg-primary/5">
        <CardContent className="p-5">
          <h2 className="mb-2 flex items-center gap-2 text-sm font-bold text-primary">
            🤖 AI 요약
          </h2>
          <p className="leading-relaxed text-foreground">{article.summary}</p>
        </CardContent>
      </Card>

      {/* 공시 상세 정보 (DISCLOSURE 타입일 때) */}
      {article.contentType === 'DISCLOSURE' && article.disclosureDetail && (
        <Card className="mb-6 border-amber-200 bg-amber-50/50">
          <CardContent className="p-5">
            <h2 className="mb-3 flex items-center gap-2 text-sm font-bold text-amber-700">
              <FileText className="h-4 w-4" />
              공시 상세 정보
            </h2>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {article.disclosureDetail.disclosureType && (
                <div>
                  <span className="text-xs text-muted-foreground">공시 유형</span>
                  <p className="text-sm font-medium">{article.disclosureDetail.disclosureType}</p>
                </div>
              )}
              {article.disclosureDetail.dartRceptNo && (
                <div>
                  <span className="text-xs text-muted-foreground">DART 접수번호</span>
                  <p className="text-sm font-medium">{article.disclosureDetail.dartRceptNo}</p>
                </div>
              )}
              {article.disclosureDetail.filingDate && (
                <div>
                  <span className="text-xs text-muted-foreground">제출일자</span>
                  <p className="text-sm font-medium">{article.disclosureDetail.filingDate}</p>
                </div>
              )}
              {article.disclosureDetail.reporterName && (
                <div>
                  <span className="text-xs text-muted-foreground">제출인</span>
                  <p className="text-sm font-medium">{article.disclosureDetail.reporterName}</p>
                </div>
              )}
              {(article.disclosureDetail.stockCode || article.disclosureDetail.stockName) && (
                <div className="sm:col-span-2">
                  <span className="text-xs text-muted-foreground">대상 종목</span>
                  <p className="text-sm font-medium">
                    {article.disclosureDetail.stockName ?? ''}
                    {article.disclosureDetail.stockCode && (
                      <span className="ml-1 text-muted-foreground">
                        ({article.disclosureDetail.stockCode})
                      </span>
                    )}
                  </p>
                </div>
              )}
            </div>
          </CardContent>
        </Card>
      )}

      {/* 리서치 상세 정보 (RESEARCH 타입일 때) — handoff §4.1 followup-research-section */}
      {article.contentType === 'RESEARCH' && article.researchDetail && (
        <Card className="mb-6 border-purple-200 bg-purple-50/50">
          <CardContent className="p-5">
            <h2 className="mb-3 flex items-center gap-2 text-sm font-bold text-purple-700">
              📊 리서치 상세 정보
            </h2>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {article.researchDetail.securitiesFirm && (
                <div>
                  <span className="text-xs text-muted-foreground">증권사</span>
                  <p className="text-sm font-medium">{article.researchDetail.securitiesFirm}</p>
                </div>
              )}
              {article.researchDetail.analystName && (
                <div>
                  <span className="text-xs text-muted-foreground">애널리스트</span>
                  <p className="text-sm font-medium">{article.researchDetail.analystName}</p>
                </div>
              )}
              {article.researchDetail.investmentOpinion && (
                <div>
                  <span className="text-xs text-muted-foreground">투자 의견</span>
                  <p className="text-sm font-medium">{article.researchDetail.investmentOpinion}</p>
                </div>
              )}
              {article.researchDetail.targetPrice !== null && article.researchDetail.targetPrice !== undefined && (
                <div>
                  <span className="text-xs text-muted-foreground">목표가</span>
                  <p className="text-sm font-medium">
                    {article.researchDetail.targetPrice.toLocaleString()}원
                  </p>
                </div>
              )}
              {article.researchDetail.reportDate && (
                <div>
                  <span className="text-xs text-muted-foreground">리포트 일자</span>
                  <p className="text-sm font-medium">{article.researchDetail.reportDate}</p>
                </div>
              )}
              {(article.researchDetail.stockCode || article.researchDetail.stockName) && (
                <div className="sm:col-span-2">
                  <span className="text-xs text-muted-foreground">대상 종목</span>
                  <p className="text-sm font-medium">
                    {article.researchDetail.stockName ?? ''}
                    {article.researchDetail.stockCode && (
                      <span className="ml-1 text-muted-foreground">
                        ({article.researchDetail.stockCode})
                      </span>
                    )}
                  </p>
                </div>
              )}
            </div>
          </CardContent>
        </Card>
      )}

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
      <div className="mb-6">
        <h3 className="mb-3 text-sm font-semibold text-muted-foreground">
          📝 원본 메시지
        </h3>
        <div className="rounded-lg border bg-muted/30 p-5">
          <div className="space-y-3 leading-relaxed text-foreground/90">
            {contentToParagraphs(article.originalContent).map((paragraph, idx) => (
              <p key={idx} className="whitespace-pre-wrap">
                {paragraph}
              </p>
            ))}
          </div>
        </div>
      </div>

      {/* 뉴스 송출 시점 ± 분봉 임팩트 (종목 태그가 있을 때만 표시 — 백엔드가 stockTag 없으면 400) */}
      <NewsImpactSection articleId={articleId} windowMinutes={60} />

      {/* 원문 보기 링크 */}
      {article.originalUrl && (
        <div className="mb-8">
          <a
            href={article.originalUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-2 rounded-lg border border-primary/30 bg-primary/5 px-4 py-2.5 text-sm font-medium text-primary transition-colors hover:bg-primary/10"
          >
            <ExternalLink className="h-4 w-4" />
            원문 기사 보기
          </a>
        </div>
      )}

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
    {/* 히어로 이미지 스켈레톤 */}
    <Skeleton className="mb-6 h-64 w-full rounded-xl" />
    <Skeleton className="mb-6 h-32 w-full rounded-lg" />
    <Skeleton className="h-48 w-full rounded-lg" />
  </div>
);
