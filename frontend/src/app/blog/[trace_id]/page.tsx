'use client';

import { use } from 'react';
import Link from 'next/link';
import {
  Loader2,
  AlertCircle,
  ArrowLeft,
  ExternalLink,
  MessageCircle,
  Send,
} from 'lucide-react';
import { format } from 'date-fns';
import { ko } from 'date-fns/locale';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import { useBlogPost } from '@/features/blog/hooks/useBlog';
import { SimpleMarkdown } from '@/features/blog/components/SimpleMarkdown';
import { CoupangSlot } from '@/features/ads/CoupangSlot';
import { AdSenseScript, AdSenseSlot } from '@/features/ads/AdSenseSlot';
import { AdDisclosure } from '@/features/ads/AdSlot';
import {
  IMPACT_COLOR,
  IMPACT_LABEL,
} from '@/entities/blog';
import { cn } from '@/lib/utils';

interface Props {
  params: Promise<{ trace_id: string }>;
}

export default function BlogPostDetailPage({ params }: Props) {
  const { trace_id } = use(params);
  const { data: post, isLoading, error } = useBlogPost(trace_id);

  if (isLoading) {
    return (
      <div className="flex items-center justify-center py-24 text-muted-foreground">
        <Loader2 className="mr-2 h-5 w-5 animate-spin" />
        글 불러오는 중...
      </div>
    );
  }

  // 404 처리 — agent-serve 가 404 던지면 axios 가 error 로 잡고, status 검사
  const isNotFound =
    error &&
    typeof error === 'object' &&
    'response' in error &&
    (error as { response?: { status?: number } }).response?.status === 404;

  if (isNotFound) {
    return (
      <div className="space-y-4 py-12 text-center">
        <h1 className="text-2xl font-bold">글을 찾을 수 없습니다</h1>
        <p className="text-sm text-muted-foreground">
          해당 trace 가 존재하지 않거나 발행되지 않은 상태입니다.
        </p>
        <Link href="/blog">
          <Button variant="outline" size="sm">
            <ArrowLeft className="mr-2 h-4 w-4" /> 목록으로
          </Button>
        </Link>
      </div>
    );
  }

  if (error || !post) {
    return (
      <div className="space-y-4">
        <div className="flex items-center gap-2 rounded-md border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900">
          <AlertCircle className="h-4 w-4" />
          글을 불러올 수 없습니다. agent-serve 가 실행 중인지 확인해주세요.
        </div>
        <Link href="/blog">
          <Button variant="outline" size="sm">
            <ArrowLeft className="mr-2 h-4 w-4" /> 목록으로
          </Button>
        </Link>
      </div>
    );
  }

  const publishedAt = post.ended_at ?? post.started_at;
  const publishedStr = publishedAt
    ? format(new Date(publishedAt), 'yyyy년 M월 d일 HH:mm', { locale: ko })
    : '—';

  return (
    <article className="space-y-6">
      <AdSenseScript />

      {/* 뒤로 */}
      <Link
        href="/blog"
        className="inline-flex items-center text-xs text-muted-foreground hover:text-foreground"
      >
        <ArrowLeft className="mr-1 h-3 w-3" /> 목록으로
      </Link>

      {/* 상단 광고 */}
      <AdSenseSlot position="top" />

      {/* 헤더 메타 */}
      <header className="space-y-3 border-b pb-4">
        <div className="flex flex-wrap items-center gap-2 text-xs">
          <span className="text-muted-foreground">{publishedStr}</span>
          {post.cluster_category && (
            <Badge variant="secondary">{post.cluster_category}</Badge>
          )}
          {post.disclosure_type && (
            <Badge variant="outline">{post.disclosure_type}</Badge>
          )}
          {post.impact_direction && (
            <span
              className={cn(
                'inline-flex items-center rounded-full border px-2 py-0.5 text-[11px] font-medium',
                IMPACT_COLOR[post.impact_direction],
              )}
            >
              임팩트 {IMPACT_LABEL[post.impact_direction]}
            </span>
          )}
        </div>

        {/* 부가 메타 */}
        {(post.angle || post.est_value) && (
          <div className="flex flex-wrap gap-3 text-xs text-muted-foreground">
            {post.angle && (
              <span>
                앵글: <span className="text-foreground">{post.angle}</span>
              </span>
            )}
            {post.est_value && (
              <span>
                예상값: <span className="text-foreground">{post.est_value}</span>
              </span>
            )}
          </div>
        )}
      </header>

      {/* 본문 중간 광고 */}
      <CoupangSlot position="mid" template="banner" />

      {/* 본문 */}
      <SimpleMarkdown content={post.content} />

      {/* 본문 하단 광고 */}
      <AdSenseSlot position="bottom" />

      <Separator />

      {/* 푸터: 외부 채널 */}
      <footer className="space-y-3">
        <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          발행 채널
        </h3>
        <div className="flex flex-wrap gap-2">
          {post.mirror_url && (
            <a
              href={post.mirror_url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 rounded-md border bg-card px-3 py-1.5 text-xs hover:bg-accent transition-colors"
            >
              <ExternalLink className="h-3 w-3" />
              Mirror 원문
            </a>
          )}
          {post.x_thread_url && (
            <a
              href={post.x_thread_url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 rounded-md border bg-card px-3 py-1.5 text-xs hover:bg-accent transition-colors"
            >
              <MessageCircle className="h-3 w-3" />
              X Thread
            </a>
          )}
          {post.telegram_message_id != null && (
            <span className="inline-flex items-center gap-1.5 rounded-md border bg-muted px-3 py-1.5 text-xs text-muted-foreground">
              <Send className="h-3 w-3" />
              Telegram #{post.telegram_message_id}
            </span>
          )}
          {!post.mirror_url && !post.x_thread_url && post.telegram_message_id == null && (
            <span className="text-xs text-muted-foreground">발행된 외부 채널 없음</span>
          )}
        </div>

        {/* reward */}
        {(post.reward_usdc || post.reward_views != null) && (
          <div className="flex flex-wrap gap-3 pt-2 text-xs text-muted-foreground">
            {post.reward_usdc && (
              <span>
                후원: <span className="text-foreground font-medium">{post.reward_usdc} USDC</span>
              </span>
            )}
            {post.reward_views != null && (
              <span>
                노출: <span className="text-foreground font-medium">{post.reward_views.toLocaleString()}</span>
              </span>
            )}
          </div>
        )}
      </footer>

      {/* 광고 고지 */}
      <AdDisclosure />
    </article>
  );
}
