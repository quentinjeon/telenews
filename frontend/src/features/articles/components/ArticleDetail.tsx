'use client';

import { useEffect, useRef, useState } from 'react';
import { useArticleDetail } from '../hooks/useArticleDetail';
import { useRecordArticleView } from '../hooks/useArticleList';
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
import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Button } from '@/components/ui/button';
import { formatDate } from '@/shared/lib/dateUtils';
import { contentToParagraphs } from '@/shared/lib/htmlUtils';
import { cn } from '@/lib/utils';
import {
  ArrowLeft,
  Eye,
  TrendingUp,
  Clock,
  Tag,
  ExternalLink,
  FileText,
  ChevronRight,
} from 'lucide-react';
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
  const [summaryOpen, setSummaryOpen] = useState(true);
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
  const gradient = CATEGORY_GRADIENT_MAP[article.category] ?? FALLBACK_CATEGORY_GRADIENT;
  const hasThumbnail = article.thumbnailUrl && !imgError;

  return (
    <article className="mx-auto min-w-0 max-w-3xl">
      {/* 뒤로가기 — 모바일은 icon-only, 데스크톱은 텍스트 포함 */}
      <Link href="/" className="mb-4 inline-flex">
        <Button
          variant="ghost"
          size="sm"
          className="h-10 w-10 p-0 md:h-9 md:w-auto md:px-3"
          aria-label="뉴스 목록으로"
        >
          <ArrowLeft className="h-4 w-4 md:mr-2" />
          <span className="hidden md:inline">뉴스 목록</span>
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

      {/* 제목 — 모바일 22px, 데스크톱 30px (brand canon v2 mobile spec) */}
      <h1 className="mb-3 text-[22px] font-bold leading-tight tracking-tight sm:mb-4 sm:text-3xl">
        {article.title}
      </h1>

      {/* 시간 정보 + 조회수 — 모바일 압축 (text-[11px] + 작은 아이콘) / 데스크톱 기존 (text-sm) */}
      <div className="mb-4 flex items-center gap-3 text-[11px] text-muted-foreground sm:mb-6 sm:gap-4 sm:text-sm">
        <div className="flex items-center gap-1">
          <Clock className="h-3 w-3 sm:h-4 sm:w-4" />
          {formatDate(article.publishedAt)}
        </div>
        {article.viewCount > 0 && (
          <div className="flex items-center gap-1 tabular-nums">
            <Eye className="h-3 w-3 sm:h-4 sm:w-4" />
            {article.viewCount.toLocaleString()}회 열람
          </div>
        )}
        <span className="tabular-nums">
          중요도 {Math.round(article.importanceScore * 100)}%
        </span>
      </div>

      <Separator className="mb-4 sm:mb-6" />

      {/* 히어로 — 썸네일 있으면 썸네일, 없으면 카테고리 gradient (brand canon v2)
          모바일 220px / 데스크톱 400px */}
      {hasThumbnail ? (
        <div className="relative mb-6 h-[220px] w-full overflow-hidden rounded-xl sm:h-[400px]">
          <Image
            src={article.thumbnailUrl!}
            alt={article.title || '뉴스 이미지'}
            fill
            className="object-cover"
            sizes="(max-width: 768px) 100vw, 768px"
            onError={() => setImgError(true)}
            unoptimized
            priority
          />
        </div>
      ) : (
        <div
          className={cn(
            'mb-6 flex h-[220px] w-full items-center justify-center overflow-hidden rounded-xl bg-gradient-to-br sm:h-[280px]',
            gradient,
          )}
          aria-hidden
        >
          <span className="text-6xl opacity-60">{categoryInfo.emoji}</span>
        </div>
      )}

      {/* AI 요약 — 모바일에선 toggle 가능 (기본 펼침), 데스크톱에선 항상 펼침 */}
      <Card className="mb-6 border-primary/20 bg-primary/5">
        <CardContent className="p-5">
          {/* 모바일 collapsible 헤더 */}
          <button
            type="button"
            onClick={() => setSummaryOpen((v) => !v)}
            className="flex w-full items-center justify-between gap-2 text-left md:hidden"
            aria-expanded={summaryOpen}
            aria-controls="ai-summary-body"
          >
            <h2 className="flex items-center gap-2 text-sm font-bold text-primary">
              🤖 AI 요약
            </h2>
            <ChevronRight
              className={cn(
                'h-4 w-4 text-primary transition-transform',
                summaryOpen && 'rotate-90',
              )}
            />
          </button>
          {/* 데스크톱 정적 헤더 */}
          <h2 className="mb-2 hidden items-center gap-2 text-sm font-bold text-primary md:flex">
            🤖 AI 요약
          </h2>
          <p
            id="ai-summary-body"
            className={cn(
              'text-sm leading-[1.75] text-foreground sm:text-base sm:leading-relaxed',
              !summaryOpen && 'hidden md:block',
              summaryOpen && 'mt-2 md:mt-0',
            )}
          >
            {article.summary}
          </p>
        </CardContent>
      </Card>

      {/* 공시 상세 정보 (DISCLOSURE 타입일 때)
          모바일: dl/dt/dd inline row + 작은 폰트 / 데스크톱: 2-col grid */}
      {article.contentType === 'DISCLOSURE' && article.disclosureDetail && (
        <Card className="mb-6 border-amber-200 bg-amber-50/50">
          <CardContent className="p-4 sm:p-5">
            <h2 className="mb-3 flex items-center gap-2 text-sm font-bold text-amber-700">
              <FileText className="h-4 w-4" />
              공시 상세 정보
            </h2>
            <dl className="grid grid-cols-1 gap-1.5 sm:grid-cols-2 sm:gap-2">
              {article.disclosureDetail.disclosureType && (
                <DetailField label="공시 유형" value={article.disclosureDetail.disclosureType} />
              )}
              {article.disclosureDetail.dartRceptNo && (
                <DetailField label="DART 접수번호" value={article.disclosureDetail.dartRceptNo} />
              )}
              {article.disclosureDetail.filingDate && (
                <DetailField label="제출일자" value={article.disclosureDetail.filingDate} />
              )}
              {article.disclosureDetail.reporterName && (
                <DetailField label="제출인" value={article.disclosureDetail.reporterName} />
              )}
              {(article.disclosureDetail.stockCode || article.disclosureDetail.stockName) && (
                <DetailField
                  label="대상 종목"
                  fullWidth
                  value={
                    <>
                      {article.disclosureDetail.stockName ?? ''}
                      {article.disclosureDetail.stockCode && (
                        <span className="ml-1 text-muted-foreground">
                          ({article.disclosureDetail.stockCode})
                        </span>
                      )}
                    </>
                  }
                />
              )}
            </dl>
          </CardContent>
        </Card>
      )}

      {/* 리서치 상세 정보 (RESEARCH 타입일 때) — handoff §4.1 followup-research-section
          모바일: dl/dt/dd inline row / 데스크톱: 2-col grid */}
      {article.contentType === 'RESEARCH' && article.researchDetail && (
        <Card className="mb-6 border-purple-200 bg-purple-50/50">
          <CardContent className="p-4 sm:p-5">
            <h2 className="mb-3 flex items-center gap-2 text-sm font-bold text-purple-700">
              📊 리서치 상세 정보
            </h2>
            <dl className="grid grid-cols-1 gap-1.5 sm:grid-cols-2 sm:gap-2">
              {article.researchDetail.securitiesFirm && (
                <DetailField label="증권사" value={article.researchDetail.securitiesFirm} />
              )}
              {article.researchDetail.analystName && (
                <DetailField label="애널리스트" value={article.researchDetail.analystName} />
              )}
              {article.researchDetail.investmentOpinion && (
                <DetailField label="투자 의견" value={article.researchDetail.investmentOpinion} />
              )}
              {article.researchDetail.targetPrice !== null && article.researchDetail.targetPrice !== undefined && (
                <DetailField
                  label="목표가"
                  value={`${article.researchDetail.targetPrice.toLocaleString()}원`}
                />
              )}
              {article.researchDetail.reportDate && (
                <DetailField label="리포트 일자" value={article.researchDetail.reportDate} />
              )}
              {(article.researchDetail.stockCode || article.researchDetail.stockName) && (
                <DetailField
                  label="대상 종목"
                  fullWidth
                  value={
                    <>
                      {article.researchDetail.stockName ?? ''}
                      {article.researchDetail.stockCode && (
                        <span className="ml-1 text-muted-foreground">
                          ({article.researchDetail.stockCode})
                        </span>
                      )}
                    </>
                  }
                />
              )}
            </dl>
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
        <div className="overflow-hidden rounded-lg border bg-muted/30 p-4 sm:p-5">
          <div className="space-y-3 text-sm leading-[1.75] text-foreground/90 sm:text-base sm:leading-relaxed">
            {contentToParagraphs(article.originalContent).map((paragraph, idx) => (
              <p key={idx} className="whitespace-pre-wrap break-words">
                {paragraph}
              </p>
            ))}
          </div>
        </div>
      </div>

      {/* 뉴스 송출 시점 ± 분봉 임팩트 (종목 태그가 있을 때만 표시 — 백엔드가 stockTag 없으면 400) */}
      <NewsImpactSection articleId={articleId} windowMinutes={60} />

      {/* 원문 보기 — 데스크톱 inline 링크 */}
      {article.originalUrl && (
        <div className="mb-8 hidden md:block">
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

      {/* 하단 네비 — 데스크톱만 (모바일은 BottomNav 가 있어 중복) */}
      <div className="hidden justify-center pb-8 md:flex">
        <Link href="/">
          <Button variant="outline">
            <ArrowLeft className="mr-2 h-4 w-4" />
            뉴스 목록으로 돌아가기
          </Button>
        </Link>
      </div>

      {/* 원문 보기 FAB — 모바일 only, BottomNav 위에 floating */}
      {article.originalUrl && (
        <div
          className="pointer-events-none fixed inset-x-0 z-40 flex justify-center px-4 md:hidden"
          style={{
            bottom:
              'calc(3.5rem + env(safe-area-inset-bottom, 0px) + 0.75rem)',
          }}
        >
          <a
            href={article.originalUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="pointer-events-auto inline-flex items-center gap-1.5 rounded-full bg-primary px-4 py-2.5 text-[13px] font-semibold text-primary-foreground shadow-lg ring-1 ring-foreground/10 active:translate-y-px"
          >
            <ExternalLink className="h-4 w-4" />
            원문 기사 보기
          </a>
        </div>
      )}

      {/* FAB 와 본문 끝 사이 여유 — 모바일 only */}
      <div className="h-20 md:hidden" aria-hidden />
    </article>
  );
};

/**
 * 공시·리서치 상세 카드 안의 label-value 행.
 * - 모바일: `flex items-baseline gap-2` — 라벨 좌측 (w-20), 값 우측 inline
 * - 데스크톱(sm+): `block` — 라벨 위, 값 아래 (기존 패턴)
 *
 * Brand canon v2 mobile spec: tiny label (text-[11px]) + 작은 값 (text-xs) 모바일.
 */
function DetailField({
  label,
  value,
  fullWidth,
}: {
  label: string;
  value: React.ReactNode;
  fullWidth?: boolean;
}) {
  return (
    <div
      className={cn(
        'flex items-baseline gap-2 sm:block',
        fullWidth && 'sm:col-span-2',
      )}
    >
      <dt className="w-20 shrink-0 text-[11px] text-muted-foreground sm:w-auto sm:text-xs">
        {label}
      </dt>
      <dd className="text-xs font-medium sm:text-sm">{value}</dd>
    </div>
  );
}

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
