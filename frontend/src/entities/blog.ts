/**
 * Blog 도메인 타입 — agent-serve `/api/agent/blog/posts` 응답 매핑.
 *
 * agent-serve 가 발행한 글(PUBLISHED / PARTIAL_FAIL) 만 공개 노출.
 * AgentTrace 와 필드가 겹치지만 블로그 표면은 별도 타입으로 관리한다.
 */
export type BlogImpactDirection = 'UP' | 'DOWN' | 'NEUTRAL';

export interface BlogPostSummary {
  trace_id: string;
  started_at: string;
  ended_at: string | null;
  cluster_id: number | null;
  cluster_category: string | null;
  disclosure_type: string | null;
  impact_direction: BlogImpactDirection | null;
  angle: string | null;
  est_value: string | null;
  content_excerpt: string | null;
  mirror_url: string | null;
  x_thread_url: string | null;
  telegram_message_id: number | null;
  reward_usdc: string | null;
  reward_views: number | null;
}

export interface BlogPost extends BlogPostSummary {
  content: string;
}

export interface BlogListResponse {
  data: BlogPostSummary[];
  total: number;
  limit: number;
  offset: number;
}

/** UI 라벨 / 색상 — 한국 주식 관례 (UP=빨강, DOWN=파랑) */
export const IMPACT_LABEL: Record<BlogImpactDirection, string> = {
  UP: '상승',
  DOWN: '하락',
  NEUTRAL: '중립',
};

export const IMPACT_COLOR: Record<BlogImpactDirection, string> = {
  UP: 'bg-red-100 text-red-700 border-red-300',
  DOWN: 'bg-blue-100 text-blue-700 border-blue-300',
  NEUTRAL: 'bg-slate-100 text-slate-700 border-slate-300',
};
