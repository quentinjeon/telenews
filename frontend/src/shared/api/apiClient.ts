import axios from 'axios';

/**
 * Axios 인스턴스 — 백엔드 REST API 통신용
 */
/**
 * baseURL 결정 로직:
 * 1. NEXT_PUBLIC_API_BASE_URL 환경변수가 있으면 사용 (프로덕션)
 * 2. 없으면 빈 문자열 → Next.js rewrites 프록시 사용 (/api/* → localhost:8080/api/*)
 *    이렇게 하면 같은 오리진이므로 CORS 문제 없음
 */
export const apiClient = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_BASE_URL || '',
  timeout: 10_000,
  headers: {
    'Content-Type': 'application/json',
  },
});

/**
 * localStorage에서 auth 상태 가져오기
 * - Zustand persist 미들웨어가 저장한 형태
 */
function getAuthFromStorage(): {
  accessToken: string | null;
  refreshToken: string | null;
} {
  if (typeof window === 'undefined') return { accessToken: null, refreshToken: null };
  try {
    const raw = localStorage.getItem('telenews-auth');
    if (!raw) return { accessToken: null, refreshToken: null };
    const parsed = JSON.parse(raw);
    return {
      accessToken: parsed.state?.accessToken ?? null,
      refreshToken: parsed.state?.refreshToken ?? null,
    };
  } catch {
    return { accessToken: null, refreshToken: null };
  }
}

// 요청 인터셉터 — JWT 토큰 자동 주입
apiClient.interceptors.request.use(
  (config) => {
    const { accessToken } = getAuthFromStorage();
    if (accessToken) {
      config.headers.Authorization = `Bearer ${accessToken}`;
    }
    return config;
  },
  (error) => Promise.reject(error),
);

// 응답 인터셉터 — 에러 핸들링 + 토큰 갱신
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const status = error.response?.status;

    // 401 Unauthorized → 리프레시 토큰으로 재시도
    if (status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      const { refreshToken } = getAuthFromStorage();
      if (refreshToken) {
        try {
          const res = await axios.post(
            `${apiClient.defaults.baseURL}/api/v1/auth/refresh`,
            { refreshToken },
          );

          if (res.data?.success && res.data?.data) {
            const newAuth = res.data.data;
            // Zustand persist 스토어에 저장
            const raw = localStorage.getItem('telenews-auth');
            if (raw) {
              const parsed = JSON.parse(raw);
              parsed.state = {
                ...parsed.state,
                accessToken: newAuth.accessToken,
                refreshToken: newAuth.refreshToken,
              };
              localStorage.setItem('telenews-auth', JSON.stringify(parsed));
            }

            // 원래 요청 재시도
            originalRequest.headers.Authorization = `Bearer ${newAuth.accessToken}`;
            return apiClient(originalRequest);
          }
        } catch {
          // 리프레시 실패 → 로그아웃
          localStorage.removeItem('telenews-auth');
          if (typeof window !== 'undefined') {
            window.location.href = '/login';
          }
        }
      } else {
        // refreshToken 없음 → 로그인 페이지로 이동
        if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }
    }

    // 403 Forbidden → 권한 없음 (로그인 안 됐거나 권한 부족)
    if (status === 403) {
      const { accessToken } = getAuthFromStorage();
      if (!accessToken && typeof window !== 'undefined' && window.location.pathname !== '/login') {
        // 토큰 없이 admin API 호출한 경우 → 로그인 페이지로 이동
        window.location.href = '/login';
      }
    }

    return Promise.reject(error);
  },
);
