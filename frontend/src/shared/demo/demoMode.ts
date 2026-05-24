'use client';

import { create } from 'zustand';

interface DemoModeState {
  isDemo: boolean;
  setDemo: (value: boolean) => void;
}

/**
 * Demo Mode 전역 플래그
 * - 백엔드(API 또는 agent-serve)에 접근 실패하거나 빈 데이터가 반환되어
 *   샘플 fixture 로 fallback 된 시점에 true 가 된다.
 * - 한 번 true 가 되면 새로고침 전까지 유지 (한 번이라도 fallback 이 일어났음을 알림).
 */
export const useDemoMode = create<DemoModeState>((set) => ({
  isDemo: false,
  setDemo: (value) => set({ isDemo: value }),
}));

/**
 * Demo Mode 비활성화 (2026-05-24) — 함수 시그니처는 유지해 caller 호환성 보장.
 * markDemoFallback 은 no-op, withDemoFallback 은 fallback 호출 없이 단순 await 만 수행.
 * API 실패 시 caller 의 React Query 등이 자연스럽게 isError 상태로 처리한다.
 */
export function markDemoFallback() {
  // no-op
}

export async function withDemoFallback<T>(
  call: () => Promise<T>,
  fallback: () => T,
  hasData: (value: T) => boolean = () => true,
): Promise<T> {
  void fallback;
  void hasData;
  return await call();
}
