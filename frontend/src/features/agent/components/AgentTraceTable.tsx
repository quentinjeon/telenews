'use client';

import { useState } from 'react';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import { ChevronRight, ExternalLink, Loader2 } from 'lucide-react';
import { Badge } from '@/components/ui/badge';
import { Card } from '@/components/ui/card';
import { AGENT_OUTCOME_COLOR, AGENT_OUTCOME_LABEL } from '@/entities/agent';
import { useAgentTraces } from '../hooks/useAgent';
import { AgentTraceDetailDialog } from './AgentTraceDetailDialog';

export function AgentTraceTable() {
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const { data, isLoading, error } = useAgentTraces(30);

  return (
    <Card className="p-4">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold">최근 trace 30개</h3>
        {isLoading && <Loader2 className="h-4 w-4 animate-spin text-muted-foreground" />}
      </div>

      {error && (
        <p className="mt-3 text-sm text-destructive">trace 로드 실패</p>
      )}

      {data && data.data.length === 0 && (
        <p className="mt-3 text-sm text-muted-foreground">
          아직 trace 가 없습니다. <code className="rounded bg-muted px-1">uv run agent-tick</code> 실행
        </p>
      )}

      {data && data.data.length > 0 && (
        <div className="mt-3 overflow-x-auto">
          <table className="w-full text-xs">
            <thead className="border-b text-left text-muted-foreground">
              <tr>
                <th className="py-2 pr-2">시각</th>
                <th className="py-2 pr-2">outcome</th>
                <th className="py-2 pr-2">cluster</th>
                <th className="py-2 pr-2">category</th>
                <th className="py-2 pr-2">angle</th>
                <th className="py-2 pr-2">채널</th>
                <th className="py-2 pr-2">reward</th>
                <th className="py-2 pr-2">excerpt</th>
                <th className="py-2"></th>
              </tr>
            </thead>
            <tbody>
              {data.data.map((t) => (
                <tr
                  key={t.trace_id}
                  className="cursor-pointer border-b last:border-0 hover:bg-muted/50"
                  onClick={() => setSelectedId(t.trace_id)}
                >
                  <td className="py-2 pr-2 text-muted-foreground">
                    {formatDistanceToNow(new Date(t.started_at), { addSuffix: true, locale: ko })}
                  </td>
                  <td className="py-2 pr-2">
                    <Badge variant="outline" className={`text-[10px] ${AGENT_OUTCOME_COLOR[t.outcome]}`}>
                      {AGENT_OUTCOME_LABEL[t.outcome]}
                    </Badge>
                  </td>
                  <td className="py-2 pr-2 tabular-nums">{t.cluster_id ?? '—'}</td>
                  <td className="py-2 pr-2">{t.cluster_category ?? '—'}</td>
                  <td className="py-2 pr-2 text-muted-foreground">{t.angle ?? '—'}</td>
                  <td className="py-2 pr-2 font-mono text-[10px]">
                    {channelSymbol(t.mirror_status)}/{channelSymbol(t.x_status)}/
                    {channelSymbol(t.telegram_status)}
                  </td>
                  <td className="py-2 pr-2 tabular-nums">
                    {t.reward_usdc ? `${Number(t.reward_usdc).toFixed(2)}` : '—'}
                  </td>
                  <td className="max-w-[300px] truncate py-2 pr-2 text-muted-foreground">
                    {t.content_excerpt ?? '—'}
                  </td>
                  <td className="py-2">
                    <ChevronRight className="h-3 w-3 text-muted-foreground" />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <AgentTraceDetailDialog
        traceId={selectedId}
        open={selectedId !== null}
        onOpenChange={(o) => !o && setSelectedId(null)}
      />
    </Card>
  );
}

function channelSymbol(status: string | null): string {
  if (status === 'SUCCESS') return '✓';
  if (status === 'FAILED') return '✗';
  if (status === 'DISABLED') return '–';
  if (status === 'SKIPPED') return '·';
  return '—';
}
