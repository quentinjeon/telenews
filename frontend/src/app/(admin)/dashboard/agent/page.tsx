'use client';

import { Cpu, ExternalLink } from 'lucide-react';
import { AgentControls } from '@/features/agent/components/AgentControls';
import { AgentFewShotsCard } from '@/features/agent/components/AgentFewShotsCard';
import { AgentKpiCards } from '@/features/agent/components/AgentKpiCards';
import { AgentTraceTable } from '@/features/agent/components/AgentTraceTable';
import { useAgentHealth } from '@/features/agent/hooks/useAgent';

export default function AgentDashboardPage() {
  const { data: health, error: healthErr } = useAgentHealth();

  return (
    <div className="space-y-4 p-4 lg:p-6">
      {/* 헤더 */}
      <div className="flex items-start justify-between gap-3">
        <div>
          <h1 className="flex items-center gap-2 text-2xl font-bold">
            <Cpu className="h-6 w-6 text-primary" />
            자율 에이전트 (Agent Wallet)
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            공시·분봉 신호 → 자율 글쓰기 → Mirror·X·Telegram 발행 → 후원 reward 학습.
            데이터 소스: <code className="rounded bg-muted px-1">agent-serve</code> (:8089)
          </p>
        </div>

        {health ? (
          <div className="flex items-center gap-2 rounded-md border bg-green-50 px-3 py-1.5 text-xs text-green-700">
            <span className="inline-block h-2 w-2 rounded-full bg-green-500 animate-pulse" />
            <span className="font-medium">{health.status}</span>
            <span className="text-green-600">· {health.chain}</span>
            {health.mock_mode && (
              <span className="rounded bg-amber-100 px-1.5 py-0.5 text-[10px] font-semibold text-amber-700">
                MOCK
              </span>
            )}
          </div>
        ) : (
          <div className="rounded-md border border-destructive/30 bg-destructive/5 px-3 py-1.5 text-xs text-destructive">
            agent-serve 미연결
          </div>
        )}
      </div>

      {healthErr && (
        <div className="rounded-md border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
          ⚠ <code>http://localhost:8089</code> 연결 실패. agent 디렉토리에서{' '}
          <code className="rounded bg-amber-100 px-1">uv run agent-serve</code> 실행 후 새로고침.
        </div>
      )}

      {/* KPI */}
      <AgentKpiCards />

      {/* 제어 + 메모리 */}
      <div className="grid gap-4 lg:grid-cols-2">
        <AgentControls />
        <AgentFewShotsCard />
      </div>

      {/* trace */}
      <AgentTraceTable />

      {/* 운영 안내 */}
      <details className="rounded-md border bg-muted/20 p-3 text-xs">
        <summary className="cursor-pointer font-semibold">운영 가이드</summary>
        <ul className="mt-2 space-y-1 list-disc pl-5 text-muted-foreground">
          <li>
            tick 1회: <code className="rounded bg-muted px-1">uv run agent-tick</code>
          </li>
          <li>
            시드 추가: <code className="rounded bg-muted px-1">uv run agent-seed --target 5</code>
          </li>
          <li>
            trace 조회 (CLI): <code className="rounded bg-muted px-1">uv run agent-trace last 10</code>
          </li>
          <li>
            현재 마일스톤: M5 (Mirror mock + trace CLI 완료). 다음: M6 (web3.py wallet).
          </li>
        </ul>
      </details>
    </div>
  );
}
