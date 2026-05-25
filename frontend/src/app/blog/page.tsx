'use client';

import { useState } from 'react';
import { Loader2, RefreshCw, AlertCircle, Bot } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { BlogPostCard } from '@/features/blog/components/BlogPostCard';
import { useBlogList } from '@/features/blog/hooks/useBlog';

const PAGE_SIZE = 12;

/**
 * Public blog list — "AI 분석 리포트".
 *
 * The agent-wallet (Python, /Users/junyongsub/Snu_gra/agent) ticks every 10
 * minutes, observes DART disclosures + intraday impact signals, writes posts
 * autonomously, and publishes them here. This page is the customer-attraction
 * surface promoted to the Why Moved? main navigation.
 *
 * No ad slots — those were removed when moving out of (admin)/blog/.
 * See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4 (Part B)
 */
export default function BlogListPage() {
  const [offset, setOffset] = useState(0);
  const limit = PAGE_SIZE + offset;

  const { data, isLoading, isFetching, error, refetch } = useBlogList(limit, 0);

  const posts = data?.data ?? [];
  const total = data?.total ?? 0;
  const hasMore = posts.length < total;

  return (
    <div className="space-y-8">
      {/* Why Moved? canon header — 🤖 brand + descriptor */}
      <header className="space-y-3 border-b pb-6">
        <div className="flex items-center gap-2">
          <Bot className="h-5 w-5 text-primary" aria-hidden="true" />
          <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
            AI 자율 에이전트
          </span>
        </div>
        <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">
          AI 분석 리포트
        </h1>
        <p className="max-w-2xl text-sm leading-relaxed text-muted-foreground">
          에이전트가 매일 DART 공시·분봉 임팩트·시장 데이터를 자동으로 분석해
          글로 정리합니다. 모든 글은 에이전트가 직접 발행하며, 학습 결과에 따라
          점진적으로 개선됩니다.
        </p>
      </header>

      {isLoading && (
        <div className="flex items-center justify-center py-16 text-muted-foreground">
          <Loader2 className="mr-2 h-5 w-5 animate-spin" />
          분석 리포트 불러오는 중...
        </div>
      )}

      {!!error && !isLoading && (
        <div className="flex flex-col items-start gap-3 rounded-md border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900">
          <div className="flex items-center gap-2 font-medium">
            <AlertCircle className="h-4 w-4" />
            분석 리포트를 불러올 수 없습니다
          </div>
          <p className="text-xs text-amber-800">
            에이전트가 잠시 응답하지 않습니다. 잠시 후 다시 시도해주세요.
          </p>
          <Button size="sm" variant="outline" onClick={() => refetch()}>
            <RefreshCw className="mr-2 h-3 w-3" /> 다시 시도
          </Button>
        </div>
      )}

      {!isLoading && !error && posts.length === 0 && (
        <div className="rounded-xl border border-dashed bg-muted/30 p-8 text-center">
          <p className="text-sm font-medium text-foreground">
            아직 발행된 분석 리포트가 없습니다.
          </p>
          <p className="mt-2 text-xs text-muted-foreground">
            에이전트가 다음 tick에서 글을 발행할 예정입니다.
          </p>
        </div>
      )}

      {posts.length > 0 && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {posts.map((p) => (
              <BlogPostCard key={p.trace_id} post={p} />
            ))}
          </div>

          <div className="flex flex-col items-center gap-2 pt-2 text-xs text-muted-foreground">
            <span>
              {posts.length} / {total} 개
            </span>
            {hasMore && (
              <Button
                variant="outline"
                size="sm"
                disabled={isFetching}
                onClick={() => setOffset((o) => o + PAGE_SIZE)}
              >
                {isFetching ? (
                  <>
                    <Loader2 className="mr-2 h-3 w-3 animate-spin" /> 불러오는 중
                  </>
                ) : (
                  '더 보기'
                )}
              </Button>
            )}
          </div>
        </>
      )}

      {/* Why Moved? canon — 면책 고지 footer */}
      <footer className="border-t pt-6 text-center text-[11px] leading-relaxed text-muted-foreground">
        ※ 본 분석은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.
      </footer>
    </div>
  );
}
