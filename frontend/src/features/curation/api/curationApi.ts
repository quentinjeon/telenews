import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type { AdminArticle, CurationQueueResponse, CurationStats } from '@/entities/article';

/**
 * 소스별 상세 수집 결과
 */
export interface SourceDetail {
  sourceId: number;
  sourceName: string;
  collected: number;
  skipped: number;
  error: string | null;
}

/**
 * RSS 수집 결과 타입
 */
export interface CollectionResult {
  sourcesProcessed: number;
  totalCollected: number;
  totalSkipped: number;
  errors: string[];
  /** 소스별 상세 수집 결과 */
  sourceDetails: SourceDetail[];
  /** needsScraping() 필터로 제외된 소스 수 */
  skippedSources: number;
  /** 전체 활성 소스 수 */
  totalActiveSources: number;
  /** 강제 수집 모드 여부 */
  forceCollect: boolean;
}

/**
 * RSS 수집 진행 상황
 */
export interface RssCollectionProgress {
  totalSources: number;
  processedSources: number;
  currentSource: string | null;
}

/**
 * RSS 수집 Job 상태
 */
export type RssJobStatus = 'IDLE' | 'RUNNING' | 'COMPLETED' | 'FAILED';

/**
 * RSS 수집 Job 전체 상태
 */
export interface RssCollectionJob {
  jobId: string | null;
  status: RssJobStatus;
  startedAt: string | null;
  completedAt: string | null;
  progress: RssCollectionProgress;
  result: CollectionResult | null;
  errorMessage: string | null;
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

/**
 * 전체 발행 결과
 */
export interface PublishAllResult {
  published: number;
  skipped: number;
  failed: number;
  errors: string[];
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
  /** 큐레이션 대기 아티클 목록 (contentType 필터 지원) */
  getCurationQueue: (page = 0, size = 20, contentType?: string) =>
    apiClient
      .get<ApiResponse<CurationQueueResponse>>('/api/v1/admin/articles/curation', {
        params: { page, size, ...(contentType ? { contentType } : {}) },
      })
      .then((res) => res.data),

  /** 상태별 아티클 목록 (contentType 필터 지원) */
  getByStatus: (status: string, page = 0, size = 20, contentType?: string) =>
    apiClient
      .get<ApiResponse<CurationQueueResponse>>('/api/v1/admin/articles/by-status', {
        params: { status, page, size, ...(contentType ? { contentType } : {}) },
      })
      .then((res) => res.data),

  /** 큐레이션 통계 (contentType 필터 지원) */
  getCurationStats: (contentType?: string) =>
    apiClient
      .get<ApiResponse<CurationStats>>('/api/v1/admin/articles/stats', {
        params: contentType ? { contentType } : {},
      })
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

  /**
   * 전체 발행 (필터 기반)
   * - status null/'all' = 큐레이션 대기 5단계 전체
   * - contentType null/'all' = 모든 콘텐츠유형
   * - timeout 10분 (수만 건 처리 가능, 백엔드는 페이지 단위 별도 트랜잭션으로 부분 성공 보존)
   */
  publishAll: (status?: string, contentType?: string) =>
    apiClient
      .post<ApiResponse<PublishAllResult>>('/api/v1/admin/articles/publish-all', null, {
        params: {
          ...(status && status !== 'all' ? { status } : {}),
          ...(contentType ? { contentType } : {}),
        },
        timeout: 10 * 60 * 1000,
      })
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

  /** RSS 뉴스 비동기 수집 트리거 (수동 수집 시 force=true로 모든 활성 소스 대상) */
  collectRss: (force = true) =>
    apiClient
      .post<ApiResponse<RssCollectionJob>>(`/api/v1/admin/rss/collect?force=${force}`)
      .then((res) => res.data),

  /** RSS 수집 상태 조회 */
  getRssCollectionStatus: () =>
    apiClient
      .get<ApiResponse<RssCollectionJob>>('/api/v1/admin/rss/collect/status')
      .then((res) => res.data),
};
