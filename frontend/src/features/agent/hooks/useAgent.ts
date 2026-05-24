import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { agentApi } from '../api/agentApi';
import type { AgentStateUpdate } from '@/entities/agent';

export const agentKeys = {
  all: ['agent'] as const,
  health: () => [...agentKeys.all, 'health'] as const,
  stats: () => [...agentKeys.all, 'stats'] as const,
  state: () => [...agentKeys.all, 'state'] as const,
  traces: (limit: number, outcome?: string) =>
    [...agentKeys.all, 'traces', { limit, outcome }] as const,
  trace: (id: string) => [...agentKeys.all, 'trace', id] as const,
  fewShots: () => [...agentKeys.all, 'few_shots'] as const,
};

export function useAgentHealth() {
  return useQuery({
    queryKey: agentKeys.health(),
    queryFn: () => agentApi.health(),
    retry: 1,
    refetchInterval: 30_000,
  });
}

export function useAgentStats() {
  return useQuery({
    queryKey: agentKeys.stats(),
    queryFn: () => agentApi.stats(),
    refetchInterval: 15_000,
    staleTime: 5_000,
  });
}

export function useAgentState() {
  return useQuery({
    queryKey: agentKeys.state(),
    queryFn: () => agentApi.getState(),
    refetchInterval: 10_000,
    staleTime: 3_000,
  });
}

export function useAgentTraces(limit = 20, outcome?: string) {
  return useQuery({
    queryKey: agentKeys.traces(limit, outcome),
    queryFn: () => agentApi.listTraces({ limit, outcome }),
    refetchInterval: 15_000,
  });
}

export function useAgentTrace(traceId: string | null) {
  return useQuery({
    queryKey: traceId ? agentKeys.trace(traceId) : ['agent-trace-null'],
    queryFn: () => (traceId ? agentApi.getTrace(traceId) : null),
    enabled: traceId !== null,
  });
}

export function useAgentFewShots() {
  return useQuery({
    queryKey: agentKeys.fewShots(),
    queryFn: () => agentApi.listFewShots(50),
  });
}

export function useUpdateAgentState() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (update: AgentStateUpdate) => agentApi.updateState(update),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: agentKeys.state() });
      queryClient.invalidateQueries({ queryKey: agentKeys.stats() });
      toast.success('에이전트 상태가 갱신됨');
    },
    onError: (e) => {
      const msg = (e as { message?: string })?.message ?? '상태 갱신 실패';
      toast.error(msg);
    },
  });
}
