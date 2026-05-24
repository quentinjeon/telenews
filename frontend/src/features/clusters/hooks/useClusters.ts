// Cluster hooks — Area 7 intraday extensions appended below existing analytics/trending/admin hooks.
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { clusterApi } from '../api/clusterApi';
import type { ClusterStatus } from '@/entities/cluster';

/**
 * Axios 에러에서 백엔드 메시지 추출 (curation/useCuration 과 동일 패턴)
 */
function extractErrorMessage(error: unknown, fallback: string): string {
  const axErr = error as {
    code?: string;
    response?: { data?: { error?: { message?: string; code?: string } } };
    message?: string;
  };
  if (axErr?.code === 'ECONNABORTED' || /timeout/i.test(axErr?.message ?? '')) {
    return '요청 시간 초과 — 백엔드 작업은 계속 진행 중일 수 있습니다. 잠시 후 새로고침해 결과를 확인하세요.';
  }
  return axErr?.response?.data?.error?.message ?? axErr?.message ?? fallback;
}

export const clusterKeys = {
  all: ['clusters'] as const,
  lists: () => [...clusterKeys.all, 'list'] as const,
  list: (filters: object) => [...clusterKeys.lists(), filters] as const,
  details: () => [...clusterKeys.all, 'detail'] as const,
  detail: (id: number) => [...clusterKeys.details(), id] as const,
  stats: () => [...clusterKeys.all, 'stats'] as const,
  trending: (filters: object) => [...clusterKeys.all, 'trending', filters] as const,
  trendingByCategory: (filters: object) =>
    [...clusterKeys.all, 'trending-by-category', filters] as const,
  analyticsSummary: (windowHours: number) =>
    [...clusterKeys.all, 'analytics', 'summary', windowHours] as const,
  analyticsByCategory: () => [...clusterKeys.all, 'analytics', 'by-category'] as const,
  analyticsTimeline: (windowHours: number, interval: 'DAY' | 'HOUR') =>
    [...clusterKeys.all, 'analytics', 'timeline', windowHours, interval] as const,
};

export function useClusterAnalyticsSummary(windowHours = 24) {
  return useQuery({
    queryKey: clusterKeys.analyticsSummary(windowHours),
    queryFn: () => clusterApi.getAnalyticsSummary(windowHours),
    staleTime: 30_000,
    refetchInterval: 60_000,
  });
}

export function useClusterAnalyticsByCategory() {
  return useQuery({
    queryKey: clusterKeys.analyticsByCategory(),
    queryFn: () => clusterApi.getAnalyticsByCategory(),
    staleTime: 60_000,
  });
}

export function useClusterAnalyticsTimeline(windowHours = 168, interval: 'DAY' | 'HOUR' = 'DAY') {
  return useQuery({
    queryKey: clusterKeys.analyticsTimeline(windowHours, interval),
    queryFn: () => clusterApi.getAnalyticsTimeline(windowHours, interval),
    staleTime: 60_000,
  });
}

export function useTrendingClusters(filters: {
  category?: string;
  windowHours?: number;
  minMembers?: number;
  limit?: number;
}) {
  return useQuery({
    queryKey: clusterKeys.trending(filters),
    queryFn: () => clusterApi.getTrending(filters),
    refetchInterval: 60_000,
    staleTime: 30_000,
  });
}

export function useTrendingByCategory(filters: {
  windowHours?: number;
  minMembers?: number;
  limitPerCategory?: number;
}) {
  return useQuery({
    queryKey: clusterKeys.trendingByCategory(filters),
    queryFn: () => clusterApi.getTrendingByCategory(filters),
    refetchInterval: 60_000,
    staleTime: 30_000,
  });
}

export function usePublicClusterDetail(id: number | null) {
  return useQuery({
    queryKey: id ? clusterKeys.detail(id) : ['public-cluster-detail', 'null'],
    queryFn: () => (id ? clusterApi.getPublicClusterDetail(id) : null),
    enabled: id !== null,
  });
}

