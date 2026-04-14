'use client';

import { CurationQueue } from '@/features/curation/components/CurationQueue';

export default function CurationPage() {
  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight">콘텐츠 큐레이션</h1>
        <p className="mt-1 text-muted-foreground">
          RSS·텔레그램 뉴스와 DART 공시를 검토하고 발행 여부를 결정합니다. 콘텐츠 유형별 필터링이 가능합니다.
        </p>
      </div>

      {/* 큐레이션 큐 */}
      <CurationQueue />
    </div>
  );
}
