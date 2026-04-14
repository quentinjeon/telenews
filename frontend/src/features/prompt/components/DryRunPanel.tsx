'use client'

import { type FC, useState } from 'react'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import type { DryRunResponse, PromptTemplateDetail } from '@/entities/prompt'
import { useDryRun } from '../hooks/usePromptTemplates'
import { usePromptEditorStore } from '../stores/promptEditorStore'

interface Props {
  templateKey: string
  activeTemplate: PromptTemplateDetail
}

export const DryRunPanel: FC<Props> = ({ templateKey, activeTemplate }) => {
  const { editedPrompt, dryRunArticleIds } = usePromptEditorStore()
  const [result, setResult] = useState<DryRunResponse | null>(null)
  const [useEditedPrompt, setUseEditedPrompt] = useState(true)
  const dryRunMutation = useDryRun(templateKey)

  const handleRun = () => {
    dryRunMutation.mutate(
      {
        promptOverride: useEditedPrompt && editedPrompt ? editedPrompt : undefined,
        testArticleIds: dryRunArticleIds.length > 0 ? dryRunArticleIds : undefined,
      },
      { onSuccess: (res) => setResult(res.data.data ?? null) },
    )
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="rounded-md border p-4 flex flex-col gap-3">
        <div className="flex items-center gap-3">
          <Label>테스트할 프롬프트</Label>
          <div className="flex gap-2">
            <button
              className={`text-xs rounded-full px-3 py-1 border transition-colors ${useEditedPrompt ? 'bg-primary text-primary-foreground' : 'bg-background'}`}
              onClick={() => setUseEditedPrompt(true)}
            >
              현재 편집 중
            </button>
            <button
              className={`text-xs rounded-full px-3 py-1 border transition-colors ${!useEditedPrompt ? 'bg-primary text-primary-foreground' : 'bg-background'}`}
              onClick={() => setUseEditedPrompt(false)}
            >
              현재 활성 버전 (v{activeTemplate.version})
            </button>
          </div>
        </div>
        <p className="text-xs text-muted-foreground bg-muted rounded p-2 font-mono line-clamp-3">
          {useEditedPrompt && editedPrompt ? editedPrompt : activeTemplate.systemPrompt}
        </p>
        <Button
          onClick={handleRun}
          disabled={dryRunMutation.isPending}
          className="self-end"
        >
          {dryRunMutation.isPending ? '실행 중...' : '▶ 드라이런 실행'}
        </Button>
      </div>

      {result && (
        <div className="flex flex-col gap-2">
          <div className="flex items-center gap-2">
            <span className="text-sm font-semibold">결과</span>
            <Badge variant={result.isSuccess ? 'default' : 'destructive'}>
              {result.isSuccess ? '성공' : '실패'}
            </Badge>
            {result.durationMs && (
              <span className="text-xs text-muted-foreground">{(result.durationMs / 1000).toFixed(1)}초 소요</span>
            )}
            {result.promptTokens && (
              <span className="text-xs text-muted-foreground">
                토큰: {result.promptTokens} + {result.completionTokens}
              </span>
            )}
          </div>
          {result.isSuccess ? (
            <pre className="rounded-md border bg-muted p-3 text-xs font-mono overflow-auto max-h-80 whitespace-pre-wrap">
              {result.outputResult}
            </pre>
          ) : (
            <p className="text-sm text-destructive">{result.errorMessage}</p>
          )}
        </div>
      )}
    </div>
  )
}
