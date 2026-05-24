import axios from 'axios';
import type {
  AgentFewShotsResponse,
  AgentHealth,
  AgentState,
  AgentStateUpdate,
  AgentStats,
  AgentTrace,
  AgentTraceDetail,
} from '@/entities/agent';

/**
 * agent-wallet (Python 마이크로서비스) 클라이언트.
 *
 * 브라우저 → /api/agent/*  (Next.js route handler proxy)
 *          → AGENT_SERVE_URL/api/agent/*  (서버사이드 env, 비공개)
 */
const agentClient = axios.create({
  baseURL: '',          // 상대 경로 — Next.js /api/agent/* proxy 사용
  timeout: 5_000,
  headers: { 'Content-Type': 'application/json' },
});

export const agentApi = {
  health: () => agentClient.get<AgentHealth>('/api/agent/health').then((r) => r.data),

  stats: () => agentClient.get<AgentStats>('/api/agent/stats').then((r) => r.data),

  getState: () => agentClient.get<AgentState>('/api/agent/state').then((r) => r.data),

  updateState: (update: AgentStateUpdate) =>
    agentClient.post<AgentState>('/api/agent/state', update).then((r) => r.data),

  listTraces: (params?: { limit?: number; outcome?: string }) =>
    agentClient
      .get<{ data: AgentTrace[] }>('/api/agent/traces', { params })
      .then((r) => r.data),

  getTrace: (traceId: string) =>
    agentClient
      .get<{ data: AgentTraceDetail }>(`/api/agent/traces/${traceId}`)
      .then((r) => r.data.data),

  listFewShots: (limit = 50) =>
    agentClient
      .get<AgentFewShotsResponse>('/api/agent/few_shots', { params: { limit } })
      .then((r) => r.data),
};
