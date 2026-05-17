import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { clusterApi } from '../api/clusterApi';
import type { ClusterStatus } from '@/entities/cluster';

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
};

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
    onError: (e: any) => toast.error(e?.message ?? '클러스터 발행 실패'),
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
    onError: (e: any) => toast.error(e?.message ?? '클러스터 반려 실패'),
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
    onError: (e: any) => toast.error(e?.message ?? '파이프라인 실행 실패'),
  });
}
