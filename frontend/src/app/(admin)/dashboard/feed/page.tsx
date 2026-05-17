'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { ApiResponse } from '@/entities/common';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { toast } from 'sonner';
import { Eye, TrendingUp, Zap, BarChart3, RefreshCw } from 'lucide-react';

// ─── 타입 ───
interface TopArticle {
  articleId: number;
  title: string;
  viewCount: number;
  importanceScore: number;
  category: string;
  publishedAt: string | null;
}

interface CategoryStat {
  category: string;
  totalViews: number;
  articleCount: number;
  avgViews: number;
}

interface FeedStats {
  topArticles: TopArticle[];
  categoryStats: CategoryStat[];
  generatedAt: string;
}

interface PublishRule {
  id: number;
  name: string;
  description: string | null;
  ruleType: string;
  ruleTypeDisplayName: string;
  conditionJson: string;
  isActive: boolean;
  priority: number;
}

interface AutoPublishResult {
  published: number;
  skipped: number;
  failed: number;
  total: number;
}

// ─── API ───
const feedApi = {
  getStats: () =>
    apiClient.get<ApiResponse<FeedStats>>('/api/v1/admin/feed/stats').then((r) => r.data),
  getRules: () =>
    apiClient.get<ApiResponse<PublishRule[]>>('/api/v1/admin/feed/rules').then((r) => r.data),
  toggleRule: (id: number) =>
    apiClient.patch<ApiResponse<PublishRule>>(`/api/v1/admin/feed/rules/${id}/toggle`).then((r) => r.data),
  triggerAutoPublish: (batchSize = 50) =>
    apiClient.post<ApiResponse<AutoPublishResult>>(`/api/v1/admin/feed/auto-publish?batchSize=${batchSize}`).then((r) => r.data),
};

const CATEGORY_LABELS: Record<string, string> = {
  ECONOMY: '경제', TECH: '기술', POLITICS: '정치', CRYPTO: '암호화폐',
  STARTUP: '스타트업', REAL_ESTATE: '부동산', ENERGY: '에너지', OTHERS: '기타',
};

