/**
 * 서버 사이드 블로그 fetcher — sitemap.ts / generateMetadata 에서 사용.
 *
 * 클라이언트 `blogApi`는 /api/blog/posts route handler를 거치지만,
 * 서버 컴포넌트에서는 절대 URL이 필요하므로 동일 로직을 직접 호출한다.
 *
 * Supabase 설정 우선, 없으면 AGENT_SERVE_URL fallback.
 */
import { supabase } from './supabase';
import type { BlogPost, BlogPostSummary } from '@/entities/blog';

const AGENT_SERVE_URL = process.env.AGENT_SERVE_URL || 'http://localhost:8089';

export async function fetchBlogPostServer(traceId: string): Promise<BlogPost | null> {
  if (supabase) {
    const { data, error } = await supabase
      .from('blog_posts')
      .select('*')
      .eq('trace_id', traceId)
      .single();
    if (error || !data) return null;
    return data as unknown as BlogPost;
  }

  try {
    const res = await fetch(
      `${AGENT_SERVE_URL}/api/agent/blog/posts/${encodeURIComponent(traceId)}`,
      { cache: 'no-store' },
    );
    if (!res.ok) return null;
    const json = (await res.json()) as { data?: BlogPost };
    return json.data ?? null;
  } catch {
    return null;
  }
}

export async function fetchBlogListServer(limit = 1000): Promise<BlogPostSummary[]> {
  if (supabase) {
    const { data, error } = await supabase
      .from('blog_posts')
      .select(
        'trace_id,started_at,ended_at,cluster_category,disclosure_type,impact_direction,angle,est_value,content_excerpt,mirror_url,x_thread_url,telegram_message_id,reward_usdc,reward_views',
      )
      .order('started_at', { ascending: false })
      .limit(limit);
    if (error || !data) return [];
    return data as unknown as BlogPostSummary[];
  }

  try {
    const res = await fetch(
      `${AGENT_SERVE_URL}/api/agent/blog/posts?limit=${limit}&offset=0`,
      { cache: 'no-store' },
    );
    if (!res.ok) return [];
    const json = (await res.json()) as { data?: BlogPostSummary[] };
    return json.data ?? [];
  } catch {
    return [];
  }
}
