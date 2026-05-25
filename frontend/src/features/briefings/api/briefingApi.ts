import { apiClient } from "@/shared/api/apiClient";
import type { ApiResponse } from "@/entities/common";

/**
 * GET /api/v1/users/me/briefings — 본인 인박스 (백엔드 JWT user_id 강제).
 * GET /api/v1/users/me/briefings/{id} — 단건 (본인 brief 만).
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D7
 */
export interface BriefInboxItem {
  id: number;
  briefingDate: string; // ISO date
  briefingType:
    | "WHY_MOVED"
    | "SILENT_MOVE"
    | "MORNING_SIGNAL"
    | "WEEKLY_THESIS"
    | "DAILY_DIARY"
    | "WEEKLY_RECAP"
    | "YEARLY_WRAPPED";
  deliveryStatus:
    | "DRAFT"
    | "REVIEW_PENDING"
    | "APPROVED"
    | "REJECTED"
    | "SENT"
    | "FAILED";
  title: string;
  content: string;
  shareToken: string | null;
  sentAt: string | null;
  createdAt: string;
}

export const briefingApi = {
  list: (limit = 20) =>
    apiClient
      .get<ApiResponse<BriefInboxItem[]>>(
        `/api/v1/users/me/briefings?limit=${limit}`,
      )
      .then((res) => res.data),

  getById: (id: number) =>
    apiClient
      .get<ApiResponse<BriefInboxItem>>(`/api/v1/users/me/briefings/${id}`)
      .then((res) => res.data),
};
