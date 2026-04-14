'use client';

import { DartCollectionManager } from '@/features/dart/components/DartCollectionManager';
import { FileText } from 'lucide-react';

/**
 * DART 공시 수집 관리 페이지
 * - /dashboard/dart
 */
export default function DartManagementPage() {
  return (
    <div className="space-y-8">
      {/* 페이지 헤더 */}
      <div>
        <div className="flex items-center gap-2 mb-1">
          <FileText className="h-6 w-6 text-primary" />
          <h1 className="text-2xl font-bold tracking-tight">DART 전자공시 관리</h1>
        </div>
        <p className="text-muted-foreground">
          DART 전자공시 수집 상태를 확인하고 수동 수집을 트리거합니다.
          중요도 HIGH 공시는 자동 발행됩니다.
        </p>
      </div>

      {/* DART 수집 관리 컴포넌트 */}
      <DartCollectionManager />
    </div>
  );
}
