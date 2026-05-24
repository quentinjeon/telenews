import { apiClient } from '@/shared/api/apiClient';
import type { TrendingCluster } from '@/entities/cluster';
import type { ClusterRankingSettingsMap, PreviewRequest } from '../types';

interface ApiResponseBase<T> {
  data: T;
  success: boolean;
  error?: string;
}

export const clusterRankingApi = {
  getSettings: () =>
    apiClient
      .get<ApiResponseBase<ClusterRankingSettingsMap>>('/api/v1/admin/clusters/ranking/settings')
      .then((r) => r.data.data),

  updateSettings: (settings: ClusterRankingSettingsMap) =>
    apiClient
      .put<ApiResponseBase<ClusterRankingSettingsMap>>('/api/v1/admin/clusters/ranking/settings', {
        settings,
      })
      .then((r) => r.data.data),

  preview: (req: PreviewRequest) =>
    apiClient
      .post<ApiResponseBase<TrendingCluster[]>>('/api/v1/admin/clusters/ranking/preview', req)
      .then((r) => r.data.data),
};
