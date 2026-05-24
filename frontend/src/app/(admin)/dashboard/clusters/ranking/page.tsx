'use client';

import { useState } from 'react';
import { Sliders } from 'lucide-react';
import { RankingSettingsForm } from '@/features/admin/cluster-ranking/components/RankingSettingsForm';
import { LivePreviewPanel } from '@/features/admin/cluster-ranking/components/LivePreviewPanel';
import type { ClusterRankingSettingsMap } from '@/features/admin/cluster-ranking/types';

/**
 * 어드민 — 클러스터 트렌딩 랭킹 가중치 튜닝 페이지
 * - 왼쪽: 슬라이더로 가중치 조정
 * - 오른쪽: 디바운스된 실시간 미리보기 top-12
 */
export default function ClusterRankingPage() {
  const [weights, setWeights] = useState<ClusterRankingSettingsMap | null>(null);

  return (
    <div className="mx-auto max-w-7xl px-4 py-6">
      <div className="mb-6">
        <h1 className="flex items-center gap-2 text-2xl font-bold tracking-tight">
          <Sliders className="h-6 w-6 text-primary" /> 트렌딩 랭킹 튜닝
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          가중치를 조정하면 우측 패널에 top-12 클러스터가 실시간으로 재정렬됩니다. 저장 전까지는
          서비스 사용자에게 영향이 없습니다.
        </p>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <RankingSettingsForm onLocalChange={setWeights} />
        <LivePreviewPanel weights={weights} />
      </div>
    </div>
  );
}
