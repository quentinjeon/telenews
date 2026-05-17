'use client';

import { type FC } from 'react';
import { useContentJobStore } from '../../stores/contentJobStore';
import { useCreateManualJob, useCreateLatestNJob } from '../../hooks/useContentJobs';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import type { OutputFormat } from '@/entities/content';
import { OUTPUT_FORMAT_MAP } from '@/entities/content';

const OUTPUT_FORMATS: OutputFormat[] = ['TWITTER', 'BLOG', 'NEWSLETTER', 'REPORT'];

export const Step2OutputConfig: FC = () => {
  const {
    outputFormat, setOutputFormat,
    jobTitle, setJobTitle,
    selectionMode, selectedArticles, latestNFilter,
    setStep, setCreatedJobId,
  } = useContentJobStore();

  const createManualMutation = useCreateManualJob();
  const createLatestNMutation = useCreateLatestNJob();
  const isLoading = createManualMutation.isPending || createLatestNMutation.isPending;

  const isManualWithNoArticles = selectionMode === 'MANUAL' && selectedArticles.length === 0;

  const handleCreate = async () => {
    if (!jobTitle.trim()) return;
    if (isManualWithNoArticles) return;

    if (selectionMode === 'MANUAL') {
      createManualMutation.mutate(
        {
          title: jobTitle,
          outputFormat,
          articleIds: selectedArticles.map((a) => a.id),
        },
        {
          onSuccess: (res) => {
            if (res.data) {
              setCreatedJobId(res.data.jobId);
              setStep(3);
            }
          },
        }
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
        },
        {
          onSuccess: (res) => {
            if (res.data) {
              setCreatedJobId(res.data.jobId);
              setStep(3);
            }
          },
        }
      );
    }
  };

  return (
    <div className="space-y-6">
      {/* 출력 포맷 선택 */}
      <div>
        <h3 className="text-sm font-semibold mb-3">출력 형식</h3>
        <div className="grid grid-cols-2 gap-3">
          {OUTPUT_FORMATS.map((format) => (
            <button
              key={format}
              onClick={() => setOutputFormat(format)}
              className={`p-4 rounded-xl border-2 text-left transition-colors ${
                outputFormat === format
                  ? 'border-primary bg-primary/5'
                  : 'border-border hover:border-muted-foreground'
              }`}
            >
              <span className="text-sm font-medium">{OUTPUT_FORMAT_MAP[format]}</span>
              <p className="text-xs text-muted-foreground mt-1">
                {format === 'TWITTER' && '트위터 스레드 형식, 트윗 3~8개'}
                {format === 'BLOG' && 'SEO 최적화 블로그 포스트, 700~1500자'}
                {format === 'NEWSLETTER' && '뉴스레터 단락 형식'}
                {format === 'REPORT' && '투자 리포트 형식'}
              </p>
            </button>
          ))}
        </div>
      </div>

      {/* 작업 제목 */}
      <div>
        <label className="text-sm font-semibold block mb-2">작업 제목</label>
        <input
          type="text"
          placeholder="예: 오늘의 경제 트위터 스레드"
          value={jobTitle}
          onChange={(e) => setJobTitle(e.target.value)}
          className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-primary"
        />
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
                  <span className="shrink-0 text-xs">(중요도 {(article.importanceScore * 100).toFixed(0)}%)</span>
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
    </div>
  );
};
