import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type { DecisionRecord, RecordDecisionRequest } from '@/entities/user';

export const decisionsApi = {
  list: (limit: number = 50) =>
    apiClient
      .get<ApiResponse<DecisionRecord[]>>('/api/v1/users/me/decisions', {
        params: { limit },
      })
      .then((res) => res.data),

  listByStock: (stockCode: string) =>
    apiClient
      .get<ApiResponse<DecisionRecord[]>>(
        `/api/v1/users/me/decisions/stock/${stockCode}`,
      )
      .then((res) => res.data),

  record: (request: RecordDecisionRequest) =>
    apiClient
      .post<ApiResponse<DecisionRecord>>('/api/v1/users/me/decisions', request)
      .then((res) => res.data),
};
