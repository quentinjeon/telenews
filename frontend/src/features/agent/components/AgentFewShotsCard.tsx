'use client';

import { Pin, Sparkles } from 'lucide-react';
import { Card } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { useAgentFewShots } from '../hooks/useAgent';

export function AgentFewShotsCard() {
  const { data, isLoading } = useAgentFewShots();

  return (
    <Card className="p-4">
      <div className="flex items-center gap-2">
        <Sparkles className="h-4 w-4 text-violet-500" />
        <h3 className="text-sm font-semibold">few-shot 메모리</h3>
        {data && (
          <Badge variant="outline" className="ml-auto text-[10px]">
            {data.total} · pinned {data.pinned}
          </Badge>
        )}
      </div>

      {isLoading && <p className="mt-3 text-sm text-muted-foreground">로딩 중…</p>}

      {data && data.data.length === 0 && (
        <p className="mt-3 text-sm text-muted-foreground">
          비어있음. <code className="rounded bg-muted px-1">uv run agent-seed</code> 로 초기 시드 생성
        </p>
      )}

      {data && data.data.length > 0 && (
        <ul className="mt-3 divide-y divide-border text-xs">
          {data.data.slice(0, 10).map((fs) => (
            <li key={fs.id} className="flex items-start gap-2 py-2">
              {fs.pinned && <Pin className="mt-0.5 h-3 w-3 shrink-0 text-amber-500" aria-hidden />}
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1 text-[10px] text-muted-foreground">
                  <span>{fs.category}</span>
                  <span>·</span>
                  <span>{fs.disclosure_type}</span>
                  <span>·</span>
                  <span>{fs.impact_direction}</span>
                  <span className="ml-auto tabular-nums">{fs.reward_usdc.toFixed(2)} USDC</span>
                </div>
                <div className="mt-0.5 line-clamp-2 text-foreground">
                  {fs.content.replace(/\n+/g, ' ').slice(0, 160)}
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}
