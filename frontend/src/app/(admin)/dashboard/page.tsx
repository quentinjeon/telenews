'use client';

import { useChannelList } from '@/features/channels/hooks/useChannels';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Radio, Newspaper, Activity, TrendingUp } from 'lucide-react';
import Link from 'next/link';
import { Button } from '@/components/ui/button';

export default function DashboardPage() {
  const { data: channelData, isLoading: channelsLoading } = useChannelList();
  const channels = channelData?.data ?? [];

  const totalChannels = channels.length;
  const activeChannels = channels.filter((c) => c.status === 'ACTIVE').length;
  const inactiveChannels = totalChannels - activeChannels;

  return (
    <div className="space-y-8">
      {/* 페이지 헤더 */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight">관리자 대시보드</h1>
        <p className="mt-1 text-muted-foreground">
          TeleNews 시스템의 전체 현황을 확인하고 관리합니다.
        </p>
      </div>

      {/* 통계 카드 */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="전체 채널"
          value={channelsLoading ? undefined : totalChannels}
          icon={<Radio className="h-5 w-5 text-blue-500" />}
          description="등록된 텔레그램 채널"
        />
        <StatCard
          title="활성 채널"
          value={channelsLoading ? undefined : activeChannels}
          icon={<Activity className="h-5 w-5 text-green-500" />}
          description="현재 스크래핑 중"
        />
        <StatCard
          title="비활성 채널"
          value={channelsLoading ? undefined : inactiveChannels}
          icon={<TrendingUp className="h-5 w-5 text-yellow-500" />}
          description="스크래핑 중지됨"
        />
        <StatCard
          title="수집된 뉴스"
          value={undefined}
          icon={<Newspaper className="h-5 w-5 text-purple-500" />}
          description="총 아티클 수 (예정)"
          placeholder="—"
        />
      </div>

      {/* 빠른 작업 */}
      <div className="grid gap-6 md:grid-cols-2">
        {/* 최근 채널 */}
        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle className="text-base">등록된 채널</CardTitle>
            <Link href="/dashboard/channels">
              <Button variant="outline" size="sm">
                전체 보기
              </Button>
            </Link>
          </CardHeader>
          <CardContent>
            {channelsLoading ? (
              <div className="space-y-3">
                {Array.from({ length: 3 }).map((_, i) => (
                  <div key={i} className="flex items-center gap-3">
                    <Skeleton className="h-8 w-8 rounded-full" />
                    <div className="flex-1 space-y-1">
                      <Skeleton className="h-4 w-1/2" />
                      <Skeleton className="h-3 w-1/3" />
                    </div>
                  </div>
                ))}
              </div>
            ) : channels.length === 0 ? (
              <p className="py-6 text-center text-sm text-muted-foreground">
                등록된 채널이 없습니다.
              </p>
            ) : (
              <div className="space-y-3">
                {channels.slice(0, 5).map((channel) => (
                  <div
                    key={channel.id}
                    className="flex items-center justify-between rounded-md border px-3 py-2"
                  >
                    <div className="flex items-center gap-3">
                      <div className="flex h-8 w-8 items-center justify-center rounded-full bg-primary/10">
                        <Radio className="h-3.5 w-3.5 text-primary" />
                      </div>
                      <div>
                        <p className="text-sm font-medium">{channel.name}</p>
                        <p className="text-xs text-muted-foreground">
                          @{channel.username || channel.telegramId}
                        </p>
                      </div>
                    </div>
                    <span
                      className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${
                        channel.status === 'ACTIVE'
                          ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
                          : 'bg-gray-100 text-gray-600 dark:bg-gray-800 dark:text-gray-400'
                      }`}
                    >
                      {channel.status === 'ACTIVE' ? '활성' : '비활성'}
                    </span>
                  </div>
                ))}
                {channels.length > 5 && (
                  <p className="text-center text-xs text-muted-foreground">
                    +{channels.length - 5}개 더 있습니다
                  </p>
                )}
              </div>
            )}
          </CardContent>
        </Card>

        {/* 시스템 상태 */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base">시스템 상태</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-4">
              <SystemStatusRow
                label="백엔드 API"
                status="unknown"
                description="Spring Boot 3.4.3"
              />
              <SystemStatusRow
                label="데이터베이스"
                status="unknown"
                description="MySQL 8.4.4"
              />
              <SystemStatusRow
                label="메시지 큐"
                status="planned"
                description="Kafka 3.9.0 (예정)"
              />
              <SystemStatusRow
                label="캐시"
                status="planned"
                description="Redis 7.4 (예정)"
              />
            </div>
            <p className="mt-4 text-xs text-muted-foreground">
              * 실시간 헬스체크는 Actuator 연동 후 활성화됩니다.
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}

/* 통계 카드 컴포넌트 */
function StatCard({
  title,
  value,
  icon,
  description,
  placeholder,
}: {
  title: string;
  value: number | undefined;
  icon: React.ReactNode;
  description: string;
  placeholder?: string;
}) {
  return (
    <Card>
      <CardContent className="pt-6">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
              {title}
            </p>
            {value !== undefined ? (
              <p className="mt-1 text-3xl font-bold">{value}</p>
            ) : placeholder ? (
              <p className="mt-1 text-3xl font-bold text-muted-foreground">
                {placeholder}
              </p>
            ) : (
              <Skeleton className="mt-2 h-8 w-16" />
            )}
            <p className="mt-1 text-xs text-muted-foreground">{description}</p>
          </div>
          <div className="rounded-lg bg-muted p-2.5">{icon}</div>
        </div>
      </CardContent>
    </Card>
  );
}

/* 시스템 상태 행 */
function SystemStatusRow({
  label,
  status,
  description,
}: {
  label: string;
  status: 'online' | 'offline' | 'unknown' | 'planned';
  description: string;
}) {
  const statusConfig = {
    online: { color: 'bg-green-500', text: '온라인' },
    offline: { color: 'bg-red-500', text: '오프라인' },
    unknown: { color: 'bg-yellow-500', text: '미확인' },
    planned: { color: 'bg-gray-400', text: '예정' },
  };

  const config = statusConfig[status];

  return (
    <div className="flex items-center justify-between rounded-md border px-3 py-2.5">
      <div className="flex items-center gap-3">
        <span className={`h-2.5 w-2.5 rounded-full ${config.color}`} />
        <div>
          <p className="text-sm font-medium">{label}</p>
          <p className="text-xs text-muted-foreground">{description}</p>
        </div>
      </div>
      <span className="text-xs text-muted-foreground">{config.text}</span>
    </div>
  );
}
