import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  CategoryRule,
  CreateRuleRequest,
  UpdateRuleRequest,
  ClassificationResult,
  ArticleThemeResult,
  ClassificationStats,
} from '@/entities/classification';

/**
 * 분류 규칙 관리 API
 */
export const classificationApi = {
  // ===== 규칙 CRUD =====

  /** 전체 규칙 목록 조회 */
  getAllRules: () =>
    apiClient
      .get<ApiResponse<CategoryRule[]>>('/api/v1/admin/classification/rules')
      .then((res) => res.data),

  /** 규칙 상세 조회 */
  getRuleById: (id: number) =>
    apiClient
      .get<ApiResponse<CategoryRule>>(`/api/v1/admin/classification/rules/${id}`)
      .then((res) => res.data),

  /** 테마별 규칙 조회 */
  getRulesByTheme: (themeId: number) =>
    apiClient
      .get<ApiResponse<CategoryRule[]>>(`/api/v1/admin/classification/rules/theme/${themeId}`)
      .then((res) => res.data),

  /** 규칙 생성 */
  createRule: (data: CreateRuleRequest) =>
    apiClient
      .post<ApiResponse<CategoryRule>>('/api/v1/admin/classification/rules', data)
      .then((res) => res.data),

  /** 규칙 수정 */
  updateRule: (id: number, data: UpdateRuleRequest) =>
    apiClient
      .put<ApiResponse<CategoryRule>>(`/api/v1/admin/classification/rules/${id}`, data)
      .then((res) => res.data),

  /** 규칙 삭제 */
  deleteRule: (id: number) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/admin/classification/rules/${id}`)
      .then((res) => res.data),

  /** 규칙 활성/비활성 토글 */
  toggleRule: (id: number) =>
    apiClient
      .patch<ApiResponse<CategoryRule>>(`/api/v1/admin/classification/rules/${id}/toggle`)
      .then((res) => res.data),

  // ===== 분류 실행 =====

  /** 미분류 기사 일괄 분류 (DRAFT 중 분류 안 된 것만) */
  classifyUnclassified: () =>
    apiClient
      .post<ApiResponse<ClassificationResult>>('/api/v1/admin/classification/classify')
      .then((res) => res.data),

  /**
   * 전체 기사 재분류 (백필) — 발행 포함 모든 상태 대상
   * handoff §4.2 followup-cls2 / CLS-004
   */
  reclassifyAll: () =>
    apiClient
      .post<ApiResponse<ClassificationResult>>('/api/v1/admin/classification/reclassify-all')
      .then((res) => res.data),

  /** 단일 기사 분류 */
  classifyArticle: (articleId: number) =>
    apiClient
      .post<ApiResponse<ArticleThemeResult[]>>(`/api/v1/admin/classification/classify/${articleId}`)
      .then((res) => res.data),

  // ===== 통계 =====

  /** 분류 통계 조회 */
  getStats: () =>
    apiClient
      .get<ApiResponse<ClassificationStats>>('/api/v1/admin/classification/stats')
      .then((res) => res.data),
};
