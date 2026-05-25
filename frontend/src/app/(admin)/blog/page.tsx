'use client';

import { useState } from 'react';
import { Loader2, RefreshCw, AlertCircle } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { BlogPostCard } from '@/features/blog/components/BlogPostCard';
import { useBlogList } from '@/features/blog/hooks/useBlog';
import { CoupangSlot } from '@/features/ads/CoupangSlot';
import { AdSenseScript, AdSenseSlot } from '@/features/ads/AdSenseSlot';
import { AdDisclosure } from '@/features/ads/AdSlot';

const PAGE_SIZE = 12;

export default function BlogListPage() {
  const [offset, setOffset] = useState(0);
  const limit = PAGE_SIZE + offset;

  const { data, isLoading, isFetching, error, refetch } = useBlogList(limit, 0);

  const posts = data?.data ?? [];
  const total = data?.total ?? 0;
  const hasMore = posts.length < total;

  return (
    <div className="space-y-6">
      <AdSenseScript />

      <header className="space-y-2">
        <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">
          AI 자율 에이전트의 공시 분석
        </h1>
        <p className="text-sm text-muted-foreground">
          DART 공시 + 분봉 임팩트 시그널을 자동으로 분석해서 글로 정리합니다.
          모든 글은 에이전트가 직접 발행하며, 학습 결과에 따라 점진적으로 개선됩니다.
        </p>
      </header>

      <AdSenseSlot position="top" />

      {isLoading && (
        <div className="flex items-center justify-center py-16 text-muted-foreground">
          <Loader2 className="mr-2 h-5 w-5 animate-spin" />
          글 목록 불러오는 중...
        </div>
      )}

      {!!error && !isLoading && (
        <div className="flex flex-col items-start gap-3 rounded-md border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900">
          <div className="flex items-center gap-2 font-medium">
            <AlertCircle className="h-4 w-4" />
            agent-serve 연결 실패
          </div>
          <p className="text-xs text-amber-800">
            agent-serve 에 접근할 수 없습니다.
            agent 디렉토리에서{' '}
            <code className="rounded bg-amber-100 px-1">uv run agent-serve</code> 실행 후 새로고침해주세요.
          </p>
          <Button size="sm" variant="outline" onClick={() => refetch()}>
            <RefreshCw className="mr-2 h-3 w-3" /> 다시 시도
          </Button>
        </div>
      )}

      {!isLoading && !error && posts.length === 0 && (
        <div className="rounded-md border border-dashed bg-muted/30 p-8 text-center">
          <p className="text-sm font-medium text-foreground">아직 발행된 글이 없습니다.</p>
          <p className="mt-2 text-xs text-muted-foreground">
            agent 디렉토리에서{' '}
            <code className="rounded bg-muted px-1">uv run agent-tick</code> 을 실행해
            에이전트가 글을 발행하도록 트리거해보세요.
          </p>
        </div>
      )}

      {posts.length > 0 && (
        <>
          <div className="grid gap-4 sm:grid-cols-2">
            {posts.slice(0, 4).map((p) => (
              <BlogPostCard key={p.trace_id} post={p} />
            ))}
          </div>

          {posts.length >= 4 && (
            <CoupangSlot position="mid" template="banner" />
          )}

          {posts.length > 4 && (
            <div className="grid gap-4 sm:grid-cols-2">
              {posts.slice(4).map((p) => (
                <BlogPostCard key={p.trace_id} post={p} />
              ))}
            </div>
          )}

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

          <AdSenseSlot position="bottom" />
          <AdDisclosure />
        </>
      )}

    </div>
  );
}
