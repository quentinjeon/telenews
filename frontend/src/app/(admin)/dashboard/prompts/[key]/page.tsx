'use client'

import { use, useState } from 'react'
import { useRouter } from 'next/navigation'
import { ArrowLeft, History, Play, Pencil } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import type { PromptTemplateDetail } from '@/entities/prompt'
import { PROMPT_KEY_LABEL } from '@/entities/prompt'
import { usePromptTemplate, usePromptVersions } from '@/features/prompt/hooks/usePromptTemplates'
import { usePromptEditorStore } from '@/features/prompt/stores/promptEditorStore'
import { PromptLayerBadge } from '@/features/prompt/components/PromptLayerBadge'
import { PromptEditor } from '@/features/prompt/components/PromptEditor'
import { DryRunPanel } from '@/features/prompt/components/DryRunPanel'
import { VersionHistoryList } from '@/features/prompt/components/VersionHistoryList'

type Tab = 'view' | 'edit' | 'dryrun' | 'history'

export default function PromptDetailPage({ params }: { params: Promise<{ key: string }> }) {
  const { key } = use(params)
  const router = useRouter()
  const [activeTab, setActiveTab] = useState<Tab>('view')
  const [previewVersion, setPreviewVersion] = useState<PromptTemplateDetail | null>(null)

  const { data: template, isLoading } = usePromptTemplate(key)
  const { data: versions = [] } = usePromptVersions(key)
  const { initEditor } = usePromptEditorStore()

  const handleEditStart = () => {
    if (template) {
      initEditor(template)
      setActiveTab('edit')
    }
  }

  if (isLoading || !template) {
    return (
      <div className="flex items-center justify-center h-64 text-muted-foreground text-sm">
        {isLoading ? '불러오는 중...' : '템플릿을 찾을 수 없습니다.'}
      </div>
    )
  }

  const displayTemplate = previewVersion ?? template

  return (
    <div className="flex flex-col gap-6 p-6 max-w-4xl">
      {/* 헤더 */}
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => router.back()}>
          <ArrowLeft className="h-4 w-4" />
        </Button>
        <div className="flex-1 flex flex-col gap-1">
          <div className="flex items-center gap-2">
            <PromptLayerBadge layer={template.layer} />
            <Badge variant="outline">v{template.version} 활성</Badge>
            {previewVersion && (
              <Badge variant="secondary">미리보기: v{previewVersion.version}</Badge>
            )}
          </div>
          <h1 className="text-xl font-bold">
            {PROMPT_KEY_LABEL[template.templateKey]}
          </h1>
          <p className="text-xs font-mono text-muted-foreground">{template.templateKey}</p>
        </div>
      </div>

      {/* 탭 */}
      <div className="flex gap-1 border-b">
        {([
          { id: 'view', label: '현재 프롬프트' },
          { id: 'edit', label: '편집', icon: <Pencil className="h-3 w-3" /> },
          { id: 'dryrun', label: '드라이런', icon: <Play className="h-3 w-3" /> },
          { id: 'history', label: '버전 이력', icon: <History className="h-3 w-3" /> },
        ] as { id: Tab; label: string; icon?: React.ReactNode }[]).map((tab) => (
          <button
            key={tab.id}
            className={`flex items-center gap-1.5 px-4 py-2 text-sm font-medium border-b-2 transition-colors ${
              activeTab === tab.id
                ? 'border-primary text-primary'
                : 'border-transparent text-muted-foreground hover:text-foreground'
            }`}
            onClick={() => {
              setActiveTab(tab.id)
              if (tab.id === 'edit') handleEditStart()
              if (tab.id !== 'history') setPreviewVersion(null)
            }}
          >
            {tab.icon}
            {tab.label}
          </button>
        ))}
      </div>

      {/* 컨텐츠 */}
      <div>
        {activeTab === 'view' && (
          <div className="flex flex-col gap-4">
            <div className="flex justify-between items-center">
              <span className="text-sm font-semibold text-muted-foreground">시스템 프롬프트</span>
              <Button size="sm" onClick={handleEditStart}>
                <Pencil className="h-3 w-3 mr-1" />
                편집 시작
              </Button>
            </div>
            <pre className="rounded-md border bg-muted/50 p-4 text-sm font-mono whitespace-pre-wrap overflow-auto max-h-[600px]">
              {displayTemplate.systemPrompt}
            </pre>
            {displayTemplate.changeReason && (
              <p className="text-xs text-muted-foreground">
                마지막 수정 사유: &ldquo;{displayTemplate.changeReason}&rdquo;
              </p>
            )}
          </div>
        )}

        {activeTab === 'edit' && (
          <PromptEditor
            templateKey={key}
            onCancel={() => setActiveTab('view')}
          />
        )}

        {activeTab === 'dryrun' && (
          <DryRunPanel templateKey={key} activeTemplate={template} />
        )}

        {activeTab === 'history' && (
          <VersionHistoryList
            templateKey={key}
            versions={versions}
            onPreview={(v) => {
              setPreviewVersion(v)
              setActiveTab('view')
            }}
          />
        )}
      </div>
    </div>
  )
}
