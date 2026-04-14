'use client';

import { type FC, useState } from 'react';
import { ChevronDown, ChevronRight, FileText, Sparkles, Zap } from 'lucide-react';
import type { ContentJob } from '@/entities/content';

interface Props {
  job: ContentJob;
}

/**
 * 콘텐츠 생성 파이프라인 추적 컴포넌트
 *
 * 각 레이어의 입출력 변환 과정을 시각적으로 표시:
 *   Layer 0 출력 → Layer 1 출력 → Layer 2 출력
 *   (소스 기사)    (정제 인사이트)  (최종 콘텐츠)
 */
export const ContentPipelineTrace: FC<Props> = ({ job }) => {
  const [openLayer, setOpenLayer] = useState<0 | 1 | 2 | null>(null);

  const toggle = (layer: 0 | 1 | 2) =>
    setOpenLayer((prev) => (prev === layer ? null : layer));

  return (
    <div className="space-y-2">
      <p className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-3">
        파이프라인 추적
      </p>

      {/* ── Layer 0: 소스 기사 (Layer 0 AI 요약 결과) ─────────────── */}
      <LayerSection
        layer={0}
        icon={<FileText className="h-3.5 w-3.5" />}
        label="Layer 0 — 소스 기사"
        sublabel={`${job.sources.length}개 기사 요약 (수집 시 AI 자동 생성)`}
        isOpen={openLayer === 0}
        isEmpty={job.sources.length === 0}
        onToggle={() => toggle(0)}
        badgeColor="bg-blue-100 text-blue-700"
      >
        <div className="space-y-3">
          {job.sources.map((source) => (
            <div key={source.articleId} className="rounded-lg border bg-muted/30 p-3 text-xs">
              <div className="flex items-start justify-between gap-2 mb-1.5">
                <p className="font-medium text-foreground line-clamp-2">{source.title}</p>
                <div className="flex gap-1 shrink-0">
                  <SentimentBadge sentiment={source.sentiment} />
                  <span className="px-1.5 py-0.5 rounded bg-muted text-muted-foreground">
                    중요도 {(source.importanceScore * 100).toFixed(0)}%
                  </span>
                </div>
              </div>
              <p className="text-muted-foreground line-clamp-3">{source.summary}</p>
              <p className="mt-1 text-muted-foreground/70">
                {source.contentType} · {source.category}
              </p>
            </div>
          ))}
        </div>
      </LayerSection>

      {/* 변환 화살표 */}
      <TransformArrow label="REFINE_COMMON 프롬프트 적용" />

      {/* ── Layer 1: 정제 인사이트 ─────────────────────────────────── */}
      <LayerSection
        layer={1}
        icon={<Sparkles className="h-3.5 w-3.5" />}
        label="Layer 1 — 정제된 인사이트"
        sublabel="N개 기사 → 핵심 JSON (REFINE_COMMON)"
        isOpen={openLayer === 1}
        isEmpty={!job.refinedContext}
        onToggle={() => toggle(1)}
        badgeColor="bg-amber-100 text-amber-700"
      >
        {job.refinedContext && (
          <div className="space-y-3 text-xs">
            <Field label="핵심 메시지" value={job.refinedContext.core_message} />

            {job.refinedContext.key_points?.length > 0 && (
              <div>
                <p className="font-medium text-muted-foreground mb-1">핵심 포인트</p>
                <ul className="space-y-1">
                  {job.refinedContext.key_points.map((kp, i) => (
                    <li key={i} className="flex gap-2">
                      <span className="text-muted-foreground/60 shrink-0">
                        {(kp.importance * 100).toFixed(0)}%
                      </span>
                      <span>{kp.point}</span>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <Field label="시장 영향" value={job.refinedContext.market_impact} />

            {job.refinedContext.risk_factors?.length > 0 && (
              <div>
                <p className="font-medium text-muted-foreground mb-1">리스크 요인</p>
                <ul className="list-disc list-inside space-y-0.5 text-muted-foreground">
                  {job.refinedContext.risk_factors.map((r, i) => (
                    <li key={i}>{r}</li>
                  ))}
                </ul>
              </div>
            )}

            <div className="flex gap-4">
              <Field label="감성" value={job.refinedContext.overall_sentiment} inline />
              <Field
                label="중요도"
                value={`${(job.refinedContext.overall_importance * 100).toFixed(0)}%`}
                inline
              />
            </div>

            {job.refinedContext.suggested_tags?.length > 0 && (
              <div className="flex flex-wrap gap-1">
                {job.refinedContext.suggested_tags.map((tag, i) => (
                  <span key={i} className="px-2 py-0.5 rounded-full bg-muted text-muted-foreground">
                    {tag}
                  </span>
                ))}
              </div>
            )}
          </div>
        )}
      </LayerSection>

      {/* 변환 화살표 */}
      <TransformArrow label={`GENERATE_${job.outputFormat} 프롬프트 적용`} />

      {/* ── Layer 2: 최종 콘텐츠 (요약만 표시, 상세는 상단에 있음) ── */}
      <LayerSection
        layer={2}
        icon={<Zap className="h-3.5 w-3.5" />}
        label="Layer 2 — 최종 콘텐츠"
        sublabel={`${job.outputFormat} 포맷 생성 (GENERATE_${job.outputFormat})`}
        isOpen={openLayer === 2}
        isEmpty={!job.generatedContent}
        onToggle={() => toggle(2)}
        badgeColor="bg-green-100 text-green-700"
      >
        {job.generatedContent && (
          <div className="text-xs space-y-2">
            <div className="flex gap-4">
              {job.generatedContent.qualityScore != null && (
                <Field
                  label="품질 점수"
                  value={`${(job.generatedContent.qualityScore * 100).toFixed(0)}%`}
                  inline
                />
              )}
              <Field label="상태" value={job.generatedContent.status} inline />
              {job.generatedContent.isEdited && (
                <span className="text-amber-600 font-medium">수동 편집됨</span>
              )}
            </div>
            <div className="rounded-lg border bg-muted/30 p-3">
              <p className="text-muted-foreground line-clamp-5 whitespace-pre-wrap">
                {(job.generatedContent.editedBody ?? job.generatedContent.contentBody).slice(0, 400)}
                {job.generatedContent.contentBody.length > 400 && '...'}
              </p>
            </div>
          </div>
        )}
      </LayerSection>
    </div>
  );
};

// ── 내부 컴포넌트 ─────────────────────────────────────────────────────

interface LayerSectionProps {
  layer: 0 | 1 | 2;
  icon: React.ReactNode;
  label: string;
  sublabel: string;
  isOpen: boolean;
  isEmpty: boolean;
  onToggle: () => void;
  badgeColor: string;
  children?: React.ReactNode;
}

const LayerSection: FC<LayerSectionProps> = ({
  icon, label, sublabel, isOpen, isEmpty, onToggle, badgeColor, children,
}) => (
  <div className="rounded-lg border">
    <button
      onClick={onToggle}
      disabled={isEmpty}
      className="w-full flex items-center gap-2 p-3 text-left hover:bg-muted/40 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
    >
      <span className={`flex items-center gap-1 px-2 py-0.5 rounded text-xs font-medium ${badgeColor}`}>
        {icon}
        {label}
      </span>
      <span className="text-xs text-muted-foreground flex-1">{sublabel}</span>
      {!isEmpty && (
        <span className="text-muted-foreground">
          {isOpen ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />}
        </span>
      )}
    </button>
    {isOpen && !isEmpty && (
      <div className="px-3 pb-3 border-t bg-muted/10">{children}</div>
    )}
  </div>
);

const TransformArrow: FC<{ label: string }> = ({ label }) => (
  <div className="flex items-center gap-2 py-0.5 pl-3">
    <div className="w-px h-5 bg-border" />
    <span className="text-[11px] text-muted-foreground/70 italic">{label}</span>
  </div>
);

const SentimentBadge: FC<{ sentiment: string }> = ({ sentiment }) => {
  const map: Record<string, string> = {
    POSITIVE: 'bg-green-100 text-green-700',
    NEGATIVE: 'bg-red-100 text-red-700',
    NEUTRAL: 'bg-gray-100 text-gray-600',
  };
  return (
    <span className={`px-1.5 py-0.5 rounded text-[10px] font-medium ${map[sentiment] ?? 'bg-muted text-muted-foreground'}`}>
      {sentiment}
    </span>
  );
};

const Field: FC<{ label: string; value: string; inline?: boolean }> = ({ label, value, inline }) => (
  <div className={inline ? 'flex gap-1.5 items-baseline' : ''}>
    <p className={`font-medium text-muted-foreground ${inline ? '' : 'mb-0.5'}`}>{label}</p>
    <p className="text-foreground">{value}</p>
  </div>
);
