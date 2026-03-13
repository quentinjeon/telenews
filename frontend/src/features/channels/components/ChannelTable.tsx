'use client';

import type { Channel } from '@/entities/channel';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import {
  useChannelList,
  useActivateChannel,
  useDeactivateChannel,
  useDeleteChannel,
} from '../hooks/useChannels';
import { timeAgo } from '@/shared/lib/dateUtils';
import { Power, PowerOff, Trash2, Radio } from 'lucide-react';
import { EmptyState } from '@/shared/components/common/EmptyState';
import { useState } from 'react';

export const ChannelTable = () => {
  const { data, isLoading } = useChannelList();
  const channels = data?.data ?? [];

  if (isLoading) {
    return <ChannelTableSkeleton />;
  }

  if (channels.length === 0) {
    return (
      <EmptyState
        title="등록된 채널이 없습니다"
        description="텔레그램 채널을 추가하면 자동으로 뉴스를 수집합니다."
      />
    );
  }

  return (
    <div className="rounded-lg border">
      {/* 헤더 */}
      <div className="hidden border-b bg-muted/50 px-4 py-3 md:grid md:grid-cols-[2fr_1fr_1fr_1fr_auto] md:gap-4">
        <span className="text-xs font-semibold text-muted-foreground uppercase">채널</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">상태</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">스크래핑 주기</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">마지막 수집</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">관리</span>
      </div>

      {/* 행 */}
      {channels.map((channel: Channel) => (
        <ChannelRow key={channel.id} channel={channel} />
      ))}
    </div>
  );
};

const ChannelRow = ({ channel }: { channel: Channel }) => {
  const [confirmDelete, setConfirmDelete] = useState(false);
  const activateMutation = useActivateChannel();
  const deactivateMutation = useDeactivateChannel();
  const deleteMutation = useDeleteChannel();

  const isActive = channel.status === 'ACTIVE';

  const handleToggle = () => {
    if (isActive) {
      deactivateMutation.mutate(channel.id);
    } else {
      activateMutation.mutate(channel.id);
    }
  };

  const handleDelete = () => {
    deleteMutation.mutate(channel.id);
    setConfirmDelete(false);
  };

  return (
    <div className="grid items-center gap-4 border-b px-4 py-3 last:border-b-0 md:grid-cols-[2fr_1fr_1fr_1fr_auto]">
      {/* 채널 정보 */}
      <div className="flex items-center gap-3">
        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/10">
          <Radio className="h-4 w-4 text-primary" />
        </div>
        <div className="min-w-0">
          <p className="truncate font-medium text-sm">{channel.name}</p>
          <p className="truncate text-xs text-muted-foreground">
            @{channel.username || channel.telegramId}
          </p>
          {channel.description && (
            <p className="mt-0.5 line-clamp-1 text-xs text-muted-foreground">
              {channel.description}
            </p>
          )}
        </div>
      </div>

      {/* 상태 */}
      <div>
        <Badge variant={isActive ? 'default' : 'secondary'} className="text-xs">
          {isActive ? '활성' : '비활성'}
        </Badge>
      </div>

      {/* 스크래핑 주기 */}
      <div className="text-sm text-muted-foreground">
        {formatInterval(channel.scrapeIntervalSeconds)}
      </div>

      {/* 마지막 수집 */}
      <div className="text-sm text-muted-foreground">
        {timeAgo(channel.lastScrapedAt)}
      </div>

      {/* 관리 버튼 */}
      <div className="flex items-center gap-1">
        <Button
          variant="ghost"
          size="icon"
          onClick={handleToggle}
          disabled={activateMutation.isPending || deactivateMutation.isPending}
          title={isActive ? '비활성화' : '활성화'}
        >
          {isActive ? (
            <PowerOff className="h-4 w-4 text-yellow-600" />
          ) : (
            <Power className="h-4 w-4 text-green-600" />
          )}
        </Button>

        {confirmDelete ? (
          <div className="flex items-center gap-1">
            <Button
              variant="destructive"
              size="sm"
              onClick={handleDelete}
              disabled={deleteMutation.isPending}
            >
              삭제
            </Button>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => setConfirmDelete(false)}
            >
              취소
            </Button>
          </div>
        ) : (
          <Button
            variant="ghost"
            size="icon"
            onClick={() => setConfirmDelete(true)}
            title="삭제"
          >
            <Trash2 className="h-4 w-4 text-destructive" />
          </Button>
        )}
      </div>
    </div>
  );
};

function formatInterval(seconds: number): string {
  if (seconds < 60) return `${seconds}초`;
  if (seconds < 3600) return `${Math.round(seconds / 60)}분`;
  return `${Math.round(seconds / 3600)}시간`;
}

const ChannelTableSkeleton = () => (
  <div className="rounded-lg border">
    <div className="border-b bg-muted/50 px-4 py-3">
      <Skeleton className="h-4 w-full" />
    </div>
    {Array.from({ length: 3 }).map((_, i) => (
      <div key={i} className="flex items-center gap-4 border-b px-4 py-3 last:border-b-0">
        <Skeleton className="h-9 w-9 rounded-full" />
        <div className="flex-1 space-y-2">
          <Skeleton className="h-4 w-1/3" />
          <Skeleton className="h-3 w-1/4" />
        </div>
        <Skeleton className="h-6 w-16 rounded-full" />
        <Skeleton className="h-4 w-12" />
      </div>
    ))}
  </div>
);
