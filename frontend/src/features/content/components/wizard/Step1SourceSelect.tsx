'use client';

import { type FC, useState, useEffect, useRef, useCallback } from 'react';
import { useContentJobStore } from '../../stores/contentJobStore';
import { usePreviewSources } from '../../hooks/useContentJobs';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { toast } from 'sonner';
import { articleApi } from '@/features/articles/api/articleApi';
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
  // 단순 셀렉터로 가져와 매 렌더 갱신 — 이전엔 getState() 호출로 캡처가 안 됐던 버그 수정
  const selectedArticles = useContentJobStore((s) => s.selectedArticles);

  // PRD 20260518-content-make-stabilization F3 후속 (followup-content-next-btn-v2):
  //   - 초기 상태 null = 미실행 / [] = 실행 후 0건 / [...] = 실행 후 N건
  //   - 자동 미리보기 (LATEST_N 모드 진입 + 필터 변경 시 debounce 600ms)
  //   - 빈 결과 시 원인 안내 + 원클릭 필터 완화 (기간 확장)
  const [previewSources, setPreviewSources] = useState<ContentJobSource[] | null>(null);
  const previewMutation = usePreviewSources();
  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const runPreview = useCallback(
    (silent: boolean = false) => {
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
            const sources = res.data?.sources ?? [];
            setPreviewSources(sources);
            if (!silent && sources.length === 0) {
              toast.warning('조건에 맞는 기사가 없습니다. 기간을 늘리거나 중요도를 낮춰 보세요.');
            }
          },
          onError: () => {
            if (!silent) toast.error('미리보기 조회에 실패했습니다');
            setPreviewSources([]);
          },
        }
      );
    },
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [
      latestNFilter.filterContentType,
      latestNFilter.filterCategory,
      latestNFilter.filterMinScore,
      latestNFilter.filterHoursAgo,
      latestNFilter.filterN,
    ]
  );

  // LATEST_N 모드 진입 + 필터 변경 시 자동 미리보기 (debounce 600ms, silent)
  useEffect(() => {
    if (selectionMode !== 'LATEST_N') return;
    if (debounceRef.current) clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => runPreview(true), 600);
    return () => {
      if (debounceRef.current) clearTimeout(debounceRef.current);
    };
  }, [selectionMode, runPreview]);

  // 모드 전환 시 미리보기 상태 초기화 — MANUAL → LATEST_N 진입 시 깔끔하게 다시 조회되도록
  useEffect(() => {
    if (selectionMode === 'MANUAL') setPreviewSources(null);
  }, [selectionMode]);

  // 0건일 때 원클릭 완화: 기간 두 단계 확장 (24 → 48 → 72) + 중요도 -0.1
  const handleRelaxFilter = () => {
    const next = [...new Set([6, 12, 24, 48, 72])].sort((a, b) => a - b);
    const idx = next.indexOf(latestNFilter.filterHoursAgo);
    const newHours = idx >= 0 && idx < next.length - 1 ? next[idx + 1] : 72;
    const newScore = Math.max(0, Math.round((latestNFilter.filterMinScore - 0.1) * 10) / 10);
    setLatestNFilter({ filterHoursAgo: newHours, filterMinScore: newScore });
    toast.info(`조건 완화: 기간 ${newHours}시간 · 중요도 ${newScore}`);
  };

  // CONTENT-001 / followup-content-next-btn-v2:
  //   - MANUAL: 1개 이상 선택
  //   - LATEST_N: 미리보기 실행 후 1개 이상 결과
  const canProceed =
    selectionMode === 'MANUAL'
      ? selectedArticles.length > 0
      : (previewSources?.length ?? 0) > 0;

  const blockedReason =
    selectionMode === 'MANUAL'
      ? selectedArticles.length === 0
        ? '기사를 1개 이상 선택하세요'
        : null
      : previewSources === null
        ? '미리보기를 실행 중입니다...'
        : previewSources.length === 0
          ? '조건에 맞는 기사가 없습니다 — 기간/중요도를 조정하세요'
          : null;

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
                onClick={() => runPreview(false)}
                disabled={previewMutation.isPending}
              >
                {previewMutation.isPending ? '조회 중...' : '다시 조회'}
              </Button>
              {previewMutation.isPending && (
                <span className="text-xs text-muted-foreground">
                  필터 변경에 따라 자동 조회 중...
                </span>
              )}
            </div>

            {/* 결과 영역 — 3가지 상태 분기 */}
            {previewSources === null ? (
              <p className="text-sm text-muted-foreground py-3">
                필터 조건에 맞춰 자동으로 기사를 조회합니다. 잠시만 기다려주세요...
              </p>
            ) : previewSources.length === 0 ? (
              <div className="rounded-lg border border-amber-200 bg-amber-50 p-4 space-y-3">
                <div>
                  <p className="text-sm font-medium text-amber-900">
                    조건에 맞는 기사가 없습니다.
                  </p>
                  <p className="text-xs text-amber-700 mt-1">
                    현재 조건: 최근 {latestNFilter.filterHoursAgo}시간 · 중요도 ≥{' '}
                    {latestNFilter.filterMinScore}
                    {latestNFilter.filterCategory && ` · 카테고리 ${latestNFilter.filterCategory}`}
                    {latestNFilter.filterContentType && ` · 유형 ${latestNFilter.filterContentType}`}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <Button
                    size="sm"
                    variant="outline"
                    className="border-amber-400 text-amber-900 hover:bg-amber-100"
                    onClick={handleRelaxFilter}
                    disabled={previewMutation.isPending}
                  >
                    기간/중요도 자동 완화
                  </Button>
                  <Button
                    size="sm"
                    variant="outline"
                    onClick={() => {
                      setLatestNFilter({
                        filterCategory: '',
                        filterContentType: '',
                        filterMinScore: 0.3,
                        filterHoursAgo: 72,
                      });
                      toast.info('필터를 초기화했습니다 (최근 72시간 · 중요도 0.3)');
                    }}
                    disabled={previewMutation.isPending}
                  >
                    필터 초기화
                  </Button>
                </div>
              </div>
            ) : (
              <div className="space-y-2">
                <p className="text-sm text-muted-foreground">
                  총 {previewSources.length}개 기사 자동 선택됨
                </p>
                {previewSources.map((src) => (
                  <SourceItem key={src.articleId} source={src} />
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {selectionMode === 'MANUAL' && <ManualSourceSelector />}

      <div className="flex items-center justify-between gap-3">
        <div className="flex flex-col gap-0.5">
          <p className="text-xs text-muted-foreground">
            {selectionMode === 'MANUAL'
              ? `선택 ${selectedArticles.length}/20`
              : previewSources === null
                ? '미리보기 준비 중...'
                : `미리보기 결과 ${previewSources.length}건`}
          </p>
          {blockedReason && (
            <p className="text-xs text-red-600 font-medium">⚠ {blockedReason}</p>
          )}
        </div>
        <Button
          onClick={() => setStep(2)}
          disabled={!canProceed}
          title={blockedReason ?? '다음 단계로'}
        >
          다음 →
        </Button>
      </div>
    </div>
  );
};

const ManualSourceSelector: FC = () => {
  const { selectedArticles, toggleArticle } = useContentJobStore();
  const [articleIdInput, setArticleIdInput] = useState('');
  const [isFetching, setIsFetching] = useState(false);

  // CONTENT-002 / handoff §4.1 followup-content-manual-id — ID 직접 입력 폼
  const handleAddById = async () => {
    const ids = articleIdInput
      .split(/[\s,]+/)
      .map((s) => s.trim())
      .filter(Boolean)
      .map(Number)
      .filter((n) => Number.isInteger(n) && n > 0);

    if (ids.length === 0) {
      toast.error('유효한 기사 ID를 입력하세요 (예: 1234 또는 1234, 5678)');
      return;
    }
    if (selectedArticles.length + ids.length > 20) {
      toast.error(`최대 20개까지 선택 가능합니다. 현재 ${selectedArticles.length}개`);
      return;
    }

    setIsFetching(true);
    let added = 0;
    let failed = 0;
    for (const id of ids) {
      if (selectedArticles.some((a) => a.id === id)) continue;
      try {
        const res = await articleApi.getById(id);
        const a = res?.data;
        if (!a) {
          failed++;
          continue;
        }
        toggleArticle({
          id: a.id,
          title: a.title,
          importanceScore: a.importanceScore,
          sentiment: a.sentiment,
          contentType: a.contentType,
          category: a.category,
        });
        added++;
      } catch {
        failed++;
      }
    }
    setIsFetching(false);
    setArticleIdInput('');
    if (added > 0) toast.success(`${added}개 기사 추가됨${failed > 0 ? ` (실패 ${failed}개)` : ''}`);
    else if (failed > 0) toast.error(`기사 조회 실패: ${failed}개`);
  };

  return (
    <Card>
      <CardContent className="pt-4 space-y-3">
        <p className="text-sm text-muted-foreground">
          선택됨: {selectedArticles.length}/20개 — 뉴스 큐레이션 페이지에서 선택하거나 아래에서 ID를 직접 입력하세요.
        </p>

        {/* ID 직접 입력 폼 */}
        <div className="flex gap-2">
          <Input
            type="text"
            inputMode="numeric"
            placeholder="기사 ID 입력 (예: 1234 또는 1234,5678)"
            value={articleIdInput}
            onChange={(e) => setArticleIdInput(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                e.preventDefault();
                if (!isFetching) handleAddById();
              }
            }}
            disabled={isFetching}
            className="flex-1"
          />
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={handleAddById}
            disabled={isFetching || !articleIdInput.trim()}
          >
            {isFetching ? '추가 중...' : '추가'}
          </Button>
        </div>

        {selectedArticles.length === 0 ? (
          <p className="text-center text-muted-foreground py-6 text-sm">
            선택된 기사가 없습니다. ID를 입력하거나 뉴스 큐레이션 페이지에서 기사를 선택해주세요.
          </p>
        ) : (
          <div className="space-y-2">
            {selectedArticles.map((article) => (
              <div key={article.id} className="flex items-center justify-between p-2 border rounded text-sm">
                <span className="line-clamp-1 flex-1">
                  <span className="text-xs text-muted-foreground mr-2">#{article.id}</span>
                  {article.title}
                </span>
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
