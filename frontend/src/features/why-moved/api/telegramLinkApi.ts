import { apiClient } from "@/shared/api/apiClient";
import type { ApiResponse } from "@/entities/common";

/**
 * User Telegram link API.
 *
 * Backend: presentation/rest/user/UserTelegramLinkController.kt
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3
 */

export interface CreateLinkResponse {
  token: string;
  deepLink: string;
  expiresAt: string;
}

export interface LinkStatusResponse {
  linked: boolean;
  telegramUsername: string | null;
  linkedAt: string | null;
}

export const telegramLinkApi = {
  create: () =>
    apiClient
      .post<ApiResponse<CreateLinkResponse>>(
        `/api/v1/users/me/telegram/link`,
      )
      .then((res) => res.data),

  status: () =>
    apiClient
      .get<ApiResponse<LinkStatusResponse>>(
        `/api/v1/users/me/telegram/status`,
      )
      .then((res) => res.data),
};
