'use client';

import { Loader2 } from 'lucide-react';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Badge } from '@/components/ui/badge';
import { AGENT_OUTCOME_COLOR, AGENT_OUTCOME_LABEL } from '@/entities/agent';
import { useAgentTrace } from '../hooks/useAgent';

interface Props {
  traceId: string | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function AgentTraceDetailDialog({ traceId, open, onOpenChange }: Props) {
  const { data, isLoading } = useAgentTrace(open ? traceId : null);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-3xl max-h-[85vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle className="font-mono text-sm">{traceId ?? 'trace'}</DialogTitle>
        </DialogHeader>

        {isLoading && (
          <div className="flex justify-center py-10 text-muted-foreground">
            <Loader2 className="h-5 w-5 animate-spin" />
          </div>
        )}

        {data && (
          <div className="space-y-4">
            {/* 헤드 */}
            <div className="grid grid-cols-2 gap-2 rounded-md border bg-muted/20 p-3 text-xs sm:grid-cols-3">
              <Field label="outcome">
                <Badge variant="outline" className={AGENT_OUTCOME_COLOR[data.trace.outcome]}>
                  {AGENT_OUTCOME_LABEL[data.trace.outcome]}
                </Badge>
              </Field>
              <Field label="cluster">{data.trace.cluster_id ?? '—'}</Field>
              <Field label="category">{data.trace.cluster_category ?? '—'}</Field>
              <Field label="angle">{data.trace.angle ?? '—'}</Field>
              <Field label="est_value">{data.trace.est_value ?? '—'}</Field>
              <Field label="disclosure">{data.trace.disclosure_type ?? '—'}</Field>
              <Field label="mirror">
                <span className="font-mono">{data.trace.mirror_status ?? '—'}</span>
              </Field>
              <Field label="x">
                <span className="font-mono">{data.trace.x_status ?? '—'}</span>
              </Field>
              <Field label="telegram">
                <span className="font-mono">{data.trace.telegram_status ?? '—'}</span>
              </Field>
              {data.trace.mirror_url && (
                <Field label="mirror_url" wide>
                  <a
                    className="break-all text-primary hover:underline"
                    href={data.trace.mirror_url.startsWith('mock://') ? '#' : data.trace.mirror_url}
                  >
                    {data.trace.mirror_url}
                  </a>
                </Field>
              )}
              {data.trace.outcome_detail && (
                <Field label="detail" wide>
                  <span className="text-muted-foreground">{data.trace.outcome_detail}</span>
                </Field>
              )}
            </div>

            {/* steps */}
            <div className="rounded-md border">
              <div className="border-b bg-muted/40 px-3 py-2 text-xs font-semibold">
                steps ({data.steps.length})
              </div>
              <ul className="divide-y divide-border">
                {data.steps.map((s) => (
                  <li key={s.order} className="px-3 py-2 text-xs">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-[10px] text-muted-foreground">
                        {s.ts.slice(11, 23)}
                      </span>
                      <span className="font-semibold">
                        {s.stage}.{s.event}
                      </span>
                    </div>
                    {Object.keys(s.payload).length > 0 && (
                      <pre className="mt-1 overflow-x-auto whitespace-pre-wrap rounded bg-muted/40 p-2 text-[10px] text-muted-foreground">
                        {JSON.stringify(s.payload, null, 2)}
                      </pre>
                    )}
                  </li>
                ))}
              </ul>
            </div>

            {/* content */}
            {data.trace.content && (
              <div className="rounded-md border">
                <div className="border-b bg-muted/40 px-3 py-2 text-xs font-semibold">
                  content ({data.trace.content.length} chars)
                </div>
                <pre className="overflow-x-auto whitespace-pre-wrap p-3 text-xs leading-relaxed">
                  {data.trace.content}
                </pre>
              </div>
            )}
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}

function Field({
  label,
  children,
  wide,
}: {
  label: string;
  children: React.ReactNode;
  wide?: boolean;
}) {
  return (
    <div className={wide ? 'col-span-2 sm:col-span-3' : ''}>
      <div className="text-[10px] uppercase tracking-wide text-muted-foreground">{label}</div>
      <div className="mt-0.5">{children}</div>
    </div>
  );
}
