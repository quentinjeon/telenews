/**
 * 인증 관련 도메인 타입
 */

/** 로그인 요청 */
export interface LoginRequest {
  username: string;
  password: string;
}

/** 회원가입 요청 */
export interface RegisterRequest {
  username: string;
  password: string;
  email?: string;
  displayName?: string;
}

/** 로그인 응답 */
export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  username: string;
  role: string;
  userId?: number | null;
}

/** /auth/me 응답 */
export interface MeResponse {
  userId: number | null;
  username: string;
  role: string;
}

/** 인증 상태 */
export interface AuthState {
  isAuthenticated: boolean;
  username: string | null;
  role: string | null;
  userId: number | null;
  accessToken: string | null;
  refreshToken: string | null;
}
