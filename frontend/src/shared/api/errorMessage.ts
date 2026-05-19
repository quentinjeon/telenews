import { AxiosError } from 'axios';

interface ApiErrorBody {
  error?: { message?: string };
}

/**
 * 백엔드 ApiResponse.error 의 message 를 안전하게 추출한다.
 */
export function extractErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof AxiosError) {
    const body = error.response?.data as ApiErrorBody | undefined;
    return body?.error?.message ?? fallback;
  }
  return fallback;
}
