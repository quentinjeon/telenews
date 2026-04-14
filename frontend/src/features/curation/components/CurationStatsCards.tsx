'use client';

import { Card, CardContent } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import {
  FileText,
  Clock,
  Eye,
  CheckCircle,
  XCircle,
  Pause,
  Sparkles,
  Zap,
} from 'lucide-react';
import type { CurationStats } from '@/entities/article';

interface CurationStatsCardsProps {
  stats: CurationStats | undefined;
  isLoading: boolean;
}

const statsConfig = [
  {
    key: 'summarizedCount' as const,
    label: 'AI 요약 완료',
    icon: <Sparkles className="h-5 w-5 text-blue-500" />,
    description: '요약 처리된 뉴스',
  },
  {
    key: 'reviewPendingCount' as const,
    label: '검토 대기',
    icon: <Clock className="h-5 w-5 text-amber-500" />,
    description: '검토 대기 중',
  },
  {
    key: 'inReviewCount' as const,
    label: '검토 중',
    icon: <Eye className="h-5 w-5 text-purple-500" />,
    description: '현재 검토 중',
  },
  {
    key: 'publishedCount' as const,
    label: '수동 발행',
    icon: <CheckCircle className="h-5 w-5 text-green-500" />,
    description: '수동 큐레이션 발행',
  },
  {
    key: 'autoPublishedCount' as const,
    label: '자동 발행',
    icon: <Zap className="h-5 w-5 text-emerald-500" />,
    description: '공시/리서치 자동 발행',
  },
  {
    key: 'rejectedCount' as const,
    label: '반려',
    icon: <XCircle className="h-5 w-5 text-red-500" />,
    description: '게시 거부됨',
  },
  {
    key: 'onHoldCount' as const,
    label: '보류',
    icon: <Pause className="h-5 w-5 text-orange-500" />,
    description: '추후 검토 예정',
  },
  {
    key: 'draftCount' as const,
    label: '초안',
    icon: <FileText className="h-5 w-5 text-gray-500" />,
    description: 'AI 처리 전',
  },
];

export function CurationStatsCards({ stats, isLoading }: CurationStatsCardsProps) {
  return (
    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-8">
      {statsConfig.map((config) => (
        <Card key={config.key}>
          <CardContent className="pt-4 pb-4">
            <div className="flex items-center gap-3">
              <div className="rounded-lg bg-muted p-2">{config.icon}</div>
              <div className="min-w-0">
                <p className="truncate text-xs font-medium text-muted-foreground">
                  {config.label}
                </p>
                {isLoading ? (
                  <Skeleton className="mt-1 h-7 w-10" />
                ) : (
                  <p className="text-2xl font-bold">
                    {stats?.[config.key] ?? 0}
                  </p>
                )}
              </div>
            </div>
          </CardContent>
        </Card>
      ))}
    </div>
  );
}
