'use client';

import { ChannelTable } from '@/features/channels/components/ChannelTable';
import { AddChannelDialog } from '@/features/channels/components/AddChannelDialog';

export default function ChannelsPage() {
  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">채널 관리</h1>
          <p className="mt-1 text-muted-foreground">
            텔레그램 채널을 등록하고 스크래핑 설정을 관리합니다.
          </p>
        </div>
      </div>

      {/* 채널 추가 폼 */}
      <AddChannelDialog />

      {/* 채널 목록 테이블 */}
      <ChannelTable />
    </div>
  );
}
