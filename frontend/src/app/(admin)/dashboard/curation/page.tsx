'use client';

import { CurationQueue } from '@/features/curation/components/CurationQueue';

export default function CurationPage() {
  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight">뉴스 큐레이션</h1>
        <p className="mt-1 text-muted-foreground">
          RSS·텔레그램에서 자동 수집된 뉴스를 검토하고 발행 여부를 결정합니다. (자동 수집: 10분 주기)
        </p>
      </div>

      {/* 큐레이션 큐 */}
      <CurationQueue />
    </div>
  );
}
