import type { BlogListResponse, BlogPost } from '@/entities/blog';

/**
 * 블로그 API 클라이언트 — Next.js /api/agent/* proxy 경유.
 *
 * 브라우저 → /api/agent/blog/posts  (Next.js route handler)
 *          → AGENT_SERVE_URL/api/agent/blog/posts  (서버사이드, env 비공개)
 *
 * NEXT_PUBLIC_AGENT_BASE_URL 을 더 이상 쓰지 않음.
 */
async function getJson<T>(path: string): Promise<T> {
  const res = await fetch(path, {
    headers: { 'Content-Type': 'application/json' },
    cache: 'no-store',
  });
  if (!res.ok) {
    const err = new Error(`HTTP ${res.status}`) as Error & {
      response?: { status: number };
    };
    err.response = { status: res.status };
    throw err;
  }
  return (await res.json()) as T;
}

export const blogApi = {
  list: (limit = 20, offset = 0) =>
    getJson<BlogListResponse>(`/api/agent/blog/posts?limit=${limit}&offset=${offset}`),

  get: (traceId: string) =>
    getJson<{ data: BlogPost }>(`/api/agent/blog/posts/${encodeURIComponent(traceId)}`).then(
      (r) => r.data,
    ),
};

