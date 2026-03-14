'use client';

import { useCallback, useEffect, useState } from 'react';

interface UseIntersectionObserverOptions {
  threshold?: number;
  rootMargin?: string;
}

/**
 * 무한 스크롤용 Intersection Observer hook
 *
 * callback ref 패턴 사용 — 조건부 렌더링(로딩 → 콘텐츠 전환) 시에도
 * observer가 올바르게 설정되도록 보장합니다.
 */
export function useIntersectionObserver<T extends HTMLElement>(
  options: UseIntersectionObserverOptions = {},
): { ref: (node: T | null) => void; isIntersecting: boolean } {
  const { threshold = 0.1, rootMargin = '100px' } = options;
  const [isIntersecting, setIsIntersecting] = useState(false);
  const [element, setElement] = useState<T | null>(null);

  // callback ref: DOM 요소가 마운트/언마운트될 때 호출됨
  const ref = useCallback((node: T | null) => {
    setElement(node);
  }, []);

  useEffect(() => {
    if (!element) return;

    const observer = new IntersectionObserver(
      ([entry]) => {
        setIsIntersecting(entry?.isIntersecting ?? false);
      },
      { threshold, rootMargin },
    );

    observer.observe(element);

    return () => observer.disconnect();
  }, [element, threshold, rootMargin]);

  return { ref, isIntersecting };
}
