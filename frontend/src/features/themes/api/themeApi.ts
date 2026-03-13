import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  Theme,
  CreateThemeRequest,
  UpdateThemeRequest,
  AssignThemesRequest,
  RssValidationResult,
} from '@/entities/theme';

/**
 * 테마 관리 API 함수
 */
export const themeApi = {
  /** 전체 테마 목록 조회 */
  getAll: (activeOnly = false) =>
    apiClient
      .get<ApiResponse<Theme[]>>('/api/v1/admin/themes', {
        params: { activeOnly },
      })
      .then((res) => res.data),

  /** 테마 상세 조회 */
  getById: (id: number) =>
    apiClient
      .get<ApiResponse<Theme>>(`/api/v1/admin/themes/${id}`)
      .then((res) => res.data),

  /** 테마 생성 */
  create: (data: CreateThemeRequest) =>
    apiClient
      .post<ApiResponse<Theme>>('/api/v1/admin/themes', data)
      .then((res) => res.data),

  /** 테마 수정 */
  update: (id: number, data: UpdateThemeRequest) =>
    apiClient
      .put<ApiResponse<Theme>>(`/api/v1/admin/themes/${id}`, data)
      .then((res) => res.data),

  /** 테마 활성/비활성 토글 */
  toggle: (id: number) =>
    apiClient
      .patch<ApiResponse<Theme>>(`/api/v1/admin/themes/${id}/toggle`)
      .then((res) => res.data),

  /** 테마 삭제 */
  delete: (id: number) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/admin/themes/${id}`)
      .then((res) => res.data),

  /** 소스에 매핑된 테마 조회 */
  getBySourceId: (sourceId: number) =>
    apiClient
      .get<ApiResponse<Theme[]>>(`/api/v1/admin/themes/source/${sourceId}`)
      .then((res) => res.data),

  /** 소스에 테마 할당 */
  assignToSource: (sourceId: number, data: AssignThemesRequest) =>
    apiClient
      .put<ApiResponse<void>>(`/api/v1/admin/themes/source/${sourceId}`, data)
      .then((res) => res.data),
};

/**
 * RSS URL 검증 API
 */
export const rssApi = {
  /** RSS URL 유효성 검증 + 미리보기 */
  validate: (url: string) =>
    apiClient
      .post<ApiResponse<RssValidationResult>>('/api/v1/channels/validate-rss', { url })
      .then((res) => res.data),
};
