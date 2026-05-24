'use client';

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { clusterRankingApi } from '../api/clusterRankingApi';
import type { ClusterRankingSettingsMap, PreviewRequest } from '../types';

export const rankingKeys = {
  all: ['cluster-ranking'] as const,
  settings: () => [...rankingKeys.all, 'settings'] as const,
  preview: (req: PreviewRequest) => [...rankingKeys.all, 'preview', req] as const,
};

export function useClusterRankingSettings() {
  return useQuery({
    queryKey: rankingKeys.settings(),
    queryFn: () => clusterRankingApi.getSettings(),
    staleTime: 30_000,
  });
}

export function useUpdateClusterRankingSettings() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (settings: ClusterRankingSettingsMap) => clusterRankingApi.updateSettings(settings),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: rankingKeys.all });
    },
  });
}

/** 디바운싱된 미리보기 — 500ms 정지 후 새 요청 */
export function useDebouncedRankingPreview(req: PreviewRequest, delayMs = 500) {
  const [debounced, setDebounced] = useState(req);

  useEffect(() => {
    const t = setTimeout(() => setDebounced(req), delayMs);
    return () => clearTimeout(t);
  }, [JSON.stringify(req), delayMs]);

  return useQuery({
    queryKey: rankingKeys.preview(debounced),
    queryFn: () => clusterRankingApi.preview(debounced),
    enabled: Boolean(debounced.weights && Object.keys(debounced.weights).length > 0),
    staleTime: 0,
  });
}
