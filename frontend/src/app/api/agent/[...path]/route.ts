/**
 * agent-serve proxy — /api/agent/* 요청을 서버사이드에서 AGENT_SERVE_URL 로 포워딩.
 *
 * 보안:
 *   - AGENT_SERVE_URL 은 서버사이드 전용 env (NEXT_PUBLIC_ 없음) → 브라우저에 노출 안 됨.
 *   - agent-serve 를 인터넷에 직접 공개하지 않아도 됨 (private network / VPN 뒤).
 *
 * 환경변수:
 *   AGENT_SERVE_URL   agent-serve 주소 (기본: http://localhost:8089)
 */
import { NextRequest, NextResponse } from 'next/server';

const AGENT_SERVE_URL =
  process.env.AGENT_SERVE_URL || 'http://localhost:8089';

type RouteContext = { params: Promise<{ path: string[] }> };

async function proxy(req: NextRequest, ctx: RouteContext): Promise<NextResponse> {
  const { path } = await ctx.params;
  const segment = path.join('/');
  const targetUrl = `${AGENT_SERVE_URL}/api/agent/${segment}${req.nextUrl.search}`;

  const init: RequestInit = {
    method: req.method,
    headers: { 'Content-Type': 'application/json' },
    cache: 'no-store',
  };

  if (req.method !== 'GET' && req.method !== 'HEAD') {
    init.body = await req.text();
  }

  try {
    const upstream = await fetch(targetUrl, init);
    const json = await upstream.json();
    return NextResponse.json(json, { status: upstream.status });
  } catch {
    return NextResponse.json(
      { error: 'agent-serve unreachable', detail: targetUrl },
      { status: 502 },
    );
  }
}

export const GET = proxy;
export const POST = proxy;
