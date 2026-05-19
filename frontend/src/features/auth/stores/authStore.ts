'use client';

import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { AuthState } from '@/entities/auth';

interface AuthStore extends AuthState {
  /** 로그인 성공 시 상태 업데이트 */
  setAuth: (data: {
    accessToken: string;
    refreshToken: string;
    username: string;
    role: string;
    userId?: number | null;
  }) => void;

  /** 로그아웃 */
  clearAuth: () => void;

  /** Access Token 갱신 */
  setAccessToken: (token: string) => void;
}

const initialState: AuthState = {
  isAuthenticated: false,
  username: null,
  role: null,
  userId: null,
  accessToken: null,
  refreshToken: null,
};

export const useAuthStore = create<AuthStore>()(
  persist(
    (set) => ({
      ...initialState,

      setAuth: ({ accessToken, refreshToken, username, role, userId }) =>
        set({
          isAuthenticated: true,
          accessToken,
          refreshToken,
          username,
          role,
          userId: userId ?? null,
        }),

      clearAuth: () => set(initialState),

      setAccessToken: (token) => set({ accessToken: token }),
    }),
    {
      name: 'telenews-auth',
      version: 2,
      partialize: (state) => ({
        accessToken: state.accessToken,
        refreshToken: state.refreshToken,
        username: state.username,
        role: state.role,
        userId: state.userId,
        isAuthenticated: state.isAuthenticated,
      }),
      migrate: (persisted, _version) => {
        const p = (persisted ?? {}) as Partial<AuthState>;
        return {
          ...initialState,
          ...p,
          userId: p.userId ?? null,
        };
      },
    },
  ),
);
