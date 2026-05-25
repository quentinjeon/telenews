import { apiClient } from "@/shared/api/apiClient";
import type { ApiResponse } from "@/entities/common";

/**
 * Admin · Brief 검수 큐 + 발송 API.
 *
 * Backend: presentation/rest/admin/AdminBriefReviewController.kt
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6b
 */
export type BriefingType =
  | "WHY_MOVED"
  | "SILENT_MOVE"
  | "MORNING_SIGNAL"
  | "WEEKLY_THESIS"
  | "DAILY_DIARY"
  | "WEEKLY_RECAP"
  | "YEARLY_WRAPPED";

export type DeliveryStatus =
  | "DRAFT"
  | "REVIEW_PENDING"
  | "APPROVED"
  | "REJECTED"
  | "SENT"
  | "FAILED";

export interface BriefReviewItem {
  id: number;
  userId: number;
  briefingDate: string;
  briefingType: BriefingType;
  deliveryStatus: DeliveryStatus;
  title: string;
  content: string;
  createdAt: string;
  sentAt: string | null;
}

export interface ApproveResult {
  briefId: number;
  status: string;
  dispatched: boolean;
  dispatchDetail: string | null;
}

export interface ManualClaimRequest {
  token: string;
  chatId: number;
  telegramUsername?: string;
}

export const adminBriefingApi = {
  list: (params: {
    type?: BriefingType;
    status?: DeliveryStatus;
    limit?: number;
  } = {}) => {
    const qs = new URLSearchParams();
    if (params.type) qs.set("type", params.type);
    if (params.status) qs.set("status", params.status);
    if (params.limit != null) qs.set("limit", String(params.limit));
    const tail = qs.toString() ? `?${qs}` : "";
    return apiClient
      .get<ApiResponse<BriefReviewItem[]>>(`/api/v1/admin/briefings${tail}`)
      .then((res) => res.data);
  },

  approve: (id: number, autoDispatch = false) =>
    apiClient
      .post<ApiResponse<ApproveResult>>(
        `/api/v1/admin/briefings/${id}/approve?autoDispatch=${autoDispatch}`,
      )
      .then((res) => res.data),

  reject: (id: number) =>
    apiClient
      .post<ApiResponse<void>>(`/api/v1/admin/briefings/${id}/reject`)
      .then((res) => res.data),

  dispatch: (id: number) =>
    apiClient
      .post<ApiResponse<string>>(`/api/v1/admin/briefings/${id}/dispatch`)
      .then((res) => res.data),

  manualClaim: (req: ManualClaimRequest) =>
    apiClient
      .post<ApiResponse<string>>(`/api/v1/admin/telegram/manual-claim`, req)
      .then((res) => res.data),

  /** Dev-only — Trigger 시뮬레이션 (admin token 필요) */
  simulatePriceMove: (req: {
    userId: number;
    ticker: string;
    changePct: number;
    sigma?: number;
  }) =>
    apiClient
      .post<ApiResponse<unknown>>(
        `/api/v1/admin/briefings/test/price-move`,
        req,
      )
      .then((res) => res.data),
};
