'use client';

import { type FC } from 'react';
import { formatDistanceToNow } from 'date-fns';
import { ko } from 'date-fns/locale';
import type { ContentJob } from '@/entities/content';
import {
  CONTENT_JOB_STATUS_MAP,
  OUTPUT_FORMAT_MAP,
} from '@/entities/content';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';

interface ContentJobCardProps {
  job: ContentJob;
  onClick?: () => void;
}

const STATUS_COLORS: Record<string, string> = {
  PENDING: 'bg-gray-100 text-gray-700',
  REFINING: 'bg-blue-100 text-blue-700',
  GENERATING: 'bg-purple-100 text-purple-700',
  COMPLETED: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
};

const CONTENT_STATUS_COLORS: Record<string, string> = {
  DRAFT: 'bg-yellow-100 text-yellow-700',
  APPROVED: 'bg-green-100 text-green-700',
  PUBLISHED: 'bg-blue-100 text-blue-700',
  REJECTED: 'bg-red-100 text-red-700',
};

export const ContentJobCard: FC<ContentJobCardProps> = ({ job, onClick }) => {
  const statusLabel = CONTENT_JOB_STATUS_MAP[job.status] ?? job.status;
  const formatLabel = OUTPUT_FORMAT_MAP[job.outputFormat] ?? job.outputFormat;

  return (
    <Card
      className="cursor-pointer transition-shadow hover:shadow-md"
      onClick={onClick}
    >
      <CardHeader className="pb-2">
        <div className="flex items-start justify-between gap-2">
          <CardTitle className="text-base font-semibold line-clamp-1">{job.title}</CardTitle>
          <div className="flex items-center gap-1 shrink-0">
            <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${STATUS_COLORS[job.status] ?? 'bg-gray-100'}`}>
              {statusLabel}
            </span>
          </div>
        </div>
      </CardHeader>
      <CardContent className="space-y-2">
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          <span>{formatLabel}</span>
          <span>·</span>
          <span>소스 {job.sources.length}개</span>
          {job.generatedContent && (
            <>
              <span>·</span>
              <span className={`text-xs px-1.5 py-0.5 rounded font-medium ${CONTENT_STATUS_COLORS[job.generatedContent.status] ?? ''}`}>
                콘텐츠 {job.generatedContent.status}
              </span>
            </>
          )}
        </div>

        {job.generatedContent?.qualityScore != null && (
          <div className="flex items-center gap-1 text-xs text-muted-foreground">
            <span>품질 점수</span>
            <div className="flex gap-0.5">
              {Array.from({ length: 5 }).map((_, i) => (
                <div
                  key={i}
                  className={`w-2 h-2 rounded-sm ${
                    i < Math.round(job.generatedContent!.qualityScore! * 5)
                      ? 'bg-green-500'
                      : 'bg-gray-200'
                  }`}
                />
              ))}
            </div>
            <span>({(job.generatedContent.qualityScore * 100).toFixed(0)}%)</span>
          </div>
        )}

        {job.status === 'FAILED' && job.errorMessage && (
          <p className="text-xs text-red-600 line-clamp-1">{job.errorMessage}</p>
        )}

        <time className="text-xs text-muted-foreground">
          {formatDistanceToNow(new Date(job.createdAt), { addSuffix: true, locale: ko })}
        </time>
      </CardContent>
    </Card>
  );
};
