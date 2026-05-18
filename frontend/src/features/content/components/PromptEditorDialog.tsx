'use client';

import { useEffect, useState, type FC } from 'react';
import { toast } from 'sonner';
import type { OutputFormat } from '@/entities/content';
import { OUTPUT_FORMAT_MAP } from '@/entities/content';
import type { PromptTemplateKey } from '@/entities/prompt';
import { usePromptTemplate, useUpdatePrompt } from '@/features/prompt/hooks/usePromptTemplates';
import { Button } from '@/components/ui/button';

const FORMAT_TO_PROMPT_KEY: Record<OutputFormat, PromptTemplateKey> = {
  TWITTER: 'GENERATE_TWITTER',
  BLOG: 'GENERATE_BLOG',
  NEWSLETTER: 'GENERATE_NEWSLETTER',
  REPORT: 'GENERATE_REPORT',
};

interface PromptEditorDialogProps {
  open: boolean;
  format: OutputFormat;
  /** 현재 store 에 저장된 1회성 override (없으면 활성 프롬프트 표시) */
  initialOverride?: string;
  onClose: () => void;
  /** "이번 작업에만 적용" — store 에만 저장 */
  onApplyOnce: (prompt: string) => void;
  /** "초기화" — override 제거 */
  onResetOverride: () => void;
}

/**
 * PRD 20260518-content-make-prompt-control-prd.md F1:
 *   Step 2 출력 형식 카드에서 진입하는 인라인 프롬프트 편집 다이얼로그.
 *   - 활성 프롬프트 표시 + textarea 편집
 *   - 액션 1: "이번 작업에만 적용" — store 임시 저장
 *   - 액션 2: "DB 저장 + 새 버전 활성화" — 기존 useUpdatePrompt 재사용 (PRD 20260414 변경 정책 준수)
 */
export const PromptEditorDialog: FC<PromptEditorDialogProps> = ({
  open,
  format,
  initialOverride,
  onClose,
  onApplyOnce,
  onResetOverride,
}) => {
  const promptKey = FORMAT_TO_PROMPT_KEY[format];
  const { data: detail, isLoading } = usePromptTemplate(promptKey);
  const updateMutation = useUpdatePrompt(promptKey);

  const [draft, setDraft] = useState<string>('');
  const [changeReason, setChangeReason] = useState<string>('');
  const [showActiveSource, setShowActiveSource] = useState<boolean>(true);

  // 다이얼로그가 열릴 때마다 초기 값 세팅.
  // 다이얼로그는 부모에서 mount 시점에만 prefill 이 필요하므로 useEffect 안 setState 가 필수 패턴.
  useEffect(() => {
    if (!open) return;
    if (initialOverride && initialOverride.trim().length > 0) {
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setDraft(initialOverride);
    } else if (detail?.systemPrompt) {
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setDraft(detail.systemPrompt);
    }
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setChangeReason('');
  }, [open, detail?.systemPrompt, initialOverride]);

  if (!open) return null;

  const handleApplyOnce = () => {
    const trimmed = draft.trim();
    if (!trimmed) {
      toast.error('프롬프트가 비어있습니다.');
      return;
    }
    if (trimmed.length > 10_000) {
      toast.error('프롬프트가 10,000자를 초과합니다.');
      return;
    }
    onApplyOnce(trimmed);
    toast.success('이번 작업에만 적용됩니다 (DB 저장 없음)');
    onClose();
  };

  const handleSaveToDb = () => {
    const trimmed = draft.trim();
    if (!trimmed) {
      toast.error('프롬프트가 비어있습니다.');
      return;
    }
    updateMutation.mutate(
      {
        systemPrompt: trimmed,
        ...(detail?.userTemplate ? { userTemplate: detail.userTemplate } : {}),
        changeReason: changeReason.trim() || '콘텐츠 만들기 위저드에서 편집',
        activateImmediately: true,
      },
      {
        onSuccess: () => {
          onResetOverride();
          onClose();
        },
      },
    );
  };

  const handleReset = () => {
    if (detail?.systemPrompt) {
      setDraft(detail.systemPrompt);
    }
    onResetOverride();
    toast.success('활성 프롬프트로 초기화됨');
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-3xl bg-card rounded-xl shadow-2xl flex flex-col max-h-[90vh]">
        <header className="px-6 py-4 border-b">
          <h2 className="text-lg font-bold">
            {OUTPUT_FORMAT_MAP[format]} — 프롬프트 편집
          </h2>
          <p className="text-xs text-muted-foreground mt-1">
            현재 활성 버전: v{detail?.version ?? '?'} ({detail?.createdBy ?? '-'} 작성)
          </p>
        </header>

        <main className="px-6 py-4 overflow-auto space-y-4 flex-1">
          {isLoading && <p className="text-sm text-muted-foreground">로딩 중...</p>}

          {detail && (
            <>
              <div className="rounded-lg border bg-muted/30">
                <button
                  type="button"
                  onClick={() => setShowActiveSource((v) => !v)}
                  className="w-full px-3 py-2 text-left text-xs font-medium text-muted-foreground hover:bg-muted"
                >
                  {showActiveSource ? '▼' : '▶'} 현재 활성 프롬프트 (참고용, 읽기 전용)
                </button>
                {showActiveSource && (
                  <pre className="px-3 pb-3 text-[11px] whitespace-pre-wrap text-muted-foreground border-t max-h-40 overflow-auto">
                    {detail.systemPrompt}
                  </pre>
                )}
              </div>

              <div>
                <label className="text-xs font-semibold block mb-1">
                  편집 ({draft.length.toLocaleString()}자 / 10,000자)
                </label>
                <textarea
                  value={draft}
                  onChange={(e) => setDraft(e.target.value)}
                  rows={14}
                  className="w-full border rounded-lg px-3 py-2 text-sm font-mono focus:outline-none focus:ring-2 focus:ring-primary"
                />
              </div>

              <div>
                <label className="text-xs font-semibold block mb-1">
                  변경 이유 (DB 저장 시에만 사용)
                </label>
                <input
                  type="text"
                  value={changeReason}
                  onChange={(e) => setChangeReason(e.target.value)}
                  placeholder="예: X 스타일 톤으로 변경, 본문에 핵심 1줄 추가"
                  className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-primary"
                />
              </div>
            </>
          )}
        </main>

        <footer className="px-6 py-4 border-t flex flex-wrap items-center justify-between gap-2">
          <Button variant="outline" size="sm" onClick={handleReset}>
            ↺ 활성 프롬프트로 초기화
          </Button>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm" onClick={onClose}>
              취소
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={handleApplyOnce}
              disabled={!draft.trim()}
            >
              이번 작업에만 적용
            </Button>
            <Button
              size="sm"
              onClick={handleSaveToDb}
              disabled={!draft.trim() || updateMutation.isPending}
            >
              {updateMutation.isPending ? '저장 중...' : 'DB 저장 + 새 버전 활성화'}
            </Button>
          </div>
        </footer>
      </div>
    </div>
  );
};
