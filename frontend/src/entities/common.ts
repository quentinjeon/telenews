/**
 * 공통 API 응답 타입 — 백엔드 ApiResponse<T>와 동일
 */
export interface ApiResponse<T> {
  success: boolean;
  data: T | null;
  error: ErrorDetail | null;
  timestamp: string;
}

export interface ErrorDetail {
  code: string;
  message: string;
}

/**
 * 페이지네이션 응답 타입
 */
export interface PaginatedResponse<T> {
  articles: T[];
  totalElements: number;
  totalPages: number;
  currentPage: number;
  size: number;
}
