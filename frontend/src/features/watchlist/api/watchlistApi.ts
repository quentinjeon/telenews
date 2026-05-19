import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  AddWatchlistRequest,
  UpdateWatchlistRequest,
  WatchlistItem,
} from '@/entities/user';

export const watchlistApi = {
  list: () =>
    apiClient
      .get<ApiResponse<WatchlistItem[]>>('/api/v1/users/me/watchlist')
      .then((res) => res.data),

  add: (request: AddWatchlistRequest) =>
    apiClient
      .post<ApiResponse<WatchlistItem>>('/api/v1/users/me/watchlist', request)
      .then((res) => res.data),

  update: (stockCode: string, request: UpdateWatchlistRequest) =>
    apiClient
      .patch<ApiResponse<WatchlistItem>>(`/api/v1/users/me/watchlist/${stockCode}`, request)
      .then((res) => res.data),

  remove: (stockCode: string) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/users/me/watchlist/${stockCode}`)
      .then((res) => res.data),
};