export function useClusterIntraday(id: number | null) {
  return useQuery({
    queryKey: id ? [...clusterKeys.detail(id), 'intraday'] : ['cluster-intraday', 'null'],
    queryFn: () => (id ? clusterApi.getClusterIntraday(id) : null),
    enabled: id !== null,
    staleTime: 60_000,
  });
}

export function useClusters(filters: {
  status?: ClusterStatus;
  contentType?: string;
  page?: number;
  size?: number;
}) {
  return useQuery({
    queryKey: clusterKeys.list(filters),
    queryFn: () =>
      clusterApi.getClusters(
        filters.status,
        filters.contentType,
        filters.page ?? 0,
        filters.size ?? 20,
      ),
    refetchInterval: 30_000,
  });
}

export function useClusterDetail(id: number | null) {
  return useQuery({
    queryKey: id ? clusterKeys.detail(id) : ['cluster-detail', 'null'],
    queryFn: () => (id ? clusterApi.getClusterDetail(id) : null),
    enabled: id !== null,
  });
}

export function useClusterStats() {
  return useQuery({
    queryKey: clusterKeys.stats(),
    queryFn: () => clusterApi.getStats(),
    refetchInterval: 30_000,
  });
}

export function usePublishCluster() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (params: { id: number; reviewer: string; note?: string }) =>
      clusterApi.publishCluster(params.id, params.reviewer, params.note),
    onSuccess: (_, vars) => {
      toast.success('클러스터를 발행했습니다');
      queryClient.invalidateQueries({ queryKey: clusterKeys.all });
      queryClient.invalidateQueries({ queryKey: clusterKeys.detail(vars.id) });
    },
    onError: (e) => toast.error(extractErrorMessage(e, '클러스터 발행 실패')),
  });
}

export function useRejectCluster() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (params: { id: number; reviewer: string; reason: string }) =>
      clusterApi.rejectCluster(params.id, params.reviewer, params.reason),
    onSuccess: (_, vars) => {
      toast.success('클러스터를 반려했습니다');
      queryClient.invalidateQueries({ queryKey: clusterKeys.all });
      queryClient.invalidateQueries({ queryKey: clusterKeys.detail(vars.id) });
    },
    onError: (e) => toast.error(extractErrorMessage(e, '클러스터 반려 실패')),
  });
}

/**
 * PENDING_REVIEW 클러스터 전체 발행
 */
export function usePublishAllPendingClusters() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (params: { reviewer: string; note?: string }) =>
      clusterApi.publishAllPending(params.reviewer, params.note),
    onSuccess: (response) => {
      queryClient.invalidateQueries({ queryKey: clusterKeys.all });
      const r = response?.data;
      if (!r) {
        toast.success('전체 발행이 완료되었습니다.');
        return;
      }
      const parts: string[] = [`클러스터 ${r.publishedClusters}건 발행`, `기사 ${r.publishedArticles}건 발행`];
      if (r.skippedClusters > 0) parts.push(`${r.skippedClusters}개 클러스터 건너뜀`);
      if (r.failedClusters > 0) parts.push(`${r.failedClusters}개 클러스터 실패`);
      if (r.publishedClusters > 0) {
        toast.success(`전체 발행 완료: ${parts.join(', ')}`);
      } else {
        toast.warning(`발행할 클러스터가 없습니다.`);
      }
    },
    onError: (e) => toast.error(extractErrorMessage(e, '클러스터 전체 발행 실패')),
  });
}

export function useRunClusterPipeline() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => clusterApi.runPipeline(),
    onSuccess: (response) => {
      const r = response.data!;
      toast.success(
        `파이프라인 실행 완료 — 임베딩: ${r.embedding.succeeded}, 클러스터: ${r.clustering.absorbed + r.clustering.createdNew}, 발행: ${r.publishing.articlesPublished}건`,
      );
      queryClient.invalidateQueries({ queryKey: clusterKeys.all });
    },
    onError: (e) => toast.error(extractErrorMessage(e, '파이프라인 실행 실패')),
  });
}
