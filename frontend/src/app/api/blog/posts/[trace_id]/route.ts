/**
 * GET /api/blog/posts/{trace_id}
 *
 * Supabase 우선 → agent-serve fallback
 */
import { NextRequest, NextResponse } from 'next/server';
import { supabase } from '@/lib/supabase';

const AGENT_SERVE_URL = process.env.AGENT_SERVE_URL || 'http://localhost:8089';

type RouteContext = { params: Promise<{ trace_id: string }> };

export async function GET(_req: NextRequest, ctx: RouteContext): Promise<NextResponse> {
  const { trace_id } = await ctx.params;

  if (supabase) {
    const { data, error } = await supabase
      .from('blog_posts')
      .select('*')
      .eq('trace_id', trace_id)
      .single();

    if (error) {
      const status = error.code === 'PGRST116' ? 404 : 500;
      return NextResponse.json({ error: error.message }, { status });
    }
    return NextResponse.json({ data });
  }

  // Fallback: agent-serve
  try {
    const res = await fetch(
      `${AGENT_SERVE_URL}/api/agent/blog/posts/${encodeURIComponent(trace_id)}`,
      { cache: 'no-store' },
    );
    const json = await res.json();
    return NextResponse.json(json, { status: res.status });
  } catch {
    return NextResponse.json({ error: 'agent-serve unreachable' }, { status: 502 });
  }
}
