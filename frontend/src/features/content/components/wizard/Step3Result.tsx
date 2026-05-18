'use client';

import { type FC, useEffect } from 'react';
import { useContentJobStore } from '../../stores/contentJobStore';
import { useContentJob, useContentJobStatusPolling } from '../../hooks/useContentJobs';
import { GeneratedContentViewer } from '../GeneratedContentViewer';
import { ContentPipelineTrace } from '../ContentPipelineTrace';
import { Button } from '@/components/ui/button';
import { CONTENT_JOB_STATUS_MAP } from '@/entities/content';

export const Step3Result: FC = () => {
  const { createdJobId, reset } = useContentJobStore();

  // PRD 20260518-content-make-stabilization-prd.md F3:
  //   - 폴링 활성화 조건: createdJobId 존재
  //   - 종료 상태 (COMPLETED/FAILED) 도달 시 refetchInterval=false 로 자동 정지 (훅 내부 처리)
  const { data: statusData } = useContentJobStatusPolling(
    createdJobId ?? 0,
    !!createdJobId,
  );
  const status = statusData?.data?.status;

  const { data: jobData, refetch } = useContentJob(createdJobId ?? 0);
  const job = jobData?.data;

  useEffect(() => {
    if (status === 'COMPLETED' || status === 'FAILED') {
      refetch();
    }
  }, [status, refetch]);

  if (!createdJobId) {
    return (
      <div className="text-center py-12 text-muted-foreground">
        생성된 작업이 없습니다.
      </div>
    );
  }

  const isRunning = status === 'PENDING' || status === 'REFINING' || status === 'GENERATING';
  const statusLabel = status ? CONTENT_JOB_STATUS_MAP[status] : '로딩 중...';

  return (
    <div className="space-y-6">
      {/* 상태 표시 */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          {isRunning && (
            <div className="w-4 h-4 border-2 border-primary border-t-transparent rounded-full animate-spin" />
          )}
          <div>
            <h3 className="font-semibold">{job?.title ?? '콘텐츠 생성 중...'}</h3>
            <p className="text-sm text-muted-foreground">
              상태: {statusLabel}
              {status === 'REFINING' && ' — AI가 소스를 분석하고 있습니다'}
              {status === 'GENERATING' && ' — AI가 콘텐츠를 작성하고 있습니다'}
            </p>
          </div>
        </div>

        {status === 'COMPLETED' && job?.generatedContent?.qualityScore != null && (
          <div className="text-right">
            <p className="text-sm font-medium">품질 점수</p>
            <p className="text-2xl font-bold text-green-600">
              {(job.generatedContent.qualityScore * 100).toFixed(0)}%
            </p>
          </div>
        )}
      </div>

      {/* 실패 메시지 */}
      {status === 'FAILED' && (
        <div className="rounded-lg bg-red-50 border border-red-200 p-4">
          <p className="text-sm text-red-700 font-medium">콘텐츠 생성에 실패했습니다</p>
          {job?.errorMessage && (
            <p className="text-xs text-red-600 mt-1">{job.errorMessage}</p>
          )}
          {(job?.retryCount ?? 0) > 0 && (
            <p className="text-xs text-red-500 mt-1">재시도 횟수: {job?.retryCount}/2</p>
          )}
        </div>
      )}

      {/* 생성된 콘텐츠 */}
      {status === 'COMPLETED' && job?.generatedContent && (
        <GeneratedContentViewer content={job.generatedContent} />
      )}

      {/* 파이프라인 추적 — Layer 0 → 1 → 2 입출력 변환 과정 */}
      {status === 'COMPLETED' && job && (
        <div className="border-t pt-4">
          <ContentPipelineTrace job={job} />
        </div>
      )}

      {/* 로딩 중 플레이스홀더 */}
      {isRunning && (
        <div className="space-y-3">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="h-16 bg-muted animate-pulse rounded-lg" />
          ))}
        </div>
      )}

      {/* 액션 버튼 */}
      <div className="flex justify-between pt-2 border-t">
        <Button variant="outline" onClick={reset}>
          새 콘텐츠 만들기
        </Button>
        {status === 'COMPLETED' && (
          <Button variant="outline" onClick={() => window.open(`/dashboard/contents/list`, '_self')}>
            콘텐츠 목록 보기
          </Button>
        )}
      </div>
    </div>
  );
};
