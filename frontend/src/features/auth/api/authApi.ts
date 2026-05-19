import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import type {
  LoginRequest,
  LoginResponse,
  MeResponse,
  RegisterRequest,
} from '@/entities/auth';

/**
 * 인증 API 함수
 */
export const authApi = {
  /** 로그인 (DB 사용자 또는 env-admin) */
  login: (data: LoginRequest) =>
    apiClient
      .post<ApiResponse<LoginResponse>>('/api/v1/auth/login', data)
      .then((res) => res.data),

  /** 회원가입 */
  register: (data: RegisterRequest) =>
    apiClient
      .post<ApiResponse<LoginResponse>>('/api/v1/auth/register', data)
      .then((res) => res.data),

  /** 현재 로그인 사용자 */
  me: () =>
    apiClient
      .get<ApiResponse<MeResponse>>('/api/v1/auth/me')
      .then((res) => res.data),

  /** 토큰 갱신 */
  refresh: (refreshToken: string) =>
    apiClient
      .post<ApiResponse<LoginResponse>>('/api/v1/auth/refresh', { refreshToken })
      .then((res) => res.data),
};
