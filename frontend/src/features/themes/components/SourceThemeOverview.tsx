'use client';

import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Radio, Rss, Tag, Plus } from 'lucide-react';
import { useChannelList } from '@/features/channels/hooks/useChannels';
import { useThemesBySource, useThemeList } from '../hooks/useThemes';
import { EmptyState } from '@/shared/components/common/EmptyState';
import { CHANNEL_SOURCE_TYPE_MAP, type Channel } from '@/entities/channel';
import { ThemeAssignDialog } from '@/features/channels/components/ThemeAssignDialog';
import { useState } from 'react';

export const SourceThemeOverview = () => {
  const { data: channelsData, isLoading: channelsLoading } = useChannelList();
  const channels = channelsData?.data ?? [];

  if (channelsLoading) {
    return <OverviewSkeleton />;
  }

  if (channels.length === 0) {
    return (
      <EmptyState
        title="등록된 뉴스 소스가 없습니다"
        description="먼저 소스 관리에서 텔레그램 채널이나 RSS 소스를 등록해주세요."
      />
    );
  }

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-lg font-semibold">소스별 테마 현황</h2>
        <p className="text-sm text-muted-foreground">
          각 뉴스 소스에 어떤 테마가 할당되어 있는지 한눈에 확인하고 관리합니다.
        </p>
      </div>

      <div className="space-y-3">
        {channels.map((channel) => (
          <SourceThemeRow key={channel.id} channel={channel} />
        ))}
      </div>
    </div>
  );
};

const SourceThemeRow = ({ channel }: { channel: Channel }) => {
  const { data: themesData, isLoading } = useThemesBySource(channel.id);
  const themes = themesData?.data ?? [];
  const [showDialog, setShowDialog] = useState(false);

  const isTelegram = channel.sourceType === 'TELEGRAM';
  const sourceInfo = CHANNEL_SOURCE_TYPE_MAP[channel.sourceType];

  return (
    <>
      <Card>
        <CardContent className="p-4">
          <div className="flex items-center justify-between gap-4">
            {/* 소스 정보 */}
            <div className="flex items-center gap-3 min-w-0 flex-1">
              <div
                className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full ${
                  isTelegram ? 'bg-blue-100' : 'bg-orange-100'
                }`}
              >
                {isTelegram ? (
                  <Radio className="h-3.5 w-3.5 text-blue-600" />
                ) : (
                  <Rss className="h-3.5 w-3.5 text-orange-600" />
                )}
              </div>
              <div className="min-w-0">
                <p className="text-sm font-medium truncate">{channel.name}</p>
                <p className="text-xs text-muted-foreground">
                  {sourceInfo?.emoji} {sourceInfo?.label}
                </p>
              </div>
            </div>

            {/* 할당된 테마 */}
            <div className="flex items-center gap-2 flex-1 flex-wrap justify-end">
              {isLoading ? (
                <div className="flex gap-1">
                  <Skeleton className="h-5 w-12" />
                  <Skeleton className="h-5 w-16" />
                </div>
              ) : themes.length === 0 ? (
                <span className="text-xs text-muted-foreground">테마 미할당</span>
              ) : (
                themes.map((theme) => (
                  <Badge
                    key={theme.id}
                    variant="outline"
                    className="text-xs flex items-center gap-1"
                  >
                    <Tag className="h-2.5 w-2.5" />
                    {theme.name}
                  </Badge>
                ))
              )}
            </div>

            {/* 할당 버튼 */}
            <Button
              variant="outline"
              size="sm"
              className="shrink-0"
              onClick={() => setShowDialog(true)}
            >
              <Plus className="mr-1 h-3 w-3" />
              할당
            </Button>
          </div>
        </CardContent>
      </Card>

      {showDialog && (
        <ThemeAssignDialog
          sourceId={channel.id}
          sourceName={channel.name}
          open={showDialog}
          onOpenChange={setShowDialog}
        />
      )}
    </>
  );
};

const OverviewSkeleton = () => (
  <div className="space-y-3">
    {Array.from({ length: 4 }).map((_, i) => (
      <Card key={i}>
        <CardContent className="p-4">
          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <Skeleton className="h-8 w-8 rounded-full" />
              <div className="space-y-1">
                <Skeleton className="h-4 w-24" />
                <Skeleton className="h-3 w-16" />
              </div>
            </div>
            <div className="flex gap-1">
              <Skeleton className="h-5 w-12" />
              <Skeleton className="h-5 w-16" />
            </div>
            <Skeleton className="h-8 w-16" />
          </div>
        </CardContent>
      </Card>
    ))}
  </div>
);
