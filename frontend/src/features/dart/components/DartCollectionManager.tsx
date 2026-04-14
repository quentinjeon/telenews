'use client';

import { useState } from 'react';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { Label } from '@/components/ui/label';
import {
  useDartStatus,
  useDartCollectionStatus,
  useTriggerDartCollection,
  useDartAutoPublishSettings,
  useUpdateDartAutoPublish,
} from '../hooks/useDart';
import { cn } from '@/lib/utils';
import {
  FileText,
  Play,
  CheckCircle,
  XCircle,
  Clock,
  Activity,
  AlertTriangle,
  Loader2,
  Shield,
  Zap,
  Settings,
} from 'lucide-react';

/**
 * DART 공시 수집 관리 컴포넌트
 * - 수집기 상태 + 수집 트리거 + 진행률 표시
 */
export const DartCollectionManager = () => {
  const { data: statusData, isLoading: isStatusLoading } = useDartStatus();
  const { data: jobData } = useDartCollectionStatus(true);
  const triggerMutation = useTriggerDartCollection();
  const { data: autoPublishData } = useDartAutoPublishSettings();
  const updateAutoPublish = useUpdateDartAutoPublish();

  const status = statusData?.data;
  const job = jobData?.data;
  const autoPublish = autoPublishData?.data;

  const isRunning = job?.status === 'RUNNING';
  const isConfigured = status?.isConfigured ?? false;

  return (
    <div className="space-y-6">
      {/* 수집기 상태 카드 */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatusCard
          title="API 연결"
          value={isConfigured ? '설정됨' : '미설정'}
          icon={<Shield className={cn('h-5 w-5', isConfigured ? 'text-green-500' : 'text-red-500')} />}
          description={isConfigured ? 'DART API Key 연결 완료' : 'API Key를 설정해주세요'}
          status={isConfigured ? 'success' : 'error'}
        />
        <StatusCard
          title="일일 API 호출"
          value={status ? `${status.dailyApiCallCount.toLocaleString()} / ${status.maxDailyApiCalls.toLocaleString()}` : '—'}
          icon={<Activity className="h-5 w-5 text-blue-500" />}
          description="오늘 사용량"
          status="info"
        />
        <StatusCard
          title="수집 주기"
          value={status ? `${Math.round(status.collectionIntervalMs / 60000)}분` : '—'}
          icon={<Clock className="h-5 w-5 text-purple-500" />}
          description="자동 수집 간격"
          status="info"
        />
        <StatusCard
          title="자동 발행"
          value={autoPublish?.enabled ? `활성 (≥${((autoPublish?.importanceThreshold ?? 0.8) * 100).toFixed(0)}%)` : '비활성'}
          icon={<Zap className={cn('h-5 w-5', autoPublish?.enabled ? 'text-amber-500' : 'text-gray-400')} />}
          description="중요 공시 자동 발행"
          status={autoPublish?.enabled ? 'success' : 'neutral'}
        />
      </div>

      {/* 수집 제어 */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle className="flex items-center gap-2 text-base">
            <FileText className="h-5 w-5" />
            DART 공시 수집
          </CardTitle>
          <Button
            onClick={() => triggerMutation.mutate({})}
            disabled={!isConfigured || isRunning || triggerMutation.isPending}
            size="sm"
          >
            {isRunning ? (
              <>
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                수집 중...
              </>
            ) : (
              <>
                <Play className="mr-2 h-4 w-4" />
                수집하기
              </>
            )}
          </Button>
        </CardHeader>
        <CardContent>
          {!isConfigured && (
            <div className="flex items-center gap-3 rounded-lg bg-destructive/10 p-4 text-destructive">
              <AlertTriangle className="h-5 w-5 shrink-0" />
              <div>
                <p className="font-medium">DART API Key 미설정</p>
                <p className="text-sm opacity-80">
                  환경 변수 <code className="rounded bg-destructive/20 px-1">DART_API_KEY</code>를 설정해주세요.
                </p>
              </div>
            </div>
          )}

          {/* 수집 작업 상태 */}
          {job && job.status !== 'IDLE' && (
            <div className="mt-4 space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <JobStatusBadge status={job.status} />
                  {job.jobId && (
                    <span className="text-xs text-muted-foreground">{job.jobId}</span>
                  )}
                </div>
                {job.startedAt && (
                  <span className="text-xs text-muted-foreground">
                    시작: {new Date(job.startedAt).toLocaleTimeString('ko-KR')}
                  </span>
                )}
              </div>

              {/* 진행률 바 */}
              {isRunning && job.progress.totalPages > 0 && (
                <div className="space-y-1">
                  <div className="flex justify-between text-xs text-muted-foreground">
                    <span>
                      페이지 {job.progress.processedPages} / {job.progress.totalPages}
                    </span>
                    <span>{job.progress.collectedSoFar}건 수집</span>
                  </div>
                  <div className="h-2 overflow-hidden rounded-full bg-muted">
                    <div
                      className="h-full rounded-full bg-primary transition-all duration-300"
                      style={{
                        width: `${Math.round((job.progress.processedPages / job.progress.totalPages) * 100)}%`,
                      }}
                    />
                  </div>
                </div>
              )}

              {/* 수집 결과 */}
              {job.result && (job.status === 'COMPLETED' || job.status === 'FAILED') && (
                <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                  <ResultStat label="수집됨" value={job.result.totalCollected} color="text-green-600" />
                  <ResultStat label="중복 건너뜀" value={job.result.totalSkipped} color="text-gray-500" />
                  <ResultStat label="자동 발행" value={job.result.totalAutoPublished} color="text-amber-600" />
                  <ResultStat label="오류" value={job.result.totalErrors} color="text-red-600" />
                </div>
              )}

              {/* 에러 메시지 */}
              {job.errorMessage && (
                <div className="rounded-lg bg-destructive/10 p-3 text-sm text-destructive">
                  {job.errorMessage}
                </div>
              )}

              {/* 수집 오류 목록 */}
              {job.result?.errors && job.result.errors.length > 0 && (
                <details className="rounded-lg border p-3">
                  <summary className="cursor-pointer text-sm font-medium text-muted-foreground">
                    오류 상세 ({job.result.errors.length}건)
                  </summary>
                  <ul className="mt-2 space-y-1 text-xs text-muted-foreground">
                    {job.result.errors.slice(0, 10).map((err, i) => (
                      <li key={i} className="flex items-start gap-1">
                        <XCircle className="mt-0.5 h-3 w-3 shrink-0 text-red-400" />
                        {err}
                      </li>
                    ))}
                    {job.result.errors.length > 10 && (
                      <li className="text-muted-foreground">
                        ... 그리고 {job.result.errors.length - 10}건 더
                      </li>
                    )}
                  </ul>
                </details>
              )}
            </div>
          )}

          {/* IDLE 상태일 때 안내 */}
          {(!job || job.status === 'IDLE') && isConfigured && (
            <div className="py-6 text-center text-sm text-muted-foreground">
              <FileText className="mx-auto mb-3 h-10 w-10 opacity-30" />
              <p>수집 대기 중입니다. 위의 &quot;수집하기&quot; 버튼을 눌러 오늘의 공시를 수집하세요.</p>
              <p className="mt-1 text-xs">
                자동 수집 스케줄러가 {status ? `${Math.round(status.collectionIntervalMs / 60000)}분` : '—'} 간격으로 실행됩니다.
              </p>
            </div>
          )}
        </CardContent>
      </Card>

      {/* 자동 발행 설정 */}
      <AutoPublishSettingsCard
        enabled={autoPublish?.enabled ?? true}
        threshold={autoPublish?.importanceThreshold ?? 0.8}
        onToggle={(enabled) => updateAutoPublish.mutate({ enabled })}
        onThresholdChange={(importanceThreshold) => updateAutoPublish.mutate({ importanceThreshold })}
        isPending={updateAutoPublish.isPending}
      />

      {/* 큐레이션 안내 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Settings className="h-5 w-5" />
            큐레이션 안내
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-2 text-sm text-muted-foreground">
          <p>
            • <strong>자동 발행:</strong> 임계값 이상의 중요 공시는 수집 즉시 자동 발행됩니다.
          </p>
          <p>
            • <strong>수동 큐레이션:</strong> 자동 발행되지 않은 공시는{' '}
            <a href="/dashboard/curation" className="font-medium text-primary underline-offset-4 hover:underline">
              콘텐츠 큐레이션
            </a>{' '}
            페이지에서 &quot;공시&quot; 필터로 검토·발행할 수 있습니다.
          </p>
          <p>
            • <strong>자동 발행 비활성:</strong> 자동 발행을 끄면 모든 공시가 DRAFT 상태로 수집되어 수동 검토 후 발행할 수 있습니다.
          </p>
        </CardContent>
      </Card>
    </div>
  );
};

function StatusCard({
  title,
  value,
  icon,
  description,
  status,
}: {
  title: string;
  value: string;
  icon: React.ReactNode;
  description: string;
  status: 'success' | 'error' | 'info' | 'neutral';
}) {
  return (
    <Card>
      <CardContent className="pt-6">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
              {title}
            </p>
            <p className={cn(
              'mt-1 text-lg font-bold',
              status === 'error' && 'text-red-600',
              status === 'success' && 'text-green-600',
            )}>
              {value}
            </p>
            <p className="mt-1 text-xs text-muted-foreground">{description}</p>
          </div>
          <div className="rounded-lg bg-muted p-2.5">{icon}</div>
        </div>
      </CardContent>
    </Card>
  );
}

function JobStatusBadge({ status }: { status: string }) {
  const config: Record<string, { label: string; variant: 'default' | 'secondary' | 'destructive' | 'outline'; icon: React.ReactNode }> = {
    RUNNING: {
      label: '수집 중',
      variant: 'default',
      icon: <Loader2 className="mr-1 h-3 w-3 animate-spin" />,
    },
    COMPLETED: {
      label: '완료',
      variant: 'secondary',
      icon: <CheckCircle className="mr-1 h-3 w-3 text-green-600" />,
    },
    FAILED: {
      label: '실패',
      variant: 'destructive',
      icon: <XCircle className="mr-1 h-3 w-3" />,
    },
    IDLE: {
      label: '대기',
      variant: 'outline',
      icon: <Clock className="mr-1 h-3 w-3" />,
    },
  };

  const c = config[status] ?? config.IDLE;

  return (
    <Badge variant={c.variant} className="text-xs">
      {c.icon}
      {c.label}
    </Badge>
  );
}

function ResultStat({ label, value, color }: { label: string; value: number; color: string }) {
  return (
    <div className="rounded-lg bg-muted/50 p-3 text-center">
      <p className={cn('text-xl font-bold', color)}>{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

/**
 * 자동 발행 설정 카드
 */
function AutoPublishSettingsCard({
  enabled,
  threshold,
  onToggle,
  onThresholdChange,
  isPending,
}: {
  enabled: boolean;
  threshold: number;
  onToggle: (enabled: boolean) => void;
  onThresholdChange: (threshold: number) => void;
  isPending: boolean;
}) {
  const [localThreshold, setLocalThreshold] = useState(threshold);

  // threshold가 변경되면 로컬 상태도 동기화
  if (Math.abs(localThreshold - threshold) > 0.01 && !isPending) {
    setLocalThreshold(threshold);
  }

  const thresholdLabel = (v: number) => {
    if (v >= 0.9) return '매우 중요 (합병/분할/상장폐지 등)';
    if (v >= 0.8) return '중요 (유상증자/최대주주변경 등)';
    if (v >= 0.6) return '보통 (전환사채/자기주식 등)';
    if (v >= 0.4) return '낮음 (정기보고서 등)';
    return '최소 (거의 모든 공시)';
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2 text-base">
          <Zap className="h-5 w-5 text-amber-500" />
          자동 발행 설정
        </CardTitle>
        <CardDescription>
          수집된 DART 공시의 자동 발행 여부와 중요도 임계값을 설정합니다.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-6">
        {/* 자동 발행 토글 */}
        <div className="flex items-center justify-between rounded-lg border p-4">
          <div className="space-y-0.5">
            <Label htmlFor="auto-publish-toggle" className="text-sm font-medium">
              자동 발행 활성화
            </Label>
            <p className="text-xs text-muted-foreground">
              비활성 시 모든 공시가 DRAFT 상태로 수집되며, 큐레이션 페이지에서 수동 발행해야 합니다.
            </p>
          </div>
          <Switch
            id="auto-publish-toggle"
            checked={enabled}
            onCheckedChange={onToggle}
            disabled={isPending}
          />
        </div>

        {/* 중요도 임계값 슬라이더 */}
        {enabled && (
          <div className="space-y-4 rounded-lg border p-4">
            <div className="space-y-0.5">
              <Label className="text-sm font-medium">
                자동 발행 중요도 임계값
              </Label>
              <p className="text-xs text-muted-foreground">
                이 값 이상의 중요도를 가진 공시만 자동 발행됩니다. 나머지는 큐레이션 대기열로 이동합니다.
              </p>
            </div>

            <div className="space-y-2">
              <input
                type="range"
                value={localThreshold * 100}
                onChange={(e) => setLocalThreshold(Number(e.target.value) / 100)}
                onMouseUp={() => onThresholdChange(localThreshold)}
                onTouchEnd={() => onThresholdChange(localThreshold)}
                min={10}
                max={100}
                step={5}
                disabled={isPending}
                className="w-full accent-primary"
              />
              <div className="flex items-center justify-between">
                <span className="text-xs text-muted-foreground">
                  {thresholdLabel(localThreshold)}
                </span>
                <Badge variant="secondary" className="text-xs">
                  ≥ {(localThreshold * 100).toFixed(0)}%
                </Badge>
              </div>
            </div>

            {/* 중요도 기준 안내 */}
            <div className="grid grid-cols-2 gap-2 text-xs">
              <div className="rounded bg-red-50 p-2 dark:bg-red-950/30">
                <span className="font-medium text-red-700 dark:text-red-400">90%+:</span>{' '}
                합병/분할, 상장폐지, 최대주주변경
              </div>
              <div className="rounded bg-orange-50 p-2 dark:bg-orange-950/30">
                <span className="font-medium text-orange-700 dark:text-orange-400">80%+:</span>{' '}
                유상증자, 공개매수, 주요사항
              </div>
              <div className="rounded bg-yellow-50 p-2 dark:bg-yellow-950/30">
                <span className="font-medium text-yellow-700 dark:text-yellow-400">60%+:</span>{' '}
                전환사채, 자기주식, 실적공시
              </div>
              <div className="rounded bg-gray-50 p-2 dark:bg-gray-950/30">
                <span className="font-medium text-gray-700 dark:text-gray-400">40%↓:</span>{' '}
                정기보고서, 감사보고서
              </div>
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}
