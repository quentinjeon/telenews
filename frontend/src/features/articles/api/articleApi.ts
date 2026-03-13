import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type { Article, ArticleListResponse, ArticleSearchQuery } from '@/entities/article';

/**
 * 뉴스 아티클 API 함수
 */
export const articleApi = {
  /** 발행된 뉴스 목록 조회 (페이지네이션) */
  getList: (page = 0, size = 20) =>
    apiClient
      .get<ApiResponse<ArticleListResponse>>('/api/v1/articles', {
        params: { page, size },
      })
      .then((res) => res.data),

  /** 뉴스 상세 조회 */
  getById: (id: number) =>
    apiClient
      .get<ApiResponse<Article>>(`/api/v1/articles/${id}`)
      .then((res) => res.data),

  /** 뉴스 검색 */
  search: (query: ArticleSearchQuery) =>
    apiClient
      .get<ApiResponse<ArticleListResponse>>('/api/v1/articles/search', {
        params: query,
      })
      .then((res) => res.data),
};
