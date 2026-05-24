/**
 * GET /api/blog/posts?limit=20&offset=0
 *
 * Supabase가 설정돼 있으면 → Supabase blog_posts 테이블 쿼리
 * 미설정이면 → /api/agent/blog/posts (agent-serve 로컬 fallback)
 */
import { NextRequest, NextResponse } from 'next/server';
import { supabase } from '@/lib/supabase';

const AGENT_SERVE_URL = process.env.AGENT_SERVE_URL || 'http://localhost:8089';

export async function GET(req: NextRequest): Promise<NextResponse> {
  const { searchParams } = req.nextUrl;
  const limit = Math.min(Number(searchParams.get('limit') ?? 20), 100);
  const offset = Math.max(Number(searchParams.get('offset') ?? 0), 0);

  // Supabase 우선 사용
  if (supabase) {
    const { data, error, count } = await supabase
      .from('blog_posts')
      .select(
        'trace_id,started_at,ended_at,cluster_category,disclosure_type,impact_direction,angle,est_value,content_excerpt,mirror_url,x_thread_url,telegram_message_id,reward_usdc,reward_views',
        { count: 'exact' },
      )
      .order('started_at', { ascending: false })
      .range(offset, offset + limit - 1);

    if (error) {
      return NextResponse.json({ error: error.message }, { status: 500 });
    }
    return NextResponse.json({ data: data ?? [], total: count ?? 0, limit, offset });
  }

  // Fallback: agent-serve proxy (로컬 개발 / Supabase 미설정)
  try {
    const res = await fetch(
      `${AGENT_SERVE_URL}/api/agent/blog/posts?limit=${limit}&offset=${offset}`,
      { cache: 'no-store' },
    );
    const json = await res.json();
    return NextResponse.json(json, { status: res.status });
  } catch {
    return NextResponse.json({ error: 'agent-serve unreachable' }, { status: 502 });
  }
}
