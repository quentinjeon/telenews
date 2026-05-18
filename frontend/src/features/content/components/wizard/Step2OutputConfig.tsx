'use client';

import { useCallback, useEffect, useRef, useState, type FC } from 'react';
import { Sparkles, Pencil } from 'lucide-react';
import { useContentJobStore } from '../../stores/contentJobStore';
import {
  useCreateManualJob,
  useCreateLatestNJob,
  useSuggestJobTitle,
} from '../../hooks/useContentJobs';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import type { OutputFormat } from '@/entities/content';
import { OUTPUT_FORMAT_MAP } from '@/entities/content';
import { PromptEditorDialog } from '../PromptEditorDialog';

const OUTPUT_FORMATS: OutputFormat[] = ['TWITTER', 'BLOG', 'NEWSLETTER', 'REPORT'];
const FORMAT_DESCRIPTION: Record<OutputFormat, string> = {
  TWITTER: 'X 스타일 큐레이션, 자유 텍스트 6~10줄 (V29 이후 X 스타일)',
  BLOG: 'SEO 최적화 블로그 포스트, 700~1500자',
  NEWSLETTER: '뉴스레터 단락 형식',
  REPORT: '투자 리포트 형식',
};

export const Step2OutputConfig: FC = () => {
  const {
    outputFormat,
    setOutputFormat,
    jobTitle,
    setJobTitle,
    selectionMode,
    selectedArticles,
    latestNFilter,
    setStep,
    setCreatedJobId,
    promptOverrides,
    setPromptOverride,
    clearPromptOverride,
  } = useContentJobStore();

  const createManualMutation = useCreateManualJob();
  const createLatestNMutation = useCreateLatestNJob();
  const suggestTitleMutation = useSuggestJobTitle();
  const isLoading = createManualMutation.isPending || createLatestNMutation.isPending;

  const isManualWithNoArticles = selectionMode === 'MANUAL' && selectedArticles.length === 0;
  const promptOverride = promptOverrides[outputFormat];

  // 다이얼로그 상태
  const [dialogFormat, setDialogFormat] = useState<OutputFormat | null>(null);

  // ===== F3: Step 2 진입 시 AI 제목 자동 추천 =====
  // 1) jobTitle 이 비어있을 때만 자동 호출 (사용자 편집 보호)
  // 2) MANUAL: selectedArticles 1개 이상, LATEST_N: 필터 기본값으로 호출
  // 3) 이전 자동 추천 작업을 무한 반복하지 않도록 ref 로 1회만 트리거
  const autoSuggestedRef = useRef(false);

  const runSuggestTitle = useCallback(() => {
    const isManualReady = selectionMode === 'MANUAL' && selectedArticles.length > 0;
    const isLatestNReady = selectionMode === 'LATEST_N';
    if (!isManualReady && !isLatestNReady) return;
    suggestTitleMutation.mutate(
      selectionMode === 'MANUAL'
        ? { articleIds: selectedArticles.map((a) => a.id) }
        : {
            filterContentType: latestNFilter.filterContentType || undefined,
            filterCategory: latestNFilter.filterCategory || undefined,
            filterMinScore: latestNFilter.filterMinScore,
            filterHoursAgo: latestNFilter.filterHoursAgo,
            filterN: latestNFilter.filterN,
          },
      {
        onSuccess: (res) => {
          const suggested = res.data?.suggestedTitle?.trim();
          if (suggested) setJobTitle(suggested);
        },
      },
    );
  }, [selectionMode, selectedArticles, latestNFilter, suggestTitleMutation, setJobTitle]);

  useEffect(() => {
    if (autoSuggestedRef.current) return;
    if (jobTitle.trim().length > 0) return;
    const hasInput =
      (selectionMode === 'MANUAL' && selectedArticles.length > 0) ||
      selectionMode === 'LATEST_N';
    if (!hasInput) return;
    autoSuggestedRef.current = true;
    runSuggestTitle();
    // 의도적으로 runSuggestTitle 만 dep — selectionMode/articles 변경 시 다시 트리거 원하면 추가
  }, [runSuggestTitle, jobTitle, selectionMode, selectedArticles.length]);

  const handleResuggest = () => {
    autoSuggestedRef.current = true;
    runSuggestTitle();
  };

  // ===== 작업 생성 =====
  const handleCreate = () => {
    if (!jobTitle.trim()) return;
    if (isManualWithNoArticles) return;

    if (selectionMode === 'MANUAL') {
      createManualMutation.mutate(
        {
          title: jobTitle,
          outputFormat,
          articleIds: selectedArticles.map((a) => a.id),
          promptOverride: promptOverride || undefined,
        },
        {
          onSuccess: (res) => {
            if (res.data) {
              setCreatedJobId(res.data.jobId);
              setStep(3);
            }
          },
        },
      );
    } else {
      createLatestNMutation.mutate(
        {
          title: jobTitle,
          outputFormat,
          filterContentType: latestNFilter.filterContentType || undefined,
          filterCategory: latestNFilter.filterCategory || undefined,
          filterMinScore: latestNFilter.filterMinScore,
          filterHoursAgo: latestNFilter.filterHoursAgo,
          filterN: latestNFilter.filterN,
          promptOverride: promptOverride || undefined,
        },
        {
          onSuccess: (res) => {
            if (res.data) {
              setCreatedJobId(res.data.jobId);
              setStep(3);
            }
          },
        },
      );
    }
  };

  return (
    <div className="space-y-6">
      {/* 출력 포맷 선택 + 카드별 프롬프트 편집 진입 */}
      <div>
        <h3 className="text-sm font-semibold mb-3">출력 형식</h3>
        <div className="grid grid-cols-2 gap-3">
          {OUTPUT_FORMATS.map((format) => {
            const isSelected = outputFormat === format;
            const hasOverride = !!promptOverrides[format]?.trim();
            return (
              <div
                key={format}
                onClick={() => setOutputFormat(format)}
                className={`relative p-4 rounded-xl border-2 text-left transition-colors cursor-pointer ${
                  isSelected
                    ? 'border-primary bg-primary/5'
                    : 'border-border hover:border-muted-foreground'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex-1 min-w-0">
                    <span className="text-sm font-medium">{OUTPUT_FORMAT_MAP[format]}</span>
                    <p className="text-xs text-muted-foreground mt-1">
                      {FORMAT_DESCRIPTION[format]}
                    </p>
                  </div>
                  {hasOverride && (
                    <span className="shrink-0 text-[10px] px-1.5 py-0.5 rounded bg-amber-100 text-amber-700 border border-amber-300">
                      프롬프트 임시 적용 중
                    </span>
                  )}
                </div>
                <div className="mt-3 flex items-center gap-2">
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      setDialogFormat(format);
                    }}
                    className="inline-flex items-center gap-1 text-xs px-2 py-1 rounded border bg-card hover:bg-muted"
                  >
                    <Pencil className="w-3 h-3" />
                    프롬프트 편집
                  </button>
                  {hasOverride && (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        clearPromptOverride(format);
                      }}
                      className="text-xs px-2 py-1 rounded border bg-card hover:bg-muted text-muted-foreground"
                    >
                      임시 적용 초기화
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* 작업 제목 + AI 추천 */}
      <div>
        <div className="flex items-center justify-between mb-2">
          <label className="text-sm font-semibold">작업 제목</label>
          <button
            type="button"
            onClick={handleResuggest}
            disabled={suggestTitleMutation.isPending}
            className="inline-flex items-center gap-1 text-xs px-2 py-1 rounded border bg-card hover:bg-muted text-muted-foreground disabled:opacity-50"
            title="소스 기사 기반으로 AI 가 한 줄 추천합니다"
          >
            <Sparkles className="w-3 h-3" />
            {suggestTitleMutation.isPending ? '추천 중...' : 'AI 제목 추천'}
          </button>
        </div>
        <input
          type="text"
          placeholder={
            suggestTitleMutation.isPending
              ? 'AI 가 제목을 추천하는 중...'
              : '예: 오늘의 경제 트위터 스레드'
          }
          value={jobTitle}
          onChange={(e) => setJobTitle(e.target.value)}
          className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-primary"
        />
        <p className="text-[11px] text-muted-foreground mt-1">
          Step 2 진입 시 자동으로 1회 추천됩니다 (자유롭게 수정 가능).
        </p>
      </div>

      {/* 선택된 소스 요약 */}
      {selectionMode === 'MANUAL' && selectedArticles.length > 0 && (
        <Card>
          <CardContent className="pt-4">
            <h4 className="text-sm font-semibold mb-2">선택된 소스 ({selectedArticles.length}개)</h4>
            <ul className="space-y-1">
              {selectedArticles.slice(0, 5).map((article) => (
                <li key={article.id} className="flex items-center gap-2 text-sm text-muted-foreground">
                  <span className="text-primary">•</span>
                  <span className="line-clamp-1">{article.title}</span>
                  <span className="shrink-0 text-xs">
                    (중요도 {(article.importanceScore * 100).toFixed(0)}%)
                  </span>
                </li>
              ))}
              {selectedArticles.length > 5 && (
                <li className="text-xs text-muted-foreground ml-3">
                  외 {selectedArticles.length - 5}개...
                </li>
              )}
            </ul>
          </CardContent>
        </Card>
      )}

      {isManualWithNoArticles && (
        <p className="text-sm text-destructive">
          ← 이전 단계로 돌아가서 기사를 1개 이상 선택해주세요.
        </p>
      )}

      <div className="flex justify-between">
        <Button variant="outline" onClick={() => setStep(1)}>
          ← 이전
        </Button>
        <Button
          onClick={handleCreate}
          disabled={!jobTitle.trim() || isLoading || isManualWithNoArticles}
          title={isManualWithNoArticles ? '기사를 1개 이상 선택해주세요' : ''}
        >
          {isLoading ? '생성 중...' : '생성 시작'}
        </Button>
      </div>

      {/* 프롬프트 편집 다이얼로그 */}
      {dialogFormat && (
        <PromptEditorDialog
          open={!!dialogFormat}
          format={dialogFormat}
          initialOverride={promptOverrides[dialogFormat]}
          onClose={() => setDialogFormat(null)}
          onApplyOnce={(prompt) => setPromptOverride(dialogFormat, prompt)}
          onResetOverride={() => clearPromptOverride(dialogFormat)}
        />
      )}
    </div>
  );
};
