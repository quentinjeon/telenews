import { apiClient } from "@/shared/api/apiClient";
import type { ApiResponse } from "@/entities/common";

/**
 * Public stocks search API.
 *
 *   GET /api/v1/stocks?query=삼성 — name/code prefix search
 *   GET /api/v1/stocks?market=KOSPI — by market
 *   GET /api/v1/stocks — all active
 *
 * Backend: presentation/rest/stock/StockController.kt
 */
export interface StockListItem {
  id: number;
  code: string;
  name: string;
  market: string;
  marketDisplayName: string;
  sector?: string | null;
}

export const stocksApi = {
  search: (query: string) =>
    apiClient
      .get<ApiResponse<StockListItem[]>>(
        `/api/v1/stocks?query=${encodeURIComponent(query)}`,
      )
      .then((res) => res.data),

  list: () =>
    apiClient
      .get<ApiResponse<StockListItem[]>>(`/api/v1/stocks`)
      .then((res) => res.data),
};
