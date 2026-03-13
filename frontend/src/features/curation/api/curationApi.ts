import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type { AdminArticle, CurationQueueResponse, CurationStats } from '@/entities/article';

/**
 * RSS 수집 결과 타입
 */
export interface CollectionResult {
  sourcesProcessed: number;
  totalCollected: number;
  totalSkipped: number;
  errors: string[];
}

/**
 * 어드민 큐레이션 API 요청/응답 타입
 */
export interface ReviewRequest {
  reviewer: string;
}

export interface RejectRequest {
  reason: string;
  reviewer: string;
}

export interface HoldRequest {
  note?: string;
}

export interface BatchPublishRequest {
  articleIds: number[];
}

export interface EditArticleRequest {
  title?: string;
  summary?: string;
  category?: string;
}

export interface EditorNoteRequest {
  note: string;
}

/**
 * 어드민 큐레이션 API 함수
 */
export const curationApi = {
  /** 큐레이션 대기 아티클 목록 */
  getCurationQueue: (page = 0, size = 20) =>
    apiClient
      .get<ApiResponse<CurationQueueResponse>>('/api/v1/admin/articles/curation', {
        params: { page, size },
      })
      .then((res) => res.data),

  /** 상태별 아티클 목록 */
  getByStatus: (status: string, page = 0, size = 20) =>
    apiClient
      .get<ApiResponse<CurationQueueResponse>>('/api/v1/admin/articles/by-status', {
        params: { status, page, size },
      })
      .then((res) => res.data),

  /** 큐레이션 통계 */
  getCurationStats: () =>
    apiClient
      .get<ApiResponse<CurationStats>>('/api/v1/admin/articles/stats')
      .then((res) => res.data),

  /** 검토 시작 */
  startReview: (id: number, data: ReviewRequest) =>
    apiClient
      .patch<ApiResponse<AdminArticle>>(`/api/v1/admin/articles/${id}/review`, data)
      .then((res) => res.data),

  /** 아티클 발행 */
  publish: (id: number) =>
    apiClient
      .patch<ApiResponse<AdminArticle>>(`/api/v1/admin/articles/${id}/publish`)
      .then((res) => res.data),

  /** 일괄 발행 */
  batchPublish: (data: BatchPublishRequest) =>
    apiClient
      .post<ApiResponse<AdminArticle[]>>('/api/v1/admin/articles/batch-publish', data)
      .then((res) => res.data),

  /** 반려 */
  reject: (id: number, data: RejectRequest) =>
    apiClient
      .patch<ApiResponse<AdminArticle>>(`/api/v1/admin/articles/${id}/reject`, data)
      .then((res) => res.data),

  /** 보류 */
  putOnHold: (id: number, data: HoldRequest) =>
    apiClient
      .patch<ApiResponse<AdminArticle>>(`/api/v1/admin/articles/${id}/hold`, data)
      .then((res) => res.data),

  /** 아티클 편집 */
  editArticle: (id: number, data: EditArticleRequest) =>
    apiClient
      .patch<ApiResponse<AdminArticle>>(`/api/v1/admin/articles/${id}/edit`, data)
      .then((res) => res.data),

  /** 편집자 노트 수정 */
  updateEditorNote: (id: number, data: EditorNoteRequest) =>
    apiClient
      .patch<ApiResponse<AdminArticle>>(`/api/v1/admin/articles/${id}/note`, data)
      .then((res) => res.data),

  /** RSS 뉴스 수동 수집 트리거 */
  collectRss: () =>
    apiClient
      .post<ApiResponse<CollectionResult>>('/api/v1/admin/rss/collect')
      .then((res) => res.data),
};
