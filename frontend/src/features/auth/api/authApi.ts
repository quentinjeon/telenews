import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type { LoginRequest, LoginResponse } from '@/entities/auth';

/**
 * 인증 API 함수
 */
export const authApi = {
  /** 관리자 로그인 */
  login: (data: LoginRequest) =>
    apiClient
      .post<ApiResponse<LoginResponse>>('/api/v1/auth/login', data)
      .then((res) => res.data),

  /** 토큰 갱신 */
  refresh: (refreshToken: string) =>
    apiClient
      .post<ApiResponse<LoginResponse>>('/api/v1/auth/refresh', { refreshToken })
      .then((res) => res.data),
};
