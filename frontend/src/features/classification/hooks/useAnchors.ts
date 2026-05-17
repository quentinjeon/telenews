import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { anchorApi, type UpdateAnchorRequest } from '../api/anchorApi';

export const anchorKeys = {
  all: ['category-anchors'] as const,
  list: () => [...anchorKeys.all, 'list'] as const,
  detail: (cat: string) => [...anchorKeys.all, 'detail', cat] as const,
  stats: () => [...anchorKeys.all, 'stats'] as const,
};

export const useAnchorList = () =>
  useQuery({
    queryKey: anchorKeys.list(),
    queryFn: () => anchorApi.list(),
    refetchInterval: 30_000,
  });

export const useAnchorStats = () =>
  useQuery({
    queryKey: anchorKeys.stats(),
    queryFn: () => anchorApi.stats(),
    refetchInterval: 30_000,
  });

export const useUpdateAnchor = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ category, body }: { category: string; body: UpdateAnchorRequest }) =>
      anchorApi.update(category, body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: anchorKeys.all });
    },
  });
};

export const useReembedAll = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => anchorApi.reembedAll(),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: anchorKeys.all });
    },
  });
};

export const useReclassify = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (limit: number = 5000) => anchorApi.reclassify(limit),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: anchorKeys.stats() });
    },
  });
};
