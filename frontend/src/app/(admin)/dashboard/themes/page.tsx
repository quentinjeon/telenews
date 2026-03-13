'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';

/**
 * 테마 관리 → 소스·테마 관리 페이지로 리다이렉트
 * (테마 관리가 소스 관리 페이지에 통합됨)
 */
export default function ThemesRedirect() {
  const router = useRouter();

  useEffect(() => {
    router.replace('/dashboard/channels');
  }, [router]);

  return (
    <div className="flex items-center justify-center py-20 text-muted-foreground">
      소스·테마 관리 페이지로 이동 중...
    </div>
  );
}
