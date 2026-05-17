import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';

export interface CategoryAnchor {
  id: number | null;
  category: string;
  displayName: string;
  anchorText: string;
  embeddingStatus: 'PENDING' | 'COMPLETED' | 'FAILED';
  embeddedAt: string | null;
  keywordWeight: number;
  embeddingWeight: number;
  sourceWeight: number;
  aiWeight: number;
  isActive: boolean;
  updatedAt: string;
  embeddingDimensions: number | null;
}

export interface UpdateAnchorRequest {
  anchorText?: string;
  keywordWeight?: number;
  embeddingWeight?: number;
  sourceWeight?: number;
  aiWeight?: number;
  isActive?: boolean;
}

export interface CategoryScore {
  category: string;
  displayName: string;
  keywordScore: number;
  embeddingScore: number;
  sourceScore: number;
  aiScore: number;
  totalScore: number;
  rankPosition: number;
}

export interface HybridReclassifyResponse {
  totalProcessed: number;
  classified: number;
  lowConfidenceOrOthers: number;
  skipped: number;
}

export interface CategoryStat {
  category: string;
  displayName: string;
  count: number;
  avgConfidence: number;
  percentage: number;
}

export interface HybridClassificationStatsResponse {
  totalArticles: number;
  classifiedHybrid: number;
  classifiedRule: number;
  classifiedAi: number;
  notClassified: number;
  avgConfidence: number;
  categoryDistribution: CategoryStat[];
}

export const anchorApi = {
  list: () =>
    apiClient
      .get<ApiResponse<CategoryAnchor[]>>('/api/v1/admin/category-anchors')
      .then((res) => res.data.data ?? []),

  get: (category: string) =>
    apiClient
      .get<ApiResponse<CategoryAnchor>>(`/api/v1/admin/category-anchors/${category}`)
      .then((res) => res.data.data),

  update: (category: string, body: UpdateAnchorRequest) =>
    apiClient
      .put<ApiResponse<CategoryAnchor>>(`/api/v1/admin/category-anchors/${category}`, body)
      .then((res) => res.data.data),

  reembedAll: () =>
    apiClient
      .post<ApiResponse<Record<string, number>>>('/api/v1/admin/category-anchors/reembed-all')
      .then((res) => res.data.data),

  reclassify: (limit = 5000) =>
    apiClient
      .post<ApiResponse<HybridReclassifyResponse>>(
        `/api/v1/admin/category-anchors/reclassify?limit=${limit}`,
      )
      .then((res) => res.data.data),

  articleScores: (articleId: number) =>
    apiClient
      .get<ApiResponse<CategoryScore[]>>(
        `/api/v1/admin/category-anchors/articles/${articleId}/scores`,
      )
      .then((res) => res.data.data ?? []),

  stats: () =>
    apiClient
      .get<ApiResponse<HybridClassificationStatsResponse>>('/api/v1/admin/category-anchors/stats')
      .then((res) => res.data.data),
};
