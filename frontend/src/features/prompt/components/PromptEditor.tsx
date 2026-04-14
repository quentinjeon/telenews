'use client'

import type { FC } from 'react'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Input } from '@/components/ui/input'
import { Checkbox } from '@/components/ui/checkbox'
import { usePromptEditorStore } from '../stores/promptEditorStore'
import { useUpdatePrompt } from '../hooks/usePromptTemplates'

interface Props {
  templateKey: string
  onCancel: () => void
}

export const PromptEditor: FC<Props> = ({ templateKey, onCancel }) => {
  const { editedPrompt, changeReason, activateImmediately, setEditedPrompt, setChangeReason, setActivateImmediately } =
    usePromptEditorStore()
  const updateMutation = useUpdatePrompt(templateKey)

  const handleSave = () => {
    if (!changeReason.trim()) {
      alert('수정 사유를 입력해주세요.')
      return
    }
    updateMutation.mutate(
      { systemPrompt: editedPrompt, changeReason, activateImmediately },
      { onSuccess: onCancel },
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-2">
        <Label>시스템 프롬프트</Label>
        <textarea
          className="min-h-[400px] w-full rounded-md border border-input bg-background px-3 py-2 font-mono text-sm ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring resize-y"
          value={editedPrompt}
          onChange={(e) => setEditedPrompt(e.target.value)}
          spellCheck={false}
        />
      </div>
      <div className="flex flex-col gap-2">
        <Label>수정 사유 *</Label>
        <Input
          placeholder="변경 내용을 간략히 입력하세요"
          value={changeReason}
          onChange={(e) => setChangeReason(e.target.value)}
        />
      </div>
      <div className="flex items-center gap-2">
        <Checkbox
          id="activate"
          checked={activateImmediately}
          onCheckedChange={(v) => setActivateImmediately(!!v)}
        />
        <Label htmlFor="activate" className="cursor-pointer">저장 즉시 활성화</Label>
      </div>
      <div className="flex gap-2 justify-end">
        <Button variant="ghost" onClick={onCancel} disabled={updateMutation.isPending}>취소</Button>
        <Button onClick={handleSave} disabled={updateMutation.isPending}>
          {updateMutation.isPending ? '저장 중...' : `저장 (새 버전 생성)`}
        </Button>
      </div>
    </div>
  )
}
