import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  Article,
  ArticleListResponse,
  ArticleSearchQuery,
  ArticleSortOption,
  ContentType,
} from '@/entities/article';

export interface ArticleViewResult {
  articleId: number;
  viewCount: number;
  isFirstView: boolean;
}

/**
 * 뉴스 아티클 API 함수
 */
export const articleApi = {
  /** 발행된 뉴스 목록 조회 (페이지네이션 + 카테고리/콘텐츠 타입 필터 + 정렬) */
  getList: (
    page = 0,
    size = 20,
    category?: string,
    contentType?: ContentType,
    sort: ArticleSortOption = 'latest',
  ) =>
    apiClient
      .get<ApiResponse<ArticleListResponse>>('/api/v1/articles', {
        params: {
          page,
          size,
          sort,
          ...(category && { category }),
          ...(contentType && { contentType }),
        },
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

  /** 기사 열람 기록 */
  recordView: (
    id: number,
    viewerId: string,
    referrer?: string,
  ) =>
    apiClient
      .post<ApiResponse<ArticleViewResult>>(`/api/v1/articles/${id}/view`, {
        viewerId,
        viewerType: 'ANONYMOUS',
        referrer,
      })
      .then((res) => res.data),
};
