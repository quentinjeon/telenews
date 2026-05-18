import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  ContentJob,
  ContentJobCreatedResponse,
  ContentJobStatus_,
  CreateLatestNJobRequest,
  CreateManualJobRequest,
  GeneratedContent,
  PreviewSourcesRequest,
  PreviewSourcesResponse,
  SuggestJobTitleRequest,
  SuggestJobTitleResponse,
} from '@/entities/content';

export const contentApi = {
  // ===== 콘텐츠 생성 작업 =====

  /** 작업 목록 조회 */
  getJobs: (page = 0, size = 20) =>
    apiClient
      .get<ApiResponse<ContentJob[]>>('/api/v1/admin/content-jobs', { params: { page, size } })
      .then((res) => res.data),

  /** 작업 상세 조회 */
  getJobById: (id: number) =>
    apiClient
      .get<ApiResponse<ContentJob>>(`/api/v1/admin/content-jobs/${id}`)
      .then((res) => res.data),

  /** 작업 상태 폴링 */
  getJobStatus: (id: number) =>
    apiClient
      .get<ApiResponse<ContentJobStatus_>>(`/api/v1/admin/content-jobs/${id}/status`)
      .then((res) => res.data),

  /** 수동 선택 모드로 작업 시작 */
  createManualJob: (request: CreateManualJobRequest) =>
    apiClient
      .post<ApiResponse<ContentJobCreatedResponse>>('/api/v1/admin/content-jobs/manual', request)
      .then((res) => res.data),

  /** 최신 N개 모드로 작업 시작 */
  createLatestNJob: (request: CreateLatestNJobRequest) =>
    apiClient
      .post<ApiResponse<ContentJobCreatedResponse>>('/api/v1/admin/content-jobs/latest-n', request)
      .then((res) => res.data),

  /** 소스 후보 미리보기 */
  previewSources: (request: PreviewSourcesRequest) =>
    apiClient
      .post<ApiResponse<PreviewSourcesResponse>>('/api/v1/admin/content-jobs/preview-sources', request)
      .then((res) => res.data),

  /**
   * 작업 제목 AI 추천 (소스 기반)
   * PRD 20260518-content-make-prompt-control-prd.md F3
   */
  suggestTitle: (request: SuggestJobTitleRequest) =>
    apiClient
      .post<ApiResponse<SuggestJobTitleResponse>>('/api/v1/admin/content-jobs/suggest-title', request)
      .then((res) => res.data),

  // ===== 생성된 콘텐츠 =====

  /** 콘텐츠 목록 조회 */
  getContents: (page = 0, size = 20, status?: string) =>
    apiClient
      .get<ApiResponse<GeneratedContent[]>>('/api/v1/admin/generated-contents', {
        params: { page, size, ...(status && { status }) },
      })
      .then((res) => res.data),

  /** 콘텐츠 상세 조회 */
  getContentById: (id: number) =>
    apiClient
      .get<ApiResponse<GeneratedContent>>(`/api/v1/admin/generated-contents/${id}`)
      .then((res) => res.data),

  /** 콘텐츠 수정 */
  editContent: (id: number, editedBody: string) =>
    apiClient
      .put<ApiResponse<GeneratedContent>>(`/api/v1/admin/generated-contents/${id}`, { editedBody })
      .then((res) => res.data),

  /** 콘텐츠 승인 */
  approveContent: (id: number) =>
    apiClient
      .post<ApiResponse<GeneratedContent>>(`/api/v1/admin/generated-contents/${id}/approve`)
      .then((res) => res.data),

  /** 콘텐츠 반려 */
  rejectContent: (id: number, reason: string) =>
    apiClient
      .post<ApiResponse<GeneratedContent>>(`/api/v1/admin/generated-contents/${id}/reject`, { reason })
      .then((res) => res.data),

  /**
   * 콘텐츠 Soft Delete
   * PRD 20260518-content-make-stabilization-prd.md F5:
   *   백엔드는 `deleted_at` 타임스탬프로 Soft Delete 적용 — 복구는 DB SQL 로만 가능.
   */
  deleteContent: (id: number) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/admin/generated-contents/${id}`)
      .then((res) => res.data),
};
