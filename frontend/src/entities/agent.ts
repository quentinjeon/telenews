/**
 * Agent Wallet (Python 마이크로서비스) 도메인 타입.
 *
 * 데이터 소스: agent-serve (:8089) read-only API.
 * 별도 마이크로서비스이므로 backend(:8088) 와 무관.
 */

export type AgentOutcome =
  | 'PUBLISHED'
  | 'PARTIAL_FAIL'
  | 'SKIPPED'
  | 'FAILED'
  | 'IN_PROGRESS';

export type ChannelStatus = 'SUCCESS' | 'FAILED' | 'SKIPPED' | 'DISABLED' | null;

export interface AgentHealth {
  status: string;
  mock_mode: boolean;
  chain: string;
}

export interface AgentStats {
  today_published: number;
  daily_limit: number;
  review_fail_streak: number;
  review_fail_kill_streak: number;
  zero_reward_streak: number;
  zero_reward_pause_streak: number;
  balance_floor_usdc: number;
  total_published: number;
  total_skipped: number;
  total_failed: number;
  total_reward_usdc: number;
  few_shots_count: number;
  few_shots_pinned: number;
}

export interface AgentState {
  agent_enabled: boolean;
  publish_mirror: boolean;
  publish_x: boolean;
  publish_telegram: boolean;
  kill_reason: string | null;
  review_fail_streak: number;
  zero_reward_streak: number;
}

export interface AgentStateUpdate {
  agent_enabled?: boolean;
  publish_mirror?: boolean;
  publish_x?: boolean;
  publish_telegram?: boolean;
  reset_review_fail_streak?: boolean;
  reset_zero_reward_streak?: boolean;
}

export interface AgentTrace {
  trace_id: string;
  tick_id: string;
  started_at: string;
  ended_at: string | null;
  outcome: AgentOutcome;
  outcome_detail: string | null;
  cluster_id: number | null;
  cluster_category: string | null;
  disclosure_type: string | null;
  impact_direction: string | null;
  angle: string | null;
  est_value: string | null;
  content_excerpt: string | null;
  mirror_url: string | null;
  mirror_status: ChannelStatus;
  x_status: ChannelStatus;
  telegram_status: ChannelStatus;
  total_gas_usdc: string | null;
  reward_usdc: string | null;
  reward_views: number | null;
}

export interface AgentTraceStep {
  order: number;
  stage: string;
  event: string;
  ts: string;
  payload: Record<string, unknown>;
}

export interface AgentTraceDetail {
  trace: AgentTrace & { content?: string | null };
  steps: AgentTraceStep[];
}

export interface AgentFewShot {
  id: string;
  category: string;
  disclosure_type: string;
  impact_direction: string;
  trace_id: string;
  content: string;
  reward_usdc: number;
  views: number;
  pinned: boolean;
  added_at: string;
}

export interface AgentFewShotsResponse {
  data: AgentFewShot[];
  total: number;
  pinned: number;
  error?: string;
}

export const AGENT_OUTCOME_LABEL: Record<AgentOutcome, string> = {
  PUBLISHED: '발행',
  PARTIAL_FAIL: '일부 실패',
  SKIPPED: '스킵',
  FAILED: '실패',
  IN_PROGRESS: '진행 중',
};

export const AGENT_OUTCOME_COLOR: Record<AgentOutcome, string> = {
  PUBLISHED: 'bg-green-100 text-green-800 border-green-300',
  PARTIAL_FAIL: 'bg-amber-100 text-amber-800 border-amber-300',
  SKIPPED: 'bg-slate-100 text-slate-700 border-slate-300',
  FAILED: 'bg-red-100 text-red-800 border-red-300',
  IN_PROGRESS: 'bg-blue-100 text-blue-800 border-blue-300',
};
