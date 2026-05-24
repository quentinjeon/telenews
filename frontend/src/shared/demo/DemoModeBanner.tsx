'use client';

import { Info } from 'lucide-react';
import { useDemoMode } from './demoMode';

/**
 * Demo Mode 배너
 * - useDemoMode().isDemo === true 일 때만 노출.
 * - 백엔드 미가동 또는 빈 데이터로 인해 fixture 가 표시되고 있음을 알린다.
 * - 포트폴리오 방문자가 "로딩 중" 또는 "데이터 없음" 화면을 보지 않도록 함.
 */
export function DemoModeBanner() {
  const isDemo = useDemoMode((s) => s.isDemo);
  if (!isDemo) return null;

  return (
    <div className="border-b border-amber-200 bg-amber-50 px-4 py-2 text-xs text-amber-900 dark:border-amber-800/60 dark:bg-amber-950/40 dark:text-amber-200">
      <div className="mx-auto flex max-w-7xl items-center gap-2">
        <Info className="h-3.5 w-3.5 shrink-0" aria-hidden />
        <span className="font-medium">Demo Mode</span>
        <span className="hidden sm:inline text-amber-800/80 dark:text-amber-200/80">
          포트폴리오 데모용 샘플 데이터를 표시하고 있습니다. 백엔드 연결 시 실시간 데이터로 자동 전환됩니다.
        </span>
        <span className="sm:hidden text-amber-800/80 dark:text-amber-200/80">
          샘플 데이터 표시 중
        </span>
      </div>
    </div>
  );
}
