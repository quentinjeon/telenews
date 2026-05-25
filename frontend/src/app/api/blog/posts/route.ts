/**
 * GET /api/blog/posts?limit=20&offset=0
 *
 * Supabase가 설정돼 있으면 → Supabase blog_posts 테이블 쿼리
 * 미설정이면 → /api/agent/blog/posts (agent-serve 로컬 fallback)
 *
 * 클러스터 dedup: 같은 cluster_id 글이 여러 건 있으면 *최신 1건만 노출*.
 * 과거 agent dedup 버그(PARTIAL_FAIL이 dedup에서 빠짐)로 누적된 중복을 view 단에서 정리.
 * agent filter.py도 PARTIAL_FAIL 포함 dedup으로 fix됨 (재발 방지).
 */
import { NextRequest, NextResponse } from 'next/server';
import { supabase } from '@/lib/supabase';

const AGENT_SERVE_URL = process.env.AGENT_SERVE_URL || 'http://localhost:8089';

interface BlogRow {
  trace_id: string;
  cluster_id: number | null;
  [k: string]: unknown;
}

/** cluster_id 기준 dedup — 같은 cluster의 첫 번째(최신) 글만 keep. cluster_id=null은 전부 keep. */
function dedupByCluster<T extends BlogRow>(rows: T[]): T[] {
  const seen = new Set<number>();
  const out: T[] = [];
  for (const r of rows) {
    if (r.cluster_id == null) {
      out.push(r);
      continue;
    }
    if (seen.has(r.cluster_id)) continue;
    seen.add(r.cluster_id);
    out.push(r);
  }
  return out;
}

export async function GET(req: NextRequest): Promise<NextResponse> {
  const { searchParams } = req.nextUrl;
  const limit = Math.min(Number(searchParams.get('limit') ?? 20), 100);
  const offset = Math.max(Number(searchParams.get('offset') ?? 0), 0);

  // Supabase 우선 사용
  if (supabase) {
    // dedup을 위해 *넉넉히* 가져온 후 cluster_id 중복 제거. limit*3을 후보 풀로.
    // (최악의 경우 cluster당 평균 3건 누적되어 있어도 limit 만큼 정상 결과 보장)
    const fetchLimit = Math.min(limit * 3 + offset, 300);
    const { data, error, count } = await supabase
      .from('blog_posts')
      .select(
        'trace_id,started_at,ended_at,cluster_id,cluster_category,disclosure_type,impact_direction,angle,est_value,content_excerpt,mirror_url,x_thread_url,telegram_message_id,reward_usdc,reward_views',
        { count: 'exact' },
      )
      .order('started_at', { ascending: false })
      .range(0, fetchLimit - 1);

    if (error) {
      return NextResponse.json({ error: error.message }, { status: 500 });
    }

    const deduped = dedupByCluster((data ?? []) as BlogRow[]);
    const paged = deduped.slice(offset, offset + limit);
    return NextResponse.json({
      data: paged,
      total: deduped.length < fetchLimit ? deduped.length : (count ?? 0),
      limit,
      offset,
    });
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
