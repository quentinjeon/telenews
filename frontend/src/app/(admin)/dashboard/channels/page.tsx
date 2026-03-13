'use client';

import { useState } from 'react';
import { ChannelTable } from '@/features/channels/components/ChannelTable';
import { AddChannelDialog } from '@/features/channels/components/AddChannelDialog';
import { AddRssSourceDialog } from '@/features/channels/components/AddRssSourceDialog';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Badge } from '@/components/ui/badge';
import { useChannelList } from '@/features/channels/hooks/useChannels';
import { Radio, Rss, LayoutList } from 'lucide-react';

export default function ChannelsPage() {
  const { data } = useChannelList();
  const channels = data?.data ?? [];

  const telegramCount = channels.filter((c) => c.sourceType === 'TELEGRAM').length;
  const rssCount = channels.filter((c) => c.sourceType === 'NEWS_OUTLET').length;

  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight">뉴스 소스 관리</h1>
        <p className="mt-1 text-muted-foreground">
          텔레그램 채널과 신문사/RSS 소스를 통합 관리합니다.
        </p>
      </div>

      {/* 탭 기반 소스 관리 */}
      <Tabs defaultValue="all">
        <TabsList>
          <TabsTrigger value="all" className="gap-2">
            <LayoutList className="h-4 w-4" />
            전체
            <Badge variant="secondary" className="ml-1">
              {channels.length}
            </Badge>
          </TabsTrigger>
          <TabsTrigger value="telegram" className="gap-2">
            <Radio className="h-4 w-4" />
            텔레그램
            <Badge variant="secondary" className="ml-1">
              {telegramCount}
            </Badge>
          </TabsTrigger>
          <TabsTrigger value="rss" className="gap-2">
            <Rss className="h-4 w-4" />
            RSS 소스
            <Badge variant="secondary" className="ml-1">
              {rssCount}
            </Badge>
          </TabsTrigger>
        </TabsList>

        <TabsContent value="all" className="space-y-4">
          <div className="flex gap-2">
            <AddChannelDialog />
            <AddRssSourceDialog />
          </div>
          <ChannelTable />
        </TabsContent>

        <TabsContent value="telegram" className="space-y-4">
          <AddChannelDialog />
          <ChannelTable filterSourceType="TELEGRAM" />
        </TabsContent>

        <TabsContent value="rss" className="space-y-4">
          <AddRssSourceDialog />
          <ChannelTable filterSourceType="NEWS_OUTLET" />
        </TabsContent>
      </Tabs>
    </div>
  );
}
