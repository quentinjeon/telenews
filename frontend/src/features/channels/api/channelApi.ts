import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type { Channel, CreateChannelRequest, UpdateChannelRequest } from '@/entities/channel';

/**
 * 텔레그램 채널 API 함수
 */
export const channelApi = {
  /** 전체 채널 목록 조회 */
  getAll: () =>
    apiClient
      .get<ApiResponse<Channel[]>>('/api/v1/channels')
      .then((res) => res.data),

  /** 채널 상세 조회 */
  getById: (id: number) =>
    apiClient
      .get<ApiResponse<Channel>>(`/api/v1/channels/${id}`)
      .then((res) => res.data),

  /** 새 채널 등록 */
  create: (data: CreateChannelRequest) =>
    apiClient
      .post<ApiResponse<Channel>>('/api/v1/channels', data)
      .then((res) => res.data),

  /** 채널 정보 수정 */
  update: (id: number, data: UpdateChannelRequest) =>
    apiClient
      .put<ApiResponse<Channel>>(`/api/v1/channels/${id}`, data)
      .then((res) => res.data),

  /** 채널 활성화 */
  activate: (id: number) =>
    apiClient
      .patch<ApiResponse<Channel>>(`/api/v1/channels/${id}/activate`)
      .then((res) => res.data),

  /** 채널 비활성화 */
  deactivate: (id: number) =>
    apiClient
      .patch<ApiResponse<Channel>>(`/api/v1/channels/${id}/deactivate`)
      .then((res) => res.data),

  /** 채널 삭제 */
  delete: (id: number) =>
    apiClient
      .delete<ApiResponse<void>>(`/api/v1/channels/${id}`)
      .then((res) => res.data),
};
