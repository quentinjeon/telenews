import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  Channel,
  CreateChannelRequest,
  CreateNewsOutletRequest,
  UpdateChannelRequest,
  UpdateLicensePolicyRequest,
} from '@/entities/channel';

/**
 * 채널/뉴스소스 API 함수
 */
export const channelApi = {
  /** 전체 채널/소스 목록 조회 */
  getAll: (sourceType?: string) =>
    apiClient
      .get<ApiResponse<Channel[]>>('/api/v1/channels', {
        params: sourceType ? { sourceType } : undefined,
      })
      .then((res) => res.data),

  /** 채널/소스 상세 조회 */
  getById: (id: number) =>
    apiClient
      .get<ApiResponse<Channel>>(`/api/v1/channels/${id}`)
      .then((res) => res.data),

  /** 텔레그램 채널 등록 */
  create: (data: CreateChannelRequest) =>
    apiClient
      .post<ApiResponse<Channel>>('/api/v1/channels', data)
      .then((res) => res.data),

  /** 신문사/RSS 소스 등록 */
  createNewsOutlet: (data: CreateNewsOutletRequest) =>
    apiClient
      .post<ApiResponse<Channel>>('/api/v1/channels/news-outlets', data)
      .then((res) => res.data),

  /** 채널/소스 정보 수정 */
  update: (id: number, data: UpdateChannelRequest) =>
    apiClient
      .put<ApiResponse<Channel>>(`/api/v1/channels/${id}`, data)
      .then((res) => res.data),

  /** 채널/소스 활성화 */
  activate: (id: number) =>
    apiClient
      .patch<ApiResponse<Channel>>(`/api/v1/channels/${id}/activate`)
      .then((res) => res.data),

  /** 채널/소스 비활성화 */
  deactivate: (id: number) =>
    apiClient
      .patch<ApiResponse<Channel>>(`/api/v1/channels/${id}/deactivate`)
      .then((res) => res.data),

  /** 채널/소스 삭제 */
  delete: (id: number) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/channels/${id}`)
      .then((res) => res.data),

  /** 채널 저작권 라이선스 정책 변경 */
  updateLicensePolicy: (id: number, data: UpdateLicensePolicyRequest) =>
    apiClient
      .put<ApiResponse<Channel>>(`/api/v1/channels/${id}/license-policy`, data)
      .then((res) => res.data),
};
