'use client';

import { type FC, useState } from 'react';
import { useContentJobStore } from '../../stores/contentJobStore';
import { usePreviewSources } from '../../hooks/useContentJobs';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import type { SelectionMode } from '@/entities/content';
import type { ContentJobSource } from '@/entities/content';

const SELECTION_MODES: { value: SelectionMode; label: string; description: string }[] = [
  { value: 'MANUAL', label: '수동 선택', description: '기사 목록에서 직접 선택 (최대 20개)' },
  { value: 'LATEST_N', label: '최신 N개', description: '조건에 맞는 최신 기사를 자동 선택' },
];

const CATEGORY_OPTIONS = [
  { value: '', label: '전체' },
  { value: 'ECONOMY', label: '경제' },
  { value: 'STOCK', label: '주식' },
  { value: 'TECH', label: 'IT/기술' },
  { value: 'GLOBAL', label: '해외' },
  { value: 'POLITICS', label: '정치' },
  { value: 'CRYPTO', label: '암호화폐' },
];

const CONTENT_TYPE_OPTIONS = [
  { value: '', label: '전체' },
  { value: 'NEWS', label: '뉴스' },
  { value: 'DISCLOSURE', label: '공시' },
  { value: 'RESEARCH', label: '리서치' },
];

export const Step1SourceSelect: FC = () => {
  const { selectionMode, setSelectionMode, latestNFilter, setLatestNFilter, setStep } =
    useContentJobStore();

  const [previewSources, setPreviewSources] = useState<ContentJobSource[]>([]);
  const previewMutation = usePreviewSources();

  const handlePreview = () => {
    previewMutation.mutate(
      {
        filterContentType: latestNFilter.filterContentType || undefined,
        filterCategory: latestNFilter.filterCategory || undefined,
        filterMinScore: latestNFilter.filterMinScore,
        filterHoursAgo: latestNFilter.filterHoursAgo,
        filterN: latestNFilter.filterN,
      },
      {
        onSuccess: (res) => {
          if (res.data) setPreviewSources(res.data.sources);
        },
      }
    );
  };

  const canProceed =
    selectionMode === 'MANUAL'
      ? useContentJobStore.getState().selectedArticles.length > 0
      : previewSources.length > 0 || true;

  return (
    <div className="space-y-6">
      {/* 선택 모드 탭 */}
      <div className="flex gap-2">
        {SELECTION_MODES.map((mode) => (
          <button
            key={mode.value}
            onClick={() => setSelectionMode(mode.value)}
            className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
              selectionMode === mode.value
                ? 'bg-primary text-primary-foreground'
                : 'bg-muted text-muted-foreground hover:bg-muted/80'
            }`}
          >
            {mode.label}
          </button>
        ))}
      </div>

      {selectionMode === 'LATEST_N' && (
        <Card>
          <CardContent className="pt-4 space-y-4">
            <div className="grid grid-cols-2 gap-4">
              <div>
                <label className="text-sm font-medium block mb-1">카테고리</label>
                <select
                  className="w-full border rounded px-3 py-1.5 text-sm"
                  value={latestNFilter.filterCategory}
                  onChange={(e) => setLatestNFilter({ filterCategory: e.target.value })}
                >
                  {CATEGORY_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-sm font-medium block mb-1">콘텐츠 유형</label>
                <select
                  className="w-full border rounded px-3 py-1.5 text-sm"
                  value={latestNFilter.filterContentType}
                  onChange={(e) => setLatestNFilter({ filterContentType: e.target.value })}
                >
                  {CONTENT_TYPE_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-sm font-medium block mb-1">
                  최소 중요도: {latestNFilter.filterMinScore}
                </label>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.1}
                  value={latestNFilter.filterMinScore}
                  onChange={(e) => setLatestNFilter({ filterMinScore: parseFloat(e.target.value) })}
                  className="w-full"
                />
              </div>
              <div>
                <label className="text-sm font-medium block mb-1">기간 (시간)</label>
                <select
                  className="w-full border rounded px-3 py-1.5 text-sm"
                  value={latestNFilter.filterHoursAgo}
                  onChange={(e) => setLatestNFilter({ filterHoursAgo: parseInt(e.target.value) })}
                >
                  {[6, 12, 24, 48, 72].map((h) => (
                    <option key={h} value={h}>최근 {h}시간</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="flex items-center gap-3">
              <label className="text-sm font-medium">개수:</label>
              <input
                type="number"
                min={1}
                max={20}
                value={latestNFilter.filterN}
                onChange={(e) => setLatestNFilter({ filterN: parseInt(e.target.value) })}
                className="w-20 border rounded px-2 py-1 text-sm"
              />
              <Button
                variant="outline"
                size="sm"
                onClick={handlePreview}
                disabled={previewMutation.isPending}
              >
                {previewMutation.isPending ? '조회 중...' : '소스 미리보기'}
              </Button>
            </div>

            {previewSources.length > 0 && (
              <div className="space-y-2">
                <p className="text-sm text-muted-foreground">총 {previewSources.length}개 기사 선택됨</p>
                {previewSources.map((src) => (
                  <SourceItem key={src.articleId} source={src} />
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {selectionMode === 'MANUAL' && (
        <ManualSourceSelector />
      )}

      <div className="flex justify-end">
        <Button onClick={() => setStep(2)}>
          다음 →
        </Button>
      </div>
    </div>
  );
};

const ManualSourceSelector: FC = () => {
  const { selectedArticles, toggleArticle } = useContentJobStore();
  return (
    <Card>
      <CardContent className="pt-4">
        <p className="text-sm text-muted-foreground mb-3">
          선택됨: {selectedArticles.length}/20개 — 뉴스 큐레이션 페이지에서 기사를 선택하거나 ID를 직접 입력하세요.
        </p>
        {selectedArticles.length === 0 ? (
          <p className="text-center text-muted-foreground py-8 text-sm">
            선택된 기사가 없습니다. 뉴스 큐레이션 페이지에서 기사를 선택해주세요.
          </p>
        ) : (
          <div className="space-y-2">
            {selectedArticles.map((article) => (
              <div key={article.id} className="flex items-center justify-between p-2 border rounded text-sm">
                <span className="line-clamp-1 flex-1">{article.title}</span>
                <button
                  onClick={() => toggleArticle(article)}
                  className="ml-2 text-red-500 hover:text-red-700 shrink-0"
                >
                  제거
                </button>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
};

const SourceItem: FC<{ source: ContentJobSource }> = ({ source }) => (
  <div className="flex items-start gap-2 p-2 rounded border text-sm">
    <div className="flex-shrink-0 w-5 h-5 rounded-full bg-primary/10 text-primary text-xs flex items-center justify-center font-bold">
      {source.rank}
    </div>
    <div className="flex-1 min-w-0">
      <p className="font-medium line-clamp-1">{source.title}</p>
      <div className="flex items-center gap-2 text-xs text-muted-foreground mt-0.5">
        <span>{source.contentType}</span>
        <span>·</span>
        <span>중요도 {(source.importanceScore * 100).toFixed(0)}%</span>
        <span>·</span>
        <span>{source.sentiment}</span>
      </div>
    </div>
  </div>
);
