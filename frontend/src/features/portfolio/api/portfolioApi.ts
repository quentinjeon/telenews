import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  AddPositionRequest,
  PortfolioItem,
  ReducePositionRequest,
} from '@/entities/user';

export const portfolioApi = {
  list: () =>
    apiClient
      .get<ApiResponse<PortfolioItem[]>>('/api/v1/users/me/portfolio')
      .then((res) => res.data),

  addPosition: (request: AddPositionRequest) =>
    apiClient
      .post<ApiResponse<PortfolioItem>>('/api/v1/users/me/portfolio', request)
      .then((res) => res.data),

  reducePosition: (stockCode: string, request: ReducePositionRequest) =>
    apiClient
      .post<ApiResponse<PortfolioItem | null>>(
        `/api/v1/users/me/portfolio/${stockCode}/reduce`,
        request,
      )
      .then((res) => res.data),

  remove: (stockCode: string) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/users/me/portfolio/${stockCode}`)
      .then((res) => res.data),
};
