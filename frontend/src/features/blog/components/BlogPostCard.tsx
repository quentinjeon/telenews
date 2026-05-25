'use client';

import Link from 'next/link';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import { Card, CardContent } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';
import {
  IMPACT_COLOR,
  IMPACT_LABEL,
  type BlogPostSummary,
} from '@/entities/blog';

interface Props {
  post: BlogPostSummary;
}

/** content_excerpt 첫 줄(또는 첫 60자)을 제목으로 추출 */
function deriveTitle(post: BlogPostSummary): string {
  const excerpt = post.content_excerpt?.trim();
  if (excerpt) {
    // 마크다운 헤더 prefix 제거
    const firstLine = excerpt.split('\n')[0].replace(/^#+\s*/, '').trim();
    if (firstLine.length > 0) {
      return firstLine.length > 80 ? `${firstLine.slice(0, 80)}…` : firstLine;
    }
  }
  const parts = [
    post.cluster_category,
    post.disclosure_type,
    post.angle,
  ].filter(Boolean);
  return parts.length > 0 ? parts.join(' · ') : `Trace ${post.trace_id.slice(0, 8)}`;
}

function truncate(text: string | null | undefined, n: number): string {
  if (!text) return '';
  const t = text.trim();
  return t.length > n ? `${t.slice(0, n)}…` : t;
}

export function BlogPostCard({ post }: Props) {
  const title = deriveTitle(post);
  const publishedAt = post.ended_at ?? post.started_at;
  const relTime = publishedAt
    ? formatDistanceToNow(new Date(publishedAt), { addSuffix: true, locale: ko })
    : '—';

  return (
    <Link
      href={`/blog/${post.trace_id}`}
      className="group block active:translate-y-px"
    >
      <Card className="h-full transition-all hover:-translate-y-0.5 hover:ring-foreground/20">
        {/* p-3 모바일 / p-6 데스크톱 (Card 기본) + space-y 압축 */}
        <CardContent className="space-y-2 p-3 sm:space-y-3 sm:p-6">
          {/* 메타: 시간 + 카테고리 + 임팩트 — 모바일 chip 폰트 압축 */}
          <div className="flex flex-wrap items-center gap-1.5 text-[11px] sm:gap-2 sm:text-xs">
            <span className="text-muted-foreground">{relTime}</span>
            {post.cluster_category && (
              <Badge variant="secondary" className="text-[11px] sm:text-xs">
                {post.cluster_category}
              </Badge>
            )}
            {post.disclosure_type && (
              <Badge variant="outline" className="text-[11px] sm:text-xs">
                {post.disclosure_type}
              </Badge>
            )}
            {post.impact_direction && (
              <span
                className={cn(
                  'inline-flex items-center rounded-full border px-2 py-0.5 text-[11px] font-medium sm:text-xs',
                  IMPACT_COLOR[post.impact_direction],
                )}
              >
                {IMPACT_LABEL[post.impact_direction]}
              </span>
            )}
          </div>

          {/* 제목 — 모바일 15px (brand canon mobile) / 데스크톱 base */}
          <h3 className="line-clamp-2 text-[15px] font-semibold leading-snug transition-colors group-hover:text-primary sm:text-base">
            {title}
          </h3>

          {/* excerpt — 모바일 작은 폰트 + 줄간격 */}
          {post.content_excerpt && (
            <p className="line-clamp-2 text-[12px] leading-relaxed text-muted-foreground sm:line-clamp-none sm:text-sm">
              {truncate(post.content_excerpt, 140)}
            </p>
          )}

          {/* 푸터 메타 */}
          {(post.angle || post.est_value) && (
            <div className="flex flex-wrap items-center gap-2 border-t pt-2 text-[11px] text-muted-foreground sm:gap-3 sm:text-xs">
              {post.angle && <span>앵글: {post.angle}</span>}
              {post.est_value && <span>예상값: {post.est_value}</span>}
            </div>
          )}
        </CardContent>
      </Card>
    </Link>
  );
}
