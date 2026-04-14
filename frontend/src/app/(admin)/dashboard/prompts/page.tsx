'use client'

import { Bot } from 'lucide-react'
import { usePromptTemplates } from '@/features/prompt/hooks/usePromptTemplates'
import { PromptTemplateCard } from '@/features/prompt/components/PromptTemplateCard'
import type { PromptLayer } from '@/entities/prompt'
import { PROMPT_LAYER_LABEL } from '@/entities/prompt'

const LAYER_ORDER: PromptLayer[] = ['LAYER_0', 'LAYER_1', 'LAYER_2']

export default function PromptsPage() {
  const { data: templates = [], isLoading } = usePromptTemplates()

  const grouped = LAYER_ORDER.reduce<Record<PromptLayer, typeof templates>>(
    (acc, layer) => {
      acc[layer] = templates.filter((t) => t.layer === layer)
      return acc
    },
    { LAYER_0: [], LAYER_1: [], LAYER_2: [] },
  )

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64 text-muted-foreground text-sm">
        불러오는 중...
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-8 p-6">
      <div className="flex items-center gap-3">
        <Bot className="h-6 w-6 text-primary" />
        <div>
          <h1 className="text-2xl font-bold">프롬프트 템플릿 관리</h1>
          <p className="text-sm text-muted-foreground">AI 콘텐츠 생성에 사용되는 프롬프트를 배포 없이 편집합니다.</p>
        </div>
      </div>

      {LAYER_ORDER.map((layer) => (
        <section key={layer}>
          <h2 className="text-sm font-semibold text-muted-foreground mb-3">{PROMPT_LAYER_LABEL[layer]}</h2>
          {grouped[layer].length === 0 ? (
            <p className="text-xs text-muted-foreground">없음</p>
          ) : (
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {grouped[layer].map((t) => (
                <PromptTemplateCard key={t.templateKey} template={t} />
              ))}
            </div>
          )}
        </section>
      ))}
    </div>
  )
}
