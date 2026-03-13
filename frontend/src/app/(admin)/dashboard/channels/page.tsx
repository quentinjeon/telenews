'use client';

import { ChannelTable } from '@/features/channels/components/ChannelTable';
import { AddChannelDialog } from '@/features/channels/components/AddChannelDialog';
import { AddRssSourceDialog } from '@/features/channels/components/AddRssSourceDialog';
import { ThemeManager } from '@/features/themes/components/ThemeManager';
import { SourceThemeOverview } from '@/features/themes/components/SourceThemeOverview';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Badge } from '@/components/ui/badge';
import { useChannelList } from '@/features/channels/hooks/useChannels';
import { Radio, Rss, LayoutList, Tag, Link2 } from 'lucide-react';

export default function ChannelsPage() {
  const { data } = useChannelList();
  const channels = data?.data ?? [];

  const telegramCount = channels.filter((c) => c.sourceType === 'TELEGRAM').length;
  const rssCount = channels.filter((c) => c.sourceType === 'NEWS_OUTLET').length;

  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight">소스 · 테마 관리</h1>
        <p className="mt-1 text-muted-foreground">
          뉴스 소스를 등록하고, 테마를 생성하여 소스에 할당합니다.
          발행 전 뉴스를 분류하는 기준이 됩니다.
        </p>
      </div>

      {/* 통합 탭 */}
      <Tabs defaultValue="sources">
        <TabsList>
          <TabsTrigger value="sources" className="gap-2">
            <LayoutList className="h-4 w-4" />
            소스 목록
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
          <TabsTrigger value="themes" className="gap-2">
            <Tag className="h-4 w-4" />
            테마 관리
          </TabsTrigger>
          <TabsTrigger value="mappings" className="gap-2">
            <Link2 className="h-4 w-4" />
            소스-테마 매핑
          </TabsTrigger>
        </TabsList>

        {/* 전체 소스 */}
        <TabsContent value="sources" className="space-y-4">
          <div className="flex gap-2">
            <AddChannelDialog />
            <AddRssSourceDialog />
          </div>
          <ChannelTable />
        </TabsContent>

        {/* 텔레그램 */}
        <TabsContent value="telegram" className="space-y-4">
          <AddChannelDialog />
          <ChannelTable filterSourceType="TELEGRAM" />
        </TabsContent>

        {/* RSS */}
        <TabsContent value="rss" className="space-y-4">
          <AddRssSourceDialog />
          <ChannelTable filterSourceType="NEWS_OUTLET" />
        </TabsContent>

        {/* 테마 관리 */}
        <TabsContent value="themes" className="mt-4">
          <ThemeManager />
        </TabsContent>

        {/* 소스-테마 매핑 */}
        <TabsContent value="mappings" className="mt-4">
          <SourceThemeOverview />
        </TabsContent>
      </Tabs>
    </div>
  );
}
