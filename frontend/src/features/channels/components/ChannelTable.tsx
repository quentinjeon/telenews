'use client';

import type { Channel, ChannelSourceType } from '@/entities/channel';
import { CHANNEL_SOURCE_TYPE_MAP, LICENSE_TIER_INFO } from '@/entities/channel';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import {
  useChannelList,
  useActivateChannel,
  useDeactivateChannel,
  useDeleteChannel,
} from '../hooks/useChannels';
import { useThemesBySource } from '@/features/themes/hooks/useThemes';
import { timeAgo } from '@/shared/lib/dateUtils';
import {
  Power,
  PowerOff,
  Trash2,
  Radio,
  Rss,
  ExternalLink,
  Tag,
  Shield,
} from 'lucide-react';
import { EmptyState } from '@/shared/components/common/EmptyState';
import { useState } from 'react';
import { ThemeAssignDialog } from './ThemeAssignDialog';
import { LicensePolicyDialog } from './LicensePolicyDialog';

interface ChannelTableProps {
  filterSourceType?: ChannelSourceType;
}

export const ChannelTable = ({ filterSourceType }: ChannelTableProps) => {
  const { data, isLoading } = useChannelList();
  const allChannels = data?.data ?? [];
  const channels = filterSourceType
    ? allChannels.filter((c) => c.sourceType === filterSourceType)
    : allChannels;

  if (isLoading) {
    return <ChannelTableSkeleton />;
  }

  if (channels.length === 0) {
    return (
      <EmptyState
        title="등록된 소스가 없습니다"
        description={
          filterSourceType === 'NEWS_OUTLET'
            ? 'RSS 소스를 추가하면 자동으로 뉴스를 수집합니다.'
            : filterSourceType === 'TELEGRAM'
              ? '텔레그램 채널을 추가하면 자동으로 뉴스를 수집합니다.'
              : '텔레그램 채널 또는 RSS 소스를 추가하세요.'
        }
      />
    );
  }

  return (
    <div className="rounded-lg border">
      {/* 헤더 */}
      <div className="hidden border-b bg-muted/50 px-4 py-3 md:grid md:grid-cols-[2fr_1fr_1fr_1fr_1fr_auto] md:gap-4">
        <span className="text-xs font-semibold text-muted-foreground uppercase">소스</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">유형</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">상태</span>
        <span className="text-xs font-semibold text-muted-foreground uppercase">수집 주기</span>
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
  const [showThemeDialog, setShowThemeDialog] = useState(false);
  const [showLicenseDialog, setShowLicenseDialog] = useState(false);
  const activateMutation = useActivateChannel();
  const deactivateMutation = useDeactivateChannel();
  const deleteMutation = useDeleteChannel();
  const { data: themesData } = useThemesBySource(channel.id);
  const themes = themesData?.data ?? [];

  const isActive = channel.status === 'ACTIVE';
  const sourceInfo = CHANNEL_SOURCE_TYPE_MAP[channel.sourceType] || {
    label: channel.sourceType,
    emoji: '📄',
  };
  const isTelegram = channel.sourceType === 'TELEGRAM';
  const isNewsOutlet = channel.sourceType === 'NEWS_OUTLET';
  const licenseInfo = LICENSE_TIER_INFO[channel.licensePolicy.tier];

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
    <>
      <div className="grid items-center gap-4 border-b px-4 py-3 last:border-b-0 md:grid-cols-[2fr_1fr_1fr_1fr_1fr_auto]">
        {/* 소스 정보 */}
        <div className="flex items-center gap-3">
          <div
            className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${
              isTelegram ? 'bg-blue-100' : 'bg-orange-100'
            }`}
          >
            {isTelegram ? (
              <Radio className="h-4 w-4 text-blue-600" />
            ) : (
              <Rss className="h-4 w-4 text-orange-600" />
            )}
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <p className="truncate font-medium text-sm">{channel.name}</p>
              {channel.websiteUrl && (
                <a
                  href={channel.websiteUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-muted-foreground hover:text-primary"
                >
                  <ExternalLink className="h-3 w-3" />
                </a>
              )}
            </div>
            <p className="truncate text-xs text-muted-foreground">
              {isTelegram
                ? `@${channel.username || channel.telegramId}`
                : channel.rssUrl || '-'}
            </p>
            {channel.description && (
              <p className="mt-0.5 line-clamp-1 text-xs text-muted-foreground">
                {channel.description}
              </p>
            )}
            {/* 테마 뱃지 + 라이선스 tier */}
            <div className="mt-1 flex flex-wrap items-center gap-1">
              {isNewsOutlet && (
                <Badge
                  variant="outline"
                  className={`h-4 px-1.5 py-0 text-xs ${licenseInfo.badgeClass}`}
                  title={licenseInfo.description}
                >
                  <Shield className="mr-0.5 h-2.5 w-2.5" />
                  {licenseInfo.label}
                </Badge>
              )}
              {themes.map((theme) => (
                <Badge
                  key={theme.id}
                  variant="outline"
                  className="h-4 px-1.5 py-0 text-xs"
                >
                  {theme.name}
                </Badge>
              ))}
            </div>
          </div>
        </div>

        {/* 유형 */}
        <div>
          <Badge variant="outline" className="text-xs">
            {sourceInfo.emoji} {sourceInfo.label}
          </Badge>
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
        <div className="text-sm text-muted-foreground">{timeAgo(channel.lastScrapedAt)}</div>

        {/* 관리 버튼 */}
        <div className="flex items-center gap-1">
          {/* 저작권 정책 편집 (신문사만) */}
          {isNewsOutlet && (
            <Button
              variant="ghost"
              size="icon"
              onClick={() => setShowLicenseDialog(true)}
              title="저작권 정책"
            >
              <Shield className="h-4 w-4 text-amber-600" />
            </Button>
          )}

          {/* 테마 할당 버튼 */}
          <Button
            variant="ghost"
            size="icon"
            onClick={() => setShowThemeDialog(true)}
            title="테마 할당"
          >
            <Tag className="h-4 w-4 text-violet-600" />
          </Button>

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
              <Button variant="ghost" size="sm" onClick={() => setConfirmDelete(false)}>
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

      {/* 테마 할당 다이얼로그 */}
      {showThemeDialog && (
        <ThemeAssignDialog
          sourceId={channel.id}
          sourceName={channel.name}
          open={showThemeDialog}
          onOpenChange={setShowThemeDialog}
        />
      )}

      {/* 저작권 정책 다이얼로그 */}
      {showLicenseDialog && (
        <LicensePolicyDialog
          channel={channel}
          open={showLicenseDialog}
          onOpenChange={setShowLicenseDialog}
        />
      )}
    </>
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
