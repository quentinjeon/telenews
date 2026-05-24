'use client';

import Link from 'next/link';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import { Activity, ExternalLink, Loader2, TrendingDown, TrendingUp } from 'lucide-react';
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Badge } from '@/components/ui/badge';
import { useClusterIntraday, usePublicClusterDetail } from '../hooks/useClusters';
import { ClusterIntradayChart } from './ClusterIntradayChart';
import {
  IMPACT_DIRECTION_COLOR,
  IMPACT_DIRECTION_LABEL,
  type ClusterIntradayImpact,
} from '@/entities/cluster';

interface Props {
  clusterId: number | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function ClusterDetailDialog({ clusterId, open, onOpenChange }: Props) {
  const { data, isLoading, error } = usePublicClusterDetail(open ? clusterId : null);
  const detail = data?.data;
  const intradayQuery = useClusterIntraday(
    open && detail?.cluster.contentType === 'DISCLOSURE' ? clusterId : null,
  );
  const intraday = intradayQuery.data?.data;

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-3xl max-h-[85vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle className="text-left line-clamp-2 pr-6">
            {detail?.cluster.label ?? '클러스터 멤버 기사'}
          </DialogTitle>
        </DialogHeader>

        {isLoading && (
          <div className="flex justify-center py-10 text-muted-foreground">
            <Loader2 className="h-5 w-5 animate-spin" />
          </div>
        )}

        {error && (
          <div className="rounded-md border border-destructive/30 bg-destructive/5 p-4 text-sm text-destructive">
            클러스터를 불러오지 못했습니다.
          </div>
        )}

        {detail && (
          <div className="space-y-3">
            <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
              <Badge variant="secondary">
                {detail.cluster.categoryDisplayName}
              </Badge>
              <span>
                <strong className="text-foreground">{detail.cluster.memberCount}</strong>건 기사 ·
                {' '}
                <strong className="text-foreground">{detail.cluster.sourceCount}</strong>개 소스
              </span>
              <span>
                중요도 {(detail.cluster.avgImportance * 100).toFixed(0)}점
              </span>
            </div>

            {detail.cluster.intradayImpact && (
              <IntradayImpactSummary impact={detail.cluster.intradayImpact} />
            )}

            {detail.cluster.contentType === 'DISCLOSURE' && (
              <section className="space-y-2 rounded-lg border bg-card p-3">
                <div className="flex items-center justify-between">
                  <h4 className="text-sm font-semibold">공시 직후 분봉 임팩트</h4>
                  {intradayQuery.isFetching && (
                    <Loader2 className="h-3.5 w-3.5 animate-spin text-muted-foreground" />
                  )}
                </div>
                {intraday ? (
                  <ClusterIntradayChart members={intraday.members} />
                ) : (
                  !intradayQuery.isFetching && (
                    <p className="text-xs text-muted-foreground">
                      분봉 데이터를 불러올 수 없습니다.
                    </p>
                  )
                )}
              </section>
            )}

            <ul className="divide-y divide-border rounded-md border">
              {detail.members.length === 0 && (
                <li className="p-4 text-sm text-muted-foreground">
                  표시할 멤버 기사가 없습니다.
                </li>
              )}
              {detail.members.map((m) => (
                <li
                  key={m.articleId}
                  className={`px-4 py-3 ${m.isRepresentative ? 'bg-primary/5' : ''}`}
                >
                  <Link
                    href={`/articles/${m.articleId}`}
                    className="group flex items-start justify-between gap-3"
                    onClick={() => onOpenChange(false)}
                  >
                    <div className="min-w-0 flex-1">
                      <p className="line-clamp-2 text-sm font-medium leading-snug text-foreground group-hover:text-primary">
                        {m.title.split('\n')[0]}
                        {m.isRepresentative && (
                          <Badge variant="outline" className="ml-2 text-[10px]">
                            대표
                          </Badge>
                        )}
                      </p>
                      <p className="mt-1 flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                        <span>{m.sourceName}</span>
                        {m.publishedAt && (
                          <span>
                            {formatDistanceToNow(new Date(m.publishedAt), {
                              addSuffix: true,
                              locale: ko,
                            })}
                          </span>
                        )}
                        <span>중요도 {(m.importanceScore * 100).toFixed(0)}</span>
                        <span>유사도 {(m.similarity * 100).toFixed(0)}%</span>
                      </p>
                    </div>
                    <ExternalLink className="mt-1 h-4 w-4 shrink-0 text-muted-foreground opacity-0 transition group-hover:opacity-100" />
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}

function IntradayImpactSummary({ impact }: { impact: ClusterIntradayImpact }) {
  const isUp = impact.impactDirection === 'UP';
  const isDown = impact.impactDirection === 'DOWN';
  const Icon = isUp ? TrendingUp : isDown ? TrendingDown : Activity;
  const sign = impact.priceChangePct > 0 ? '+' : '';
  const colorClass = IMPACT_DIRECTION_COLOR[impact.impactDirection];

  return (
    <div className={`flex flex-wrap items-center gap-3 rounded-md border px-3 py-2 text-xs ${colorClass}`}>
      <span className="inline-flex items-center gap-1 text-sm font-bold">
        <Icon className="h-4 w-4" aria-hidden />
        {IMPACT_DIRECTION_LABEL[impact.impactDirection]}
      </span>
      <span className="tabular-nums">
        가격 <strong>{sign}{impact.priceChangePct.toFixed(2)}%</strong>
      </span>
      <span className="tabular-nums">
        거래량 <strong>×{impact.volumeAmplification.toFixed(2)}</strong>
      </span>
      {impact.peakVolumeMinute >= 0 && (
        <span className="tabular-nums">
          피크 <strong>+{impact.peakVolumeMinute}분</strong>
        </span>
      )}
      <span className="ml-auto opacity-70">
        n={impact.memberSampleSize} · ±{impact.windowMinutes}분 윈도우
      </span>
    </div>
  );
}
