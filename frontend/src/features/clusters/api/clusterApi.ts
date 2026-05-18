import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  ClusterDetail,
  ClusterPipelineRunResult,
  ClusterStats,
  ClusterStatus,
  ClusterSummary,
  TrendingCluster,
} from '@/entities/cluster';

export interface ClusterListResponse {
  content: ClusterSummary[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

/**
 * 클러스터 전체 발행 결과
 */
export interface ClusterPublishAllResult {
  publishedClusters: number;
  publishedArticles: number;
  skippedClusters: number;
  failedClusters: number;
  errors: string[];
}

export const clusterApi = {
  getClusters: (
    status?: ClusterStatus,
    contentType?: string,
    page = 0,
    size = 20,
    sortBy = 'lastUpdatedAt',
    sortDirection: 'asc' | 'desc' = 'desc',
  ) =>
    apiClient
      .get<ApiResponse<ClusterListResponse>>('/api/v1/admin/clusters', {
        params: { status, contentType, page, size, sortBy, sortDirection },
      })
      .then((res) => res.data),

  getClusterDetail: (id: number) =>
    apiClient
      .get<ApiResponse<ClusterDetail>>(`/api/v1/admin/clusters/${id}`)
      .then((res) => res.data),

  getStats: () =>
    apiClient
      .get<ApiResponse<ClusterStats>>('/api/v1/admin/clusters/stats')
      .then((res) => res.data),

  publishCluster: (id: number, reviewer: string, note?: string) =>
    apiClient
      .post<ApiResponse<ClusterSummary>>(`/api/v1/admin/clusters/${id}/publish`, {
        reviewer,
        note,
      })
      .then((res) => res.data),

  rejectCluster: (id: number, reviewer: string, reason: string) =>
    apiClient
      .post<ApiResponse<ClusterSummary>>(`/api/v1/admin/clusters/${id}/reject`, {
        reviewer,
        reason,
      })
      .then((res) => res.data),

  /**
   * PENDING_REVIEW 상태의 모든 클러스터 일괄 발행
   * - 클러스터 + 발행 가능한 멤버 기사 모두 PUBLISHED 전환
   * - timeout 10분 (수천 클러스터 + 멤버 기사 처리 가능, 백엔드는 페이지 단위 별도 트랜잭션)
   */
  publishAllPending: (reviewer: string, note?: string) =>
    apiClient
      .post<ApiResponse<ClusterPublishAllResult>>(
        '/api/v1/admin/clusters/publish-all',
        { reviewer, note },
        { timeout: 10 * 60 * 1000 },
      )
      .then((res) => res.data),

  runPipeline: (embeddingBatch = 20, clusteringBatch = 50) =>
    apiClient
      .post<ApiResponse<ClusterPipelineRunResult>>(
        '/api/v1/admin/clusters/run-pipeline',
        null,
        {
          params: { embeddingBatch, clusteringBatch },
        },
      )
      .then((res) => res.data),

  /** 공개 — 트렌딩 클러스터 목록 (메인 피드용) */
  getTrending: (params?: {
    category?: string;
    windowHours?: number;
    minMembers?: number;
    limit?: number;
  }) =>
    apiClient
      .get<ApiResponse<TrendingCluster[]>>('/api/v1/clusters/trending', {
        params,
      })
      .then((res) => res.data),

  /** 공개 — 카테고리별 트렌딩 묶음 */
  getTrendingByCategory: (params?: {
    windowHours?: number;
    minMembers?: number;
    limitPerCategory?: number;
  }) =>
    apiClient
      .get<ApiResponse<Record<string, TrendingCluster[]>>>(
        '/api/v1/clusters/trending/by-category',
        { params },
      )
      .then((res) => res.data),

  /** 공개 — 클러스터 상세 (멤버 기사 포함) */
  getPublicClusterDetail: (id: number) =>
    apiClient
      .get<ApiResponse<ClusterDetail>>(`/api/v1/clusters/${id}`)
      .then((res) => res.data),
};
