'use client';

import { Eye, Loader2 } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { TrendingClusterCard } from '@/features/clusters/components/TrendingClusterCard';
import { useDebouncedRankingPreview } from '../hooks/useClusterRankingSettings';
import type { ClusterRankingSettingsMap } from '../types';

interface Props {
  weights: ClusterRankingSettingsMap | null;
}

export function LivePreviewPanel({ weights }: Props) {
  const { data, isLoading, isFetching } = useDebouncedRankingPreview(
    { weights: weights ?? undefined, limit: 12, windowHours: 24, minMembers: 1 },
    500,
  );

  const clusters = data ?? [];

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <CardTitle className="text-lg">
          <Eye className="mr-1 inline-block h-4 w-4" /> 실시간 미리보기 (top 12)
        </CardTitle>
        {isFetching && (
          <Loader2 className="h-4 w-4 animate-spin text-muted-foreground" />
        )}
      </CardHeader>
      <CardContent>
        {isLoading && !data && (
          <div className="flex h-32 items-center justify-center text-sm text-muted-foreground">
            <Loader2 className="mr-2 h-4 w-4 animate-spin" /> 미리보기 계산 중...
          </div>
        )}

        {!isLoading && clusters.length === 0 && (
          <div className="flex h-32 items-center justify-center text-sm text-muted-foreground">
            슬라이더를 움직이면 결과가 나타납니다.
          </div>
        )}

        {clusters.length > 0 && (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {clusters.map((c) => (
              <TrendingClusterCard key={c.id} cluster={c} compact />
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
