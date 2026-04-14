'use client'

import type { FC } from 'react'
import { useRouter } from 'next/navigation'
import { formatDistanceToNow } from 'date-fns'
import { ko } from 'date-fns/locale'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import type { PromptTemplateSummary } from '@/entities/prompt'
import { PROMPT_KEY_LABEL } from '@/entities/prompt'
import { PromptLayerBadge } from './PromptLayerBadge'

interface Props {
  template: PromptTemplateSummary
}

export const PromptTemplateCard: FC<Props> = ({ template }) => {
  const router = useRouter()

  return (
    <Card className="flex flex-col gap-3 hover:shadow-md transition-shadow">
      <CardHeader className="pb-2">
        <div className="flex items-start justify-between gap-2">
          <div className="flex flex-col gap-1">
            <PromptLayerBadge layer={template.layer} />
            <CardTitle className="text-sm font-mono text-muted-foreground">{template.templateKey}</CardTitle>
          </div>
          <span className="shrink-0 rounded-full bg-primary/10 px-2 py-0.5 text-xs font-semibold text-primary">
            v{template.activeVersion}
          </span>
        </div>
        <p className="text-base font-semibold">{PROMPT_KEY_LABEL[template.templateKey]}</p>
      </CardHeader>
      <CardContent className="flex flex-col gap-3">
        <p className="line-clamp-2 text-xs text-muted-foreground bg-muted/50 rounded p-2 font-mono">
          {template.systemPromptPreview}
        </p>
        <div className="flex items-center justify-between">
          <span className="text-xs text-muted-foreground">
            {formatDistanceToNow(new Date(template.lastModifiedAt), { addSuffix: true, locale: ko })}
            {' · '}
            {template.lastModifiedBy}
          </span>
          <Button
            size="sm"
            variant="outline"
            onClick={() => router.push(`/dashboard/prompts/${template.templateKey}`)}
          >
            편집
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}
