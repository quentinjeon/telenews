'use client';

import { AlertTriangle, Power } from 'lucide-react';
import { Card } from '@/components/ui/card';
import { Switch } from '@/components/ui/switch';
import { useAgentState, useUpdateAgentState } from '../hooks/useAgent';

export function AgentControls() {
  const { data, isLoading, error } = useAgentState();
  const update = useUpdateAgentState();

  if (isLoading) return null;
  if (error || !data) return null;

  return (
    <Card className="p-4">
      <div className="flex items-center gap-2">
        <Power className="h-4 w-4 text-muted-foreground" />
        <h3 className="text-sm font-semibold">제어</h3>
      </div>

      <div className="mt-3 space-y-3">
        <ToggleRow
          label="에이전트 활성 (AGENT_ENABLED)"
          description="끄면 모든 tick 이 즉시 abort. kill-switch 자동 발동도 같은 상태."
          checked={data.agent_enabled}
          onChange={(v) => update.mutate({ agent_enabled: v })}
          critical
        />

        {!data.agent_enabled && data.kill_reason && (
          <div className="flex items-start gap-2 rounded-md border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <div>
              <div className="font-semibold">kill-switch 발동 사유</div>
              <div className="font-mono mt-1">{data.kill_reason}</div>
            </div>
          </div>
        )}

        <div className="my-2 h-px bg-border" />

        <ToggleRow
          label="Mirror.xyz 발행"
          description="본진 채널 — onchain 후원 수령. 끄면 글이 만들어져도 발행 안 됨."
          checked={data.publish_mirror}
          onChange={(v) => update.mutate({ publish_mirror: v })}
        />
        <ToggleRow
          label="X(Twitter) Thread"
          description="도달 채널 (M7.5 구현 예정 — 현재 DISABLED 상태)."
          checked={data.publish_x}
          onChange={(v) => update.mutate({ publish_x: v })}
        />
        <ToggleRow
          label="Telegram Channel"
          description="알림 채널 (M7.5 구현 예정 — 현재 DISABLED 상태)."
          checked={data.publish_telegram}
          onChange={(v) => update.mutate({ publish_telegram: v })}
        />

        {(data.review_fail_streak > 0 || data.zero_reward_streak > 0) && (
          <>
            <div className="my-2 h-px bg-border" />
            <div className="flex flex-wrap gap-2">
              {data.review_fail_streak > 0 && (
                <button
                  type="button"
                  onClick={() => update.mutate({ reset_review_fail_streak: true })}
                  className="rounded-md border bg-muted/40 px-3 py-1.5 text-xs hover:bg-muted"
                >
                  review_fail_streak 리셋 ({data.review_fail_streak})
                </button>
              )}
              {data.zero_reward_streak > 0 && (
                <button
                  type="button"
                  onClick={() => update.mutate({ reset_zero_reward_streak: true })}
                  className="rounded-md border bg-muted/40 px-3 py-1.5 text-xs hover:bg-muted"
                >
                  zero_reward_streak 리셋 ({data.zero_reward_streak})
                </button>
              )}
            </div>
          </>
        )}
      </div>
    </Card>
  );
}

function ToggleRow({
  label,
  description,
  checked,
  onChange,
  critical,
}: {
  label: string;
  description: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  critical?: boolean;
}) {
  return (
    <div className="flex items-start justify-between gap-3 rounded-md border bg-background p-3">
      <div className="flex-1">
        <div className={`text-sm font-medium ${critical ? 'text-foreground' : ''}`}>{label}</div>
        <p className="mt-0.5 text-xs text-muted-foreground">{description}</p>
      </div>
      <Switch checked={checked} onCheckedChange={onChange} />
    </div>
  );
}
