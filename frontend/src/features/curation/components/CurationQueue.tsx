'use client';

import { useState, useCallback, useMemo } from 'react';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Skeleton } from '@/components/ui/skeleton';
import {
  DropdownMenu,
  DropdownMenuTrigger,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuLabel,
  DropdownMenuGroup,
} from '@/components/ui/dropdown-menu';
import { CheckCircle, RefreshCw, Download, Loader2, Newspaper, FileText, BookOpen, ChevronDown, Send } from 'lucide-react';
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
  usePublishAllArticles,
  useCollectRss,
} from '../hooks/useCuration';
import { useTriggerDartCollection, useDartCollectionStatus } from '@/features/dart/hooks/useDart';
import { useChannelList } from '@/features/channels/hooks/useChannels';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { toast } from 'sonner';

const STATUS_TABS = [
  { value: 'all', label: '전체 대기' },
  { value: 'DRAFT', label: '수집됨' },
  { value: 'REVIEW_PENDING', label: '검토 대기' },
  { value: 'IN_REVIEW', label: '검토 중' },
  { value: 'ON_HOLD', label: '보류' },
  { value: 'PUBLISHED', label: '발행됨' },
  { value: 'AUTO_PUBLISHED', label: '자동 발행' },
  { value: 'REJECTED', label: '반려됨' },
];

const CONTENT_TYPE_FILTERS = [
  { value: '', label: '전체', icon: null },
  { value: 'NEWS', label: '뉴스', icon: Newspaper },
  { value: 'DISCLOSURE', label: '공시', icon: FileText },
  { value: 'RESEARCH', label: '리서치', icon: BookOpen },
];

