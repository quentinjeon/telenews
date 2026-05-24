'use client';

import { useState } from 'react';
import Link from 'next/link';
import {
  Network,
  CheckCircle2,
  XCircle,
  Clock,
  Sparkles,
  RefreshCw,
  Users,
  AlertCircle,
  Send,
  BarChart3,
} from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import {
  useClusters,
  useClusterStats,
  useClusterDetail,
  usePublishCluster,
  useRejectCluster,
  usePublishAllPendingClusters,
  useRunClusterPipeline,
} from '@/features/clusters/hooks/useClusters';
import type { ClusterStatus, ClusterSummary } from '@/entities/cluster';
import {
  CLUSTER_STATUS_COLOR,
  CLUSTER_STATUS_LABEL,
} from '@/entities/cluster';
import { useAuthStore } from '@/features/auth/stores/authStore';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';

export default function ClustersPage() {
  const [statusFilter, setStatusFilter] = useState<ClusterStatus>('PENDING_REVIEW');
  const [selectedClusterId, setSelectedClusterId] = useState<number | null>(null);
  const { username } = useAuthStore();

  const statsQuery = useClusterStats();
  const clustersQuery = useClusters({ status: statusFilter, page: 0, size: 50 });
  const detailQuery = useClusterDetail(selectedClusterId);

  const publishMutation = usePublishCluster();
  const rejectMutation = useRejectCluster();
  const publishAllMutation = usePublishAllPendingClusters();
  const pipelineMutation = useRunClusterPipeline();

  const stats = statsQuery.data?.data;
  const clusters = clustersQuery.data?.data?.content ?? [];
  const detail = detailQuery.data?.data;

  const handlePublish = (id: number) => {
    if (!username) {
      alert('로그인이 필요합니다');
      return;
    }
    publishMutation.mutate({ id, reviewer: username });
  };

  const handleReject = (id: number) => {
    if (!username) {
      alert('로그인이 필요합니다');
      return;
    }
    const reason = window.prompt('반려 사유를 입력하세요');
    if (!reason) return;
    rejectMutation.mutate({ id, reviewer: username, reason });
  };

  const handlePublishAll = () => {
    const reviewer = username ?? 'admin';
    const pendingCount = stats?.pendingReview ?? 0;
    const confirmed = window.confirm(
      `검토 대기(PENDING_REVIEW) 상태의 모든 클러스터를 일괄 발행합니다.\n\n` +
        `※ 대상 클러스터: 약 ${pendingCount.toLocaleString()}개\n` +
        `※ 각 클러스터의 발행 가능한 멤버 기사도 함께 PUBLISHED 로 전환됩니다.\n` +
        `※ 이미 발행된 기사는 건너뜁니다.\n\n` +
        `계속할까요?`,
    );
    if (!confirmed) return;
    publishAllMutation.mutate({ reviewer });
  };

  return (
    <div className="space-y-6">
      {/* 헤더 */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold flex items-center gap-2">
            <Network className="h-6 w-6 text-primary" />
            클러스터 큐레이션
          </h1>
          <p className="text-sm text-muted-foreground mt-1">
            비슷한 주제의 기사를 묶어서 관리하고, 임계 조건 충족 클러스터를 자동/수동 발행하세요.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Link href="/dashboard/clusters/analytics">
            <Button variant="outline" className="gap-2 whitespace-nowrap">
              <BarChart3 className="h-4 w-4" />
              분석 대시보드
            </Button>
          </Link>
          {statusFilter === 'PENDING_REVIEW' && (
            <Button
              onClick={handlePublishAll}
              disabled={publishAllMutation.isPending || (stats?.pendingReview ?? 0) === 0}
              className="gap-2 bg-green-600 text-white hover:bg-green-700"
              title="검토 대기 클러스터 전체 일괄 발행"
            >
              {publishAllMutation.isPending ? (
                <RefreshCw className="h-4 w-4 animate-spin" />
              ) : (
                <Send className="h-4 w-4" />
              )}
              {publishAllMutation.isPending ? '발행 중...' : '전체 발행'}
            </Button>
          )}
          <Button
            onClick={() => pipelineMutation.mutate()}
            disabled={pipelineMutation.isPending}
            className="gap-2"
          >
            <RefreshCw className={`h-4 w-4 ${pipelineMutation.isPending ? 'animate-spin' : ''}`} />
            파이프라인 수동 실행
          </Button>
        </div>
      </div>

      {/* 통계 카드 */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
        <StatCard
          icon={<Clock className="h-5 w-5 text-yellow-600" />}
          label="검토 대기"
          value={stats?.pendingReview ?? 0}
          color="bg-yellow-50"
        />
        <StatCard
          icon={<Sparkles className="h-5 w-5 text-blue-600" />}
          label="자동 발행"
          value={stats?.autoPublishedToday ?? 0}
          color="bg-blue-50"
        />
        <StatCard
          icon={<CheckCircle2 className="h-5 w-5 text-green-600" />}
          label="발행"
          value={stats?.publishedToday ?? 0}
          color="bg-green-50"
        />
        <StatCard
          icon={<XCircle className="h-5 w-5 text-red-600" />}
          label="반려"
          value={stats?.rejected ?? 0}
          color="bg-red-50"
        />
      </div>

      {/* 상태 필터 */}
      <div className="flex flex-wrap gap-2">
        {(
          [
            'PENDING_REVIEW',
            'AUTO_PUBLISHED',
            'PUBLISHED',
            'REJECTED',
            'ARCHIVED',
          ] as ClusterStatus[]
        ).map((s) => (
          <Button
            key={s}
            variant={statusFilter === s ? 'default' : 'outline'}
            size="sm"
            onClick={() => {
              setStatusFilter(s);
              setSelectedClusterId(null);
            }}
          >
            {CLUSTER_STATUS_LABEL[s]}
          </Button>
        ))}
      </div>

      <div className="grid lg:grid-cols-2 gap-6">
        {/* 클러스터 목록 */}
        <div className="space-y-3">
          <h2 className="text-lg font-semibold">
            {CLUSTER_STATUS_LABEL[statusFilter]} ({clusters.length})
          </h2>

          {clustersQuery.isLoading ? (
            <div className="text-sm text-muted-foreground">불러오는 중...</div>
          ) : clusters.length === 0 ? (
            <Card>
              <CardContent className="py-10 text-center text-sm text-muted-foreground">
                {CLUSTER_STATUS_LABEL[statusFilter]} 상태의 클러스터가 없습니다.
              </CardContent>
            </Card>
          ) : (
            <div className="space-y-3 max-h-[calc(100vh-26rem)] overflow-y-auto pr-2">
              {clusters.map((c) => (
                <ClusterCard
                  key={c.id}
                  cluster={c}
                  selected={selectedClusterId === c.id}
                  onClick={() => setSelectedClusterId(c.id)}
                />
              ))}
            </div>
          )}
        </div>

        {/* 클러스터 상세 */}
        <div>
          <h2 className="text-lg font-semibold mb-3">상세 보기</h2>
          {!selectedClusterId ? (
            <Card>
              <CardContent className="py-10 text-center text-sm text-muted-foreground">
                좌측 목록에서 클러스터를 선택하세요.
              </CardContent>
            </Card>
          ) : detailQuery.isLoading ? (
            <div className="text-sm text-muted-foreground">불러오는 중...</div>
          ) : !detail ? (
            <Card>
              <CardContent className="py-10 text-center text-sm text-muted-foreground">
                클러스터를 찾을 수 없습니다.
              </CardContent>
            </Card>
          ) : (
            <div className="space-y-4">
              {/* 헤더 */}
              <Card>
                <CardHeader>
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex-1">
                      <CardTitle className="text-lg leading-snug">
                        {detail.cluster.label ?? '(라벨 없음)'}
                      </CardTitle>
                      <div className="flex flex-wrap gap-2 mt-2">
                        <Badge
                          className={CLUSTER_STATUS_COLOR[detail.cluster.status]}
                          variant="outline"
                        >
                          {detail.cluster.statusDisplayName}
                        </Badge>
                        <Badge variant="outline">{detail.cluster.categoryDisplayName}</Badge>
                        <Badge variant="outline">
                          <Users className="h-3 w-3 mr-1" />
                          {detail.cluster.memberCount}건 / {detail.cluster.sourceCount}매체
                        </Badge>
                        {detail.cluster.hasTrustedSource && (
                          <Badge variant="outline" className="bg-emerald-50 text-emerald-700 border-emerald-300">
                            신뢰 매체 포함
                          </Badge>
                        )}
                        {detail.cluster.isAutoPublishEligible &&
                          detail.cluster.status === 'PENDING_REVIEW' && (
                            <Badge variant="outline" className="bg-purple-50 text-purple-700 border-purple-300">
                              자동발행 적격
                            </Badge>
                          )}
                      </div>
                    </div>
                  </div>
                </CardHeader>
                <CardContent>
                  <div className="grid grid-cols-2 gap-2 text-xs text-muted-foreground">
                    <div>
                      평균 중요도: <span className="font-medium text-foreground">{(detail.cluster.avgImportance * 100).toFixed(0)}%</span>
                    </div>
                    <div>
                      최초 수집:{' '}
                      <span className="font-medium text-foreground">
                        {formatDistanceToNow(new Date(detail.cluster.firstSeenAt), {
                          addSuffix: true,
                          locale: ko,
                        })}
                      </span>
                    </div>
                  </div>
                  {detail.cluster.status === 'PENDING_REVIEW' && (
                    <div className="flex gap-2 mt-4 pt-4 border-t">
                      <Button
                        onClick={() => handlePublish(detail.cluster.id)}
                        disabled={publishMutation.isPending}
                        className="flex-1"
                      >
                        <CheckCircle2 className="h-4 w-4 mr-1" /> 발행
                      </Button>
                      <Button
                        variant="destructive"
                        onClick={() => handleReject(detail.cluster.id)}
                        disabled={rejectMutation.isPending}
                        className="flex-1"
                      >
                        <XCircle className="h-4 w-4 mr-1" /> 반려
                      </Button>
                    </div>
                  )}
                </CardContent>
              </Card>

              {/* 멤버 기사 목록 */}
              <Card>
                <CardHeader>
                  <CardTitle className="text-sm">멤버 기사 ({detail.members.length}건)</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2">
                  {detail.members.map((m) => (
                    <div
                      key={m.articleId}
                      className={`p-3 rounded-lg border ${m.isRepresentative ? 'bg-primary/5 border-primary/30' : 'bg-card'}`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <a
                          href={`/articles/${m.articleId}`}
                          target="_blank"
                          rel="noreferrer"
                          className="text-sm font-medium hover:underline line-clamp-2 flex-1"
                        >
                          {m.title}
                        </a>
                        {m.isRepresentative && (
                          <Badge variant="outline" className="shrink-0 text-xs">
                            대표
                          </Badge>
                        )}
                      </div>
                      <div className="flex items-center gap-3 mt-2 text-xs text-muted-foreground">
                        <span>{m.sourceName}</span>
                        <span>·</span>
                        <span>유사도 {(m.similarity * 100).toFixed(0)}%</span>
                        <span>·</span>
                        <span>중요도 {(m.importanceScore * 100).toFixed(0)}%</span>
                        <span>·</span>
                        <span>{m.articleStatus}</span>
                      </div>
                    </div>
                  ))}
                </CardContent>
              </Card>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

// ─── Subcomponents ───

function StatCard({
  icon,
  label,
  value,
  color,
}: {
  icon: React.ReactNode;
  label: string;
  value: number;
  color: string;
}) {
  return (
    <Card className={color}>
      <CardContent className="py-4">
        <div className="flex items-center gap-3">
          {icon}
          <div>
            <div className="text-xs text-muted-foreground">{label}</div>
            <div className="text-2xl font-bold">{value.toLocaleString()}</div>
          </div>
        </div>
      </CardContent>
    </Card>
  );
}

function ClusterCard({
  cluster,
  selected,
  onClick,
}: {
  cluster: ClusterSummary;
  selected: boolean;
  onClick: () => void;
}) {
  return (
    <Card
      onClick={onClick}
      className={`cursor-pointer transition-all hover:shadow-md ${
        selected ? 'ring-2 ring-primary border-primary' : ''
      }`}
    >
      <CardContent className="py-4">
        <div className="flex items-start gap-2">
          <div className="flex-1 min-w-0">
            <h3 className="font-medium text-sm leading-snug line-clamp-2">
              {cluster.label ?? '(라벨 없음)'}
            </h3>
            <div className="flex flex-wrap items-center gap-1.5 mt-2 text-xs">
              <Badge variant="outline" className="shrink-0">
                {cluster.categoryDisplayName}
              </Badge>
              <Badge variant="outline" className="shrink-0">
                <Users className="h-2.5 w-2.5 mr-1" />
                {cluster.memberCount}
              </Badge>
              {cluster.hasTrustedSource && (
                <span className="text-emerald-600">✓ 신뢰</span>
              )}
              {cluster.isAutoPublishEligible && cluster.status === 'PENDING_REVIEW' && (
                <span className="text-purple-600 inline-flex items-center gap-0.5">
                  <Sparkles className="h-2.5 w-2.5" />
                  적격
                </span>
              )}
            </div>
            <div className="text-xs text-muted-foreground mt-1.5">
              {formatDistanceToNow(new Date(cluster.lastUpdatedAt), {
                addSuffix: true,
                locale: ko,
              })}
              · 중요도 {(cluster.avgImportance * 100).toFixed(0)}%
            </div>
          </div>
        </div>
      </CardContent>
    </Card>
  );
}
