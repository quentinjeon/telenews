'use client';

import { useState, useCallback } from 'react';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Skeleton } from '@/components/ui/skeleton';
import { CheckCircle, RefreshCw, Download, Loader2 } from 'lucide-react';
import { CurationArticleCard } from './CurationArticleCard';
import { CurationStatsCards } from './CurationStatsCards';
import {
  useCurationQueue,
  useCurationByStatus,
  useCurationStats,
  useStartReview,
  usePublishArticle,
  useRejectArticle,
  useHoldArticle,
  useBatchPublish,
  useCollectRss,
} from '../hooks/useCuration';
import { useChannelList } from '@/features/channels/hooks/useChannels';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { toast } from 'sonner';
import { useMemo } from 'react';

const STATUS_TABS = [
  { value: 'all', label: '전체 대기' },
  { value: 'DRAFT', label: '수집됨' },
  { value: 'REVIEW_PENDING', label: '검토 대기' },
  { value: 'IN_REVIEW', label: '검토 중' },
  { value: 'ON_HOLD', label: '보류' },
  { value: 'PUBLISHED', label: '발행됨' },
  { value: 'REJECTED', label: '반려됨' },
];

export function CurationQueue() {
  const [activeTab, setActiveTab] = useState('all');
  const [page, setPage] = useState(0);
  const [selectedIds, setSelectedIds] = useState<number[]>([]);

  const username = useAuthStore((s) => s.username) ?? 'admin';

  // 채널 목록 → channelId → channelName 매핑
  const { data: channelListData } = useChannelList();
  const channelNameMap = useMemo(() => {
    const map: Record<number, string> = {};
    for (const ch of channelListData?.data ?? []) {
      map[ch.id] = ch.name;
    }
    return map;
  }, [channelListData]);

  // API hooks
  const { data: queueData, isLoading: queueLoading, refetch: refetchQueue } = useCurationQueue(page);
  const { data: statusData, isLoading: statusLoading } = useCurationByStatus(
    activeTab !== 'all' ? activeTab : '',
    page,
  );
  const { data: statsData, isLoading: statsLoading } = useCurationStats();

  // Mutation hooks
  const startReview = useStartReview();
  const publishArticle = usePublishArticle();
  const rejectArticle = useRejectArticle();
  const holdArticle = useHoldArticle();
  const batchPublish = useBatchPublish();
  const collectRss = useCollectRss();

  const stats = statsData?.data ?? undefined;
  const currentData = activeTab === 'all' ? queueData : statusData;
  const isLoading = activeTab === 'all' ? queueLoading : statusLoading;
  const articles = currentData?.data?.articles ?? [];
  const totalPages = currentData?.data?.totalPages ?? 0;

  const handleStartReview = useCallback(
    (id: number) => {
      startReview.mutate({ id, data: { reviewer: username } });
    },
    [startReview, username],
  );

  const handlePublish = useCallback(
    (id: number) => {
      publishArticle.mutate(id);
    },
    [publishArticle],
  );

  const handleReject = useCallback(
    (id: number) => {
      const reason = window.prompt('반려 사유를 입력해주세요:');
      if (!reason) return;
      rejectArticle.mutate({ id, data: { reason, reviewer: username } });
    },
    [rejectArticle, username],
  );

  const handleHold = useCallback(
    (id: number) => {
      const note = window.prompt('보류 노트 (선택):') ?? undefined;
      holdArticle.mutate({ id, data: { note } });
    },
    [holdArticle],
  );

  const handleSelect = useCallback((id: number) => {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((v) => v !== id) : [...prev, id],
    );
  }, []);

  const handleBatchPublish = useCallback(() => {
    if (selectedIds.length === 0) {
      toast.warning('발행할 아티클을 선택해주세요.');
      return;
    }
    batchPublish.mutate(selectedIds, {
      onSuccess: () => setSelectedIds([]),
    });
  }, [batchPublish, selectedIds]);

  return (
    <div className="space-y-6">
      {/* 큐레이션 통계 */}
      <CurationStatsCards stats={stats} isLoading={statsLoading} />

      {/* 일괄 작업 바 */}
      {selectedIds.length > 0 && (
        <div className="flex items-center gap-3 rounded-lg border bg-muted/50 px-4 py-3">
          <span className="text-sm font-medium">
            {selectedIds.length}개 선택됨
          </span>
          <Button
            size="sm"
            onClick={handleBatchPublish}
            disabled={batchPublish.isPending}
            className="gap-1 bg-green-600 text-white hover:bg-green-700"
          >
            <CheckCircle className="h-3.5 w-3.5" />
            일괄 발행
          </Button>
          <Button
            size="sm"
            variant="ghost"
            onClick={() => setSelectedIds([])}
          >
            선택 해제
          </Button>
        </div>
      )}

      {/* 탭 + 새로고침 */}
      <div className="flex items-center justify-between">
        <Tabs
          value={activeTab}
          onValueChange={(v) => {
            setActiveTab(v);
            setPage(0);
          }}
        >
          <TabsList>
            {STATUS_TABS.map((tab) => (
              <TabsTrigger key={tab.value} value={tab.value}>
                {tab.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        <div className="flex items-center gap-2">
          {/* 수집 진행 상태 표시 */}
          {collectRss.isCollecting && collectRss.job && (
            <div className="flex items-center gap-2 rounded-md bg-blue-50 px-3 py-1.5 text-xs text-blue-700 dark:bg-blue-950 dark:text-blue-300">
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
              <span>
                {collectRss.job.progress.currentSource
                  ? `${collectRss.job.progress.currentSource} 수집 중`
                  : '수집 준비 중'}
                {collectRss.job.progress.totalSources > 0 && (
                  <> ({collectRss.job.progress.processedSources}/{collectRss.job.progress.totalSources})</>
                )}
              </span>
            </div>
          )}
          {/* 수집 완료 결과 배지 */}
          {collectRss.job?.status === 'COMPLETED' && collectRss.job.result && (
            <div className="flex items-center gap-2 rounded-md bg-green-50 px-3 py-1.5 text-xs text-green-700 dark:bg-green-950 dark:text-green-300">
              <CheckCircle className="h-3.5 w-3.5" />
              <span>
                {collectRss.job.result.totalCollected}건 수집
                {collectRss.job.result.errors.length > 0 && (
                  <>, {collectRss.job.result.errors.length}건 오류</>
                )}
              </span>
            </div>
          )}
          {/* 수집 실패 배지 */}
          {collectRss.job?.status === 'FAILED' && (
            <div className="flex items-center gap-2 rounded-md bg-red-50 px-3 py-1.5 text-xs text-red-700 dark:bg-red-950 dark:text-red-300">
              <span>수집 실패</span>
            </div>
          )}
          <Button
            variant="default"
            size="sm"
            onClick={() => collectRss.mutate()}
            disabled={collectRss.isPending || collectRss.isCollecting}
            className="gap-1"
          >
            {collectRss.isCollecting ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Download className="h-3.5 w-3.5" />
            )}
            {collectRss.isCollecting ? '수집 중...' : '수집하기'}
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={() => refetchQueue()}
            className="gap-1"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            새로고침
          </Button>
        </div>
      </div>

      {/* 아티클 목록 */}
      {isLoading ? (
        <div className="grid gap-4 md:grid-cols-2">
          {Array.from({ length: 4 }).map((_, i) => (
            <div key={i} className="space-y-3 rounded-lg border p-4">
              <Skeleton className="h-6 w-1/3" />
              <Skeleton className="h-4 w-full" />
              <Skeleton className="h-4 w-2/3" />
              <Skeleton className="h-8 w-1/2" />
            </div>
          ))}
        </div>
      ) : articles.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-16 text-muted-foreground">
          <CheckCircle className="mb-3 h-12 w-12 text-green-400" />
          <p className="text-lg font-medium">처리할 아티클이 없습니다</p>
          <p className="mt-1 text-sm">
            새로운 뉴스가 수집되면 이곳에 표시됩니다.
          </p>
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {articles.map((article) => (
            <CurationArticleCard
              key={article.id}
              article={article}
              channelName={channelNameMap[article.channelId]}
              onStartReview={handleStartReview}
              onPublish={handlePublish}
              onReject={handleReject}
              onHold={handleHold}
              isSelected={selectedIds.includes(article.id)}
              onSelect={handleSelect}
            />
          ))}
        </div>
      )}

      {/* 페이지네이션 */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2 pt-4">
          <Button
            variant="outline"
            size="sm"
            disabled={page === 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
          >
            이전
          </Button>
          <span className="text-sm text-muted-foreground">
            {page + 1} / {totalPages}
          </span>
          <Button
            variant="outline"
            size="sm"
            disabled={page >= totalPages - 1}
            onClick={() => setPage((p) => p + 1)}
          >
            다음
          </Button>
        </div>
      )}
    </div>
  );
}