export function CurationQueue() {
  const [activeTab, setActiveTab] = useState('all');
  const [contentTypeFilter, setContentTypeFilter] = useState('');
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

  // contentType → API 파라미터 변환
  const contentTypeParam = contentTypeFilter || undefined;

  // API hooks (contentType 필터 포함)
  const { data: queueData, isLoading: queueLoading, refetch: refetchQueue } = useCurationQueue(page, 20, contentTypeParam);
  const { data: statusData, isLoading: statusLoading } = useCurationByStatus(
    activeTab !== 'all' ? activeTab : '',
    page,
    20,
    contentTypeParam,
  );
  const { data: statsData, isLoading: statsLoading } = useCurationStats(contentTypeParam);

  // Mutation hooks
  const startReview = useStartReview();
  const publishArticle = usePublishArticle();
  const rejectArticle = useRejectArticle();
  const holdArticle = useHoldArticle();
  const batchPublish = useBatchPublish();
  const publishAll = usePublishAllArticles();
  const collectRss = useCollectRss();
  const triggerDart = useTriggerDartCollection();
  const { data: dartJobData } = useDartCollectionStatus(true);
  const isDartRunning = dartJobData?.data?.status === 'RUNNING';
  const isAnyCollecting = collectRss.isCollecting || isDartRunning;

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

  // 전체 발행 (현재 상태 탭 + 콘텐츠 유형 필터 적용)
  const handlePublishAll = useCallback(() => {
    // 현재 필터 라벨 조합
    const statusLabel = STATUS_TABS.find((t) => t.value === activeTab)?.label ?? '전체';
    const contentTypeLabel = CONTENT_TYPE_FILTERS.find((f) => f.value === contentTypeFilter)?.label ?? '전체';
    const target = `[${statusLabel}] × [${contentTypeLabel}]`;

    const confirmed = window.confirm(
      `${target} 조건에 해당하는 모든 기사를 일괄 발행합니다.\n\n` +
        `※ 발행 불가능한 기사(이미 발행됨, REJECTED, ARCHIVED 등)는 건너뜁니다.\n` +
        `※ 콘텐츠 유형 필터(${contentTypeLabel})가 적용됩니다.\n\n` +
        `계속할까요?`,
    );
    if (!confirmed) return;

    // activeTab이 'all'이면 status 미지정 → 큐레이션 대상 5단계 전체 발행
    publishAll.mutate({
      status: activeTab === 'all' ? undefined : activeTab,
      contentType: contentTypeFilter || undefined,
    });
  }, [activeTab, contentTypeFilter, publishAll]);

  return (
    <div className="space-y-6">
      {/* 큐레이션 통계 */}
      <CurationStatsCards stats={stats} isLoading={statsLoading} />

      {/* 콘텐츠 유형 필터 */}
      <div className="flex items-center gap-2">
        <span className="text-sm font-medium text-muted-foreground">콘텐츠 유형:</span>
        <div className="flex gap-1.5">
          {CONTENT_TYPE_FILTERS.map((filter) => {
            const isActive = contentTypeFilter === filter.value;
            const Icon = filter.icon;
            return (
              <button
                key={filter.value}
                onClick={() => {
                  setContentTypeFilter(filter.value);
                  setPage(0);
                }}
                className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-medium transition-colors ${
                  isActive
                    ? 'border-primary bg-primary text-primary-foreground'
                    : 'border-border bg-background text-muted-foreground hover:bg-accent hover:text-accent-foreground'
                }`}
              >
                {Icon && <Icon className="h-3 w-3" />}
                {filter.label}
              </button>
            );
          })}
        </div>
      </div>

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
          {/* RSS 수집 진행 상태 표시 */}
          {collectRss.isCollecting && collectRss.job && (
            <div className="flex items-center gap-2 rounded-md bg-blue-50 px-3 py-1.5 text-xs text-blue-700 dark:bg-blue-950 dark:text-blue-300">
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
              <span>
                📰{' '}
                {collectRss.job.progress.currentSource
                  ? `${collectRss.job.progress.currentSource} 수집 중`
                  : '뉴스 수집 준비 중'}
                {collectRss.job.progress.totalSources > 0 && (
                  <> ({collectRss.job.progress.processedSources}/{collectRss.job.progress.totalSources})</>
                )}
              </span>
            </div>
          )}
          {/* DART 수집 진행 상태 표시 */}
          {isDartRunning && dartJobData?.data && (
            <div className="flex items-center gap-2 rounded-md bg-amber-50 px-3 py-1.5 text-xs text-amber-700 dark:bg-amber-950 dark:text-amber-300">
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
              <span>
                📋 공시 수집 중
                {dartJobData.data.progress.totalPages > 0 && (
                  <> ({dartJobData.data.progress.processedPages}/{dartJobData.data.progress.totalPages})</>
                )}
              </span>
            </div>
          )}
          {/* RSS 수집 완료 결과 배지 */}
          {collectRss.job?.status === 'COMPLETED' && collectRss.job.result && (
            <div className="flex items-center gap-2 rounded-md bg-green-50 px-3 py-1.5 text-xs text-green-700 dark:bg-green-950 dark:text-green-300">
              <CheckCircle className="h-3.5 w-3.5" />
              <span>
                뉴스 {collectRss.job.result.totalCollected}건
                {collectRss.job.result.errors.length > 0 && (
                  <>, {collectRss.job.result.errors.length}건 오류</>
                )}
              </span>
            </div>
          )}
          {/* DART 수집 완료 결과 배지 */}
          {dartJobData?.data?.status === 'COMPLETED' && dartJobData.data.result && (
            <div className="flex items-center gap-2 rounded-md bg-emerald-50 px-3 py-1.5 text-xs text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300">
              <CheckCircle className="h-3.5 w-3.5" />
              <span>
                공시 {dartJobData.data.result.totalCollected}건
              </span>
            </div>
          )}
          {/* 수집 실패 배지 */}
          {collectRss.job?.status === 'FAILED' && (
            <div className="flex items-center gap-2 rounded-md bg-red-50 px-3 py-1.5 text-xs text-red-700 dark:bg-red-950 dark:text-red-300">
              <span>뉴스 수집 실패</span>
            </div>
          )}
          {dartJobData?.data?.status === 'FAILED' && (
            <div className="flex items-center gap-2 rounded-md bg-red-50 px-3 py-1.5 text-xs text-red-700 dark:bg-red-950 dark:text-red-300">
              <span>공시 수집 실패</span>
            </div>
          )}
          {/* 수집하기 드롭다운 */}
          <DropdownMenu>
            <DropdownMenuTrigger
              disabled={isAnyCollecting}
              className="inline-flex h-8 items-center gap-1 rounded-md bg-primary px-3 text-xs font-medium text-primary-foreground shadow-sm hover:bg-primary/90 disabled:pointer-events-none disabled:opacity-50"
            >
              {isAnyCollecting ? (
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
              ) : (
                <Download className="h-3.5 w-3.5" />
              )}
              {isAnyCollecting ? '수집 중...' : '수집하기'}
              <ChevronDown className="h-3 w-3" />
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuGroup>
                <DropdownMenuLabel>수집 유형 선택</DropdownMenuLabel>
                <DropdownMenuItem
                  onClick={() => collectRss.mutate()}
                  disabled={collectRss.isCollecting || collectRss.isPending}
                >
                  <Newspaper className="mr-2 h-4 w-4" />
                  뉴스 수집 (RSS)
                </DropdownMenuItem>
                <DropdownMenuItem
                  onClick={() => triggerDart.mutate({})}
                  disabled={isDartRunning || triggerDart.isPending}
                >
                  <FileText className="mr-2 h-4 w-4" />
                  공시 수집 (DART)
                </DropdownMenuItem>
              </DropdownMenuGroup>
              <DropdownMenuSeparator />
              <DropdownMenuItem
                onClick={() => {
                  collectRss.mutate();
                  triggerDart.mutate({});
                }}
                disabled={isAnyCollecting}
              >
                <Download className="mr-2 h-4 w-4" />
                전체 수집
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
          <Button
            variant="default"
            size="sm"
            onClick={handlePublishAll}
            disabled={publishAll.isPending}
            className="gap-1 bg-green-600 text-white hover:bg-green-700"
            title="현재 탭 + 콘텐츠 유형 필터에 해당하는 모든 기사를 일괄 발행"
          >
            {publishAll.isPending ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Send className="h-3.5 w-3.5" />
            )}
            {publishAll.isPending ? '발행 중...' : '전체 발행'}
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
