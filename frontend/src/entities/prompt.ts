export type PromptLayer = 'LAYER_0' | 'LAYER_1' | 'LAYER_2'

export type PromptTemplateKey =
  | 'SUMMARIZE_NEWS'
  | 'SUMMARIZE_DISCLOSURE'
  | 'SUMMARIZE_RESEARCH'
  | 'REFINE_COMMON'
  | 'GENERATE_TWITTER'
  | 'GENERATE_BLOG'
  | 'GENERATE_NEWSLETTER'
  | 'GENERATE_REPORT'

export const PROMPT_LAYER_LABEL: Record<PromptLayer, string> = {
  LAYER_0: 'Layer 0 — 기사 요약',
  LAYER_1: 'Layer 1 — 정제',
  LAYER_2: 'Layer 2 — 포맷 생성',
}

export const PROMPT_KEY_LABEL: Record<PromptTemplateKey, string> = {
  SUMMARIZE_NEWS: '뉴스 요약',
  SUMMARIZE_DISCLOSURE: '공시 요약',
  SUMMARIZE_RESEARCH: '리서치 요약',
  REFINE_COMMON: '인사이트 정제 (공통)',
  GENERATE_TWITTER: '트위터 스레드 생성',
  GENERATE_BLOG: '블로그 포스트 생성',
  GENERATE_NEWSLETTER: '뉴스레터 생성',
  GENERATE_REPORT: '리포트 생성',
}

export interface PromptTemplateSummary {
  templateKey: PromptTemplateKey
  layer: PromptLayer
  outputFormat: string | null
  activeVersion: number
  systemPromptPreview: string
  lastModifiedAt: string
  lastModifiedBy: string
}

export interface PromptTemplateDetail {
  id: number
  templateKey: PromptTemplateKey
  layer: PromptLayer
  outputFormat: string | null
  systemPrompt: string
  userTemplate: string | null
  version: number
  isActive: boolean
  changeReason: string | null
  createdBy: string
  createdAt: string
  updatedAt: string
}

export interface PromptVersionCreatedResponse {
  templateKey: string
  newVersion: number
  isActive: boolean
  message: string
}

export interface PromptRollbackResponse {
  templateKey: string
  rolledBackFromVersion: number
  newVersion: number
  message: string
}

export interface DryRunResponse {
  dryRunLogId: number
  templateKey: string
  isSuccess: boolean
  outputResult: string | null
  durationMs: number | null
  promptTokens: number | null
  completionTokens: number | null
  errorMessage: string | null
}

export interface DryRunLog {
  id: number
  templateKey: string
  inputSummary: string | null
  outputResult: string | null
  isSuccess: boolean
  errorMessage: string | null
  durationMs: number | null
  promptTokens: number | null
  completionTokens: number | null
  createdBy: string
  createdAt: string
}

export interface UpdatePromptTemplateRequest {
  systemPrompt: string
  userTemplate?: string
  changeReason: string
  activateImmediately: boolean
}

export interface DryRunRequest {
  promptOverride?: string
  testArticleIds?: number[]
  refinedContextOverride?: Record<string, unknown>
}
