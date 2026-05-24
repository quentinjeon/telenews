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

/** API 호출이 실패하거나 빈 데이터일 때 호출 */
export function markDemoFallback() {
  if (typeof window === 'undefined') return;
  if (!useDemoMode.getState().isDemo) {
    useDemoMode.setState({ isDemo: true });
  }
}

/**
 * try → catch → fallback 패턴을 줄이는 헬퍼.
 * - call() 이 성공하고 결과가 hasData(result)=true 면 그대로 반환.
 * - call() 이 실패하거나 hasData(result)=false 면 fallback() 결과를 반환하면서 demo 모드 표시.
 */
export async function withDemoFallback<T>(
  call: () => Promise<T>,
  fallback: () => T,
  hasData: (value: T) => boolean = () => true,
): Promise<T> {
  try {
    const value = await call();
    if (!hasData(value)) {
      markDemoFallback();
      return fallback();
    }
    return value;
  } catch {
    markDemoFallback();
    return fallback();
  }
}
