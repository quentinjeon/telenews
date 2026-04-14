'use client'

import type { FC } from 'react'
import { format } from 'date-fns'
import { ko } from 'date-fns/locale'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import type { PromptTemplateDetail } from '@/entities/prompt'
import { useActivatePromptVersion, useRollbackPromptVersion } from '../hooks/usePromptTemplates'

interface Props {
  templateKey: string
  versions: PromptTemplateDetail[]
  onPreview: (version: PromptTemplateDetail) => void
}

export const VersionHistoryList: FC<Props> = ({ templateKey, versions, onPreview }) => {
  const activateMutation = useActivatePromptVersion(templateKey)
  const rollbackMutation = useRollbackPromptVersion(templateKey)

  return (
    <div className="flex flex-col divide-y">
      {versions.map((v) => (
        <div key={v.version} className="flex items-center gap-3 py-3">
          <div className="flex-1 flex flex-col gap-0.5">
            <div className="flex items-center gap-2">
              <span className="font-semibold text-sm">v{v.version}</span>
              {v.isActive && <Badge variant="default" className="text-xs">활성</Badge>}
            </div>
            <span className="text-xs text-muted-foreground">
              {format(new Date(v.createdAt), 'yyyy-MM-dd HH:mm', { locale: ko })}
              {' · '}
              {v.createdBy}
            </span>
            {v.changeReason && (
              <span className="text-xs text-muted-foreground truncate max-w-sm">
                &ldquo;{v.changeReason}&rdquo;
              </span>
            )}
          </div>
          <div className="flex gap-2 shrink-0">
            <Button size="sm" variant="ghost" onClick={() => onPreview(v)}>
              미리보기
            </Button>
            {!v.isActive && (
              <>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => activateMutation.mutate(v.version)}
                  disabled={activateMutation.isPending}
                >
                  활성화
                </Button>
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() => {
                    if (confirm(`v${v.version}으로 롤백하시겠습니까?`)) {
                      rollbackMutation.mutate(v.version)
                    }
                  }}
                  disabled={rollbackMutation.isPending}
                >
                  롤백
                </Button>
              </>
            )}
          </div>
        </div>
      ))}
    </div>
  )
}
