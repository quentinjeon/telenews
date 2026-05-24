'use client';

import { useEffect, useState } from 'react';
import { Save, RotateCcw, Loader2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Switch } from '@/components/ui/switch';
import {
  useClusterRankingSettings,
  useUpdateClusterRankingSettings,
} from '../hooks/useClusterRankingSettings';
import { SETTING_LABELS, type ClusterRankingSettingsMap } from '../types';

const DEFAULTS: ClusterRankingSettingsMap = {
  CLUSTER_RANK_MEMBER_WEIGHT: '0.30',
  CLUSTER_RANK_VELOCITY_WEIGHT: '0.25',
  CLUSTER_RANK_CTR_WEIGHT: '0.15',
  CLUSTER_RANK_STOCK_IMPACT_WEIGHT: '0.20',
  CLUSTER_RANK_TRUST_WEIGHT: '0.10',
  CLUSTER_RANK_RECENCY_DECAY: '0.087',
  CLUSTER_MMR_LAMBDA: '0.7',
  CLUSTER_EXPLORATION_SLOT_COUNT: '2',
  CLUSTER_RANK_TOPN_BEFORE_MMR: '30',
  CLUSTER_RANK_ENABLED: 'true',
};

const WEIGHT_KEYS = [
  'CLUSTER_RANK_MEMBER_WEIGHT',
  'CLUSTER_RANK_VELOCITY_WEIGHT',
  'CLUSTER_RANK_CTR_WEIGHT',
  'CLUSTER_RANK_STOCK_IMPACT_WEIGHT',
  'CLUSTER_RANK_TRUST_WEIGHT',
] as const;

interface Props {
  onLocalChange?: (weights: ClusterRankingSettingsMap) => void;
}

export function RankingSettingsForm({ onLocalChange }: Props) {
  const { data: serverSettings, isLoading } = useClusterRankingSettings();
  const updateMut = useUpdateClusterRankingSettings();
  const [local, setLocal] = useState<ClusterRankingSettingsMap>({ ...DEFAULTS });

  useEffect(() => {
    if (serverSettings) setLocal((prev) => ({ ...prev, ...serverSettings }));
  }, [serverSettings]);

  useEffect(() => {
    onLocalChange?.(local);
  }, [local, onLocalChange]);

  const setKey = (key: string, value: string) =>
    setLocal((p) => ({ ...p, [key]: value }));

  const handleReset = () => setLocal({ ...DEFAULTS });

  const handleSave = () => updateMut.mutate(local);

  const weightSum = WEIGHT_KEYS.reduce(
    (acc, k) => acc + (parseFloat(local[k] ?? '0') || 0),
    0,
  );
  const weightSumPretty = weightSum.toFixed(2);
  const weightWarn = Math.abs(weightSum - 1.0) > 0.05;

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <CardTitle className="text-lg">랭킹 가중치 / 정책</CardTitle>
        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={handleReset}>
            <RotateCcw className="mr-1 h-4 w-4" /> 기본값
          </Button>
          <Button size="sm" onClick={handleSave} disabled={updateMut.isPending}>
            {updateMut.isPending ? (
              <Loader2 className="mr-1 h-4 w-4 animate-spin" />
            ) : (
              <Save className="mr-1 h-4 w-4" />
            )}
            저장
          </Button>
        </div>
      </CardHeader>
      <CardContent className="space-y-5">
        {isLoading && (
          <div className="text-sm text-muted-foreground">설정 불러오는 중...</div>
        )}

        <div className="flex items-center justify-between rounded-md border bg-muted/30 p-3">
          <div>
            <div className="text-sm font-semibold">새 알고리즘 활성화</div>
            <div className="text-xs text-muted-foreground">
              꺼두면 기존 trending_score 정렬로 폴백
            </div>
          </div>
          <Switch
            checked={local.CLUSTER_RANK_ENABLED === 'true'}
            onCheckedChange={(v) => setKey('CLUSTER_RANK_ENABLED', v ? 'true' : 'false')}
          />
        </div>

        <div className="rounded-md border p-3">
          <div className="mb-2 flex items-center justify-between text-xs">
            <span className="font-semibold">가중치 합</span>
            <span
              className={`tabular-nums font-medium ${weightWarn ? 'text-orange-600' : 'text-emerald-600'}`}
            >
              {weightSumPretty} / 1.00 {weightWarn && '⚠'}
            </span>
          </div>
          <div className="text-[11px] text-muted-foreground">
            합이 1.0에서 멀어지면 점수 스케일이 왜곡될 수 있습니다.
          </div>
        </div>

        {Object.entries(SETTING_LABELS).map(([key, meta]) => {
          const val = parseFloat(local[key] ?? '0') || 0;
          return (
            <div key={key} className="space-y-1.5">
              <div className="flex items-center justify-between">
                <label className="text-sm font-medium" htmlFor={key}>
                  {meta.label}
                </label>
                <span className="text-xs font-bold tabular-nums">
                  {Number.isInteger(meta.step) ? val.toFixed(0) : val.toFixed(meta.step < 0.1 ? 3 : 2)}
                </span>
              </div>
              <input
                id={key}
                type="range"
                min={meta.min}
                max={meta.max}
                step={meta.step}
                value={val}
                onChange={(e) => setKey(key, e.target.value)}
                className="w-full accent-primary"
              />
              <div className="text-[11px] text-muted-foreground">{meta.help}</div>
            </div>
          );
        })}
      </CardContent>
    </Card>
  );
}
