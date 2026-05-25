'use client';

import { useEffect, useState } from 'react';

/**
 * 미디어 쿼리 매칭 여부.
 * SSR-safe: 첫 렌더는 false → 클라이언트 마운트 시 실제 값으로 동기화.
 *
 * @example
 *   const isMobile = useMediaQuery('(max-width: 767px)');
 *   const isDark = useMediaQuery('(prefers-color-scheme: dark)');
 */
export function useMediaQuery(query: string): boolean {
  const [matches, setMatches] = useState(false);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const mq = window.matchMedia(query);
    setMatches(mq.matches);
    const handler = (e: MediaQueryListEvent) => setMatches(e.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, [query]);

  return matches;
}