// ─── 페이지 ───
export default function FeedManagementPage() {
  const queryClient = useQueryClient();

  const statsQuery = useQuery({
    queryKey: ['admin', 'feed', 'stats'],
    queryFn: feedApi.getStats,
    refetchInterval: 60_000,
  });

  const rulesQuery = useQuery({
    queryKey: ['admin', 'feed', 'rules'],
    queryFn: feedApi.getRules,
  });

  const toggleMutation = useMutation({
    mutationFn: (id: number) => feedApi.toggleRule(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'feed', 'rules'] });
      toast.success('규칙 상태가 변경되었습니다');
    },
    onError: () => toast.error('규칙 변경에 실패했습니다'),
  });

  const autoPublishMutation = useMutation({
    mutationFn: () => feedApi.triggerAutoPublish(),
    onSuccess: (data) => {
      const result = data.data;
      if (!result) return;
      toast.success(`자동 발행 완료: ${result.published}건 발행, ${result.skipped}건 스킵`);
      queryClient.invalidateQueries({ queryKey: ['admin', 'feed'] });
    },
    onError: () => toast.error('자동 발행 실행에 실패했습니다'),
  });

  const stats = statsQuery.data?.data;
  const rules = rulesQuery.data?.data ?? [];

  return (
    <div className="space-y-6">
      {/* 헤더 */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">피드 관리</h1>
          <p className="mt-1 text-muted-foreground">
            자동 발행 규칙 관리 및 열람 통계를 확인합니다.
          </p>
        </div>
        <Button
          onClick={() => autoPublishMutation.mutate()}
          disabled={autoPublishMutation.isPending}
          className="gap-2"
        >
          <Zap className="h-4 w-4" />
          {autoPublishMutation.isPending ? '발행 중...' : '지금 자동 발행'}
        </Button>
      </div>

      {/* 자동 발행 규칙 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Zap className="h-4 w-4 text-blue-500" />
            자동 발행 규칙
          </CardTitle>
        </CardHeader>
        <CardContent>
          {rulesQuery.isLoading ? (
            <div className="flex h-24 items-center justify-center text-muted-foreground">
              로딩 중...
            </div>
          ) : (
            <div className="space-y-3">
              {rules.map((rule) => (
                <div
                  key={rule.id}
                  className="flex items-center justify-between rounded-lg border p-3"
                >
                  <div className="flex-1 min-w-0 mr-4">
                    <div className="flex items-center gap-2 mb-0.5">
                      <span className="font-medium text-sm">{rule.name}</span>
                      <Badge variant="outline" className="text-xs">
                        {rule.ruleTypeDisplayName}
                      </Badge>
                      <span className="text-xs text-muted-foreground">우선순위 {rule.priority}</span>
                    </div>
                    {rule.description && (
                      <p className="text-xs text-muted-foreground">{rule.description}</p>
                    )}
                    <code className="text-xs text-blue-600 mt-0.5 block">{rule.conditionJson}</code>
                  </div>
                  <Switch
                    checked={rule.isActive}
                    onCheckedChange={() => toggleMutation.mutate(rule.id)}
                    disabled={toggleMutation.isPending}
                  />
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* 인기 기사 Top 10 */}
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle className="flex items-center gap-2 text-base">
              <TrendingUp className="h-4 w-4 text-orange-500" />
              인기 기사 Top 10
            </CardTitle>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => queryClient.invalidateQueries({ queryKey: ['admin', 'feed', 'stats'] })}
              className="gap-1"
            >
              <RefreshCw className="h-3 w-3" />
              새로고침
            </Button>
          </div>
        </CardHeader>
        <CardContent>
          {statsQuery.isLoading ? (
            <div className="flex h-24 items-center justify-center text-muted-foreground">
              로딩 중...
            </div>
          ) : !stats?.topArticles.length ? (
            <p className="text-center text-sm text-muted-foreground py-8">
              열람 데이터가 없습니다. 사용자가 기사를 읽으면 집계됩니다.
            </p>
          ) : (
            <div className="space-y-2">
              {stats.topArticles.map((article, idx) => (
                <div
                  key={article.articleId}
                  className="flex items-center gap-3 rounded-lg p-2 hover:bg-muted/50"
                >
                  <span className="w-6 shrink-0 text-center text-sm font-bold text-muted-foreground">
                    {idx + 1}
                  </span>
                  <div className="flex-1 min-w-0">
                    <p className="truncate text-sm font-medium">{article.title}</p>
                    <div className="flex items-center gap-2 text-xs text-muted-foreground mt-0.5">
                      <span>{CATEGORY_LABELS[article.category] ?? article.category}</span>
                      <span>중요도 {Math.round(article.importanceScore * 100)}%</span>
                    </div>
                  </div>
                  <div className="flex items-center gap-1 shrink-0 text-sm font-medium">
                    <Eye className="h-3.5 w-3.5 text-muted-foreground" />
                    {article.viewCount.toLocaleString()}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* 카테고리별 통계 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <BarChart3 className="h-4 w-4 text-purple-500" />
            카테고리별 열람 통계
          </CardTitle>
        </CardHeader>
        <CardContent>
          {!stats?.categoryStats.length ? (
            <p className="text-center text-sm text-muted-foreground py-8">
              열람 데이터가 없습니다.
            </p>
          ) : (
            <div className="space-y-3">
              {stats.categoryStats.map((stat) => {
                const maxViews = Math.max(...stats.categoryStats.map((s) => s.totalViews), 1);
                const pct = Math.round((stat.totalViews / maxViews) * 100);
                return (
                  <div key={stat.category}>
                    <div className="mb-1 flex items-center justify-between text-sm">
                      <span className="font-medium">
                        {CATEGORY_LABELS[stat.category] ?? stat.category}
                      </span>
                      <span className="text-muted-foreground">
                        {stat.totalViews.toLocaleString()}회 · {stat.articleCount}건 · 평균 {stat.avgViews.toFixed(1)}회
                      </span>
                    </div>
                    <div className="h-2 w-full overflow-hidden rounded-full bg-muted">
                      <div
                        className="h-full rounded-full bg-primary transition-all"
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
