'use client';

import { useMutation } from '@tanstack/react-query';
import { authApi } from '../api/authApi';
import { useAuthStore } from '../stores/authStore';
import type { LoginRequest } from '@/entities/auth';
import { toast } from 'sonner';
import { useRouter } from 'next/navigation';

/** 로그인 */
export const useLogin = () => {
  const { setAuth } = useAuthStore();
  const router = useRouter();

  return useMutation({
    mutationFn: (data: LoginRequest) => authApi.login(data),
    onSuccess: (response) => {
      if (response.success && response.data) {
        setAuth({
          accessToken: response.data.accessToken,
          refreshToken: response.data.refreshToken,
          username: response.data.username,
          role: response.data.role,
          userId: response.data.userId ?? null,
        });
        toast.success('로그인 성공');
        // ADMIN → 어드민 대시보드, 일반 USER → 개인화 페이지
        const destination =
          response.data.role === 'ADMIN' ? '/dashboard' : '/me/watchlist';
        router.push(destination);
      } else {
        toast.error(response.error?.message ?? '로그인 실패');
      }
    },
    onError: (error: any) => {
      const message =
        error?.response?.data?.error?.message ?? '로그인에 실패했습니다.';
      toast.error(message);
    },
  });
};

/** 로그아웃 */
export const useLogout = () => {
  const { clearAuth } = useAuthStore();
  const router = useRouter();

  return () => {
    clearAuth();
    toast.success('로그아웃 되었습니다.');
    router.push('/');
  };
};

/** 토큰 갱신 */
export const useRefreshToken = () => {
  const { refreshToken, setAuth, clearAuth } = useAuthStore();

  return useMutation({
    mutationFn: () => {
      if (!refreshToken) throw new Error('No refresh token');
      return authApi.refresh(refreshToken);
    },
    onSuccess: (response) => {
      if (response.success && response.data) {
        setAuth({
          accessToken: response.data.accessToken,
          refreshToken: response.data.refreshToken,
          username: response.data.username,
          role: response.data.role,
          userId: response.data.userId ?? null,
        });
      } else {
        clearAuth();
      }
    },
    onError: () => {
      clearAuth();
    },
  });
};
