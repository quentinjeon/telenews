import { apiClient } from '@/shared/api/apiClient'
import type { ApiResponse } from '@/entities/common'
import type {
  DryRunLog,
  DryRunRequest,
  DryRunResponse,
  PromptRollbackResponse,
  PromptTemplateDetail,
  PromptTemplateSummary,
  PromptVersionCreatedResponse,
  UpdatePromptTemplateRequest,
} from '@/entities/prompt'

const BASE = '/api/v1/admin/prompt-templates'

export const promptApi = {
  getAll: () =>
    apiClient.get<ApiResponse<PromptTemplateSummary[]>>(BASE),

  getByKey: (key: string) =>
    apiClient.get<ApiResponse<PromptTemplateDetail>>(`${BASE}/${key}`),

  getVersions: (key: string) =>
    apiClient.get<ApiResponse<PromptTemplateDetail[]>>(`${BASE}/${key}/versions`),

  getVersionDetail: (key: string, version: number) =>
    apiClient.get<ApiResponse<PromptTemplateDetail>>(`${BASE}/${key}/versions/${version}`),

  update: (key: string, body: UpdatePromptTemplateRequest) =>
    apiClient.put<ApiResponse<PromptVersionCreatedResponse>>(`${BASE}/${key}`, body),

  activate: (key: string, version: number) =>
    apiClient.post<ApiResponse<PromptVersionCreatedResponse>>(`${BASE}/${key}/activate/${version}`),

  rollback: (key: string, version: number) =>
    apiClient.post<ApiResponse<PromptRollbackResponse>>(`${BASE}/${key}/rollback/${version}`),

  dryRun: (key: string, body: DryRunRequest) =>
    apiClient.post<ApiResponse<DryRunResponse>>(`${BASE}/${key}/dry-run`, body),

  getDryRunLogs: (key: string, page = 0, size = 20) =>
    apiClient.get<ApiResponse<DryRunLog[]>>(`${BASE}/${key}/dry-run-logs`, { params: { page, size } }),
}
