'use client';

import Link from 'next/link';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import { ExternalLink, Loader2 } from 'lucide-react';
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Badge } from '@/components/ui/badge';
import { usePublicClusterDetail } from '../hooks/useClusters';

interface Props {
  clusterId: number | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function ClusterDetailDialog({ clusterId, open, onOpenChange }: Props) {
  const { data, isLoading, error } = usePublicClusterDetail(open ? clusterId : null);
  const detail = data?.data;

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-2xl max-h-[80vh] overflow-y-auto">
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
