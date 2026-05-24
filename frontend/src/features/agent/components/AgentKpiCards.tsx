'use client';

import { Activity, AlertCircle, CheckCircle2, Loader2, Send, Sparkles } from 'lucide-react';
import { Card } from '@/components/ui/card';
import { useAgentStats } from '../hooks/useAgent';

export function AgentKpiCards() {
  const { data, isLoading, error } = useAgentStats();

  if (isLoading) {
    return (
      <div className="flex justify-center py-6 text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" />
      </div>
    );
  }
  if (error || !data) {
    return (
      <div className="rounded-md border border-destructive/30 bg-destructive/5 p-4 text-sm text-destructive">
        agent-serve(:8089) 연결 실패 — 에이전트 서버가 떠 있는지 확인하세요.
      </div>
    );
  }

  const items = [
    {
      label: '오늘 발행',
      value: `${data.today_published} / ${data.daily_limit}`,
      icon: Send,
      tone: data.today_published >= data.daily_limit ? 'amber' : 'green',
    },
    {
      label: '전체 발행 (누적)',
      value: data.total_published.toString(),
      icon: CheckCircle2,
      tone: 'blue',
    },
    {
      label: 'review 실패 streak',
      value: `${data.review_fail_streak} / ${data.review_fail_kill_streak}`,
      icon: AlertCircle,
      tone: data.review_fail_streak > 0 ? 'amber' : 'slate',
    },
    {
      label: 'reward 0 streak',
      value: `${data.zero_reward_streak} / ${data.zero_reward_pause_streak}`,
      icon: Activity,
      tone: data.zero_reward_streak > 0 ? 'amber' : 'slate',
    },
    {
      label: 'few-shot 메모리',
      value: `${data.few_shots_count} (pinned ${data.few_shots_pinned})`,
      icon: Sparkles,
      tone: 'violet',
    },
    {
      label: 'reward 누적',
      value: `${data.total_reward_usdc.toFixed(2)} USDC`,
      icon: CheckCircle2,
      tone: data.total_reward_usdc > 0 ? 'green' : 'slate',
    },
  ];

  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-3">
      {items.map((it) => (
        <Card key={it.label} className="p-4">
          <div className="flex items-start justify-between">
            <div className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
              {it.label}
            </div>
            <it.icon className={`h-4 w-4 ${toneIconColor(it.tone)}`} />
          </div>
          <div className="mt-2 text-2xl font-bold tabular-nums">{it.value}</div>
        </Card>
      ))}
    </div>
  );
}

function toneIconColor(tone: string): string {
  switch (tone) {
    case 'green':
      return 'text-green-500';
    case 'amber':
      return 'text-amber-500';
    case 'blue':
      return 'text-blue-500';
    case 'violet':
      return 'text-violet-500';
    default:
      return 'text-slate-400';
  }
}
