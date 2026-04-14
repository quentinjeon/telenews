import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import type { DryRunRequest, UpdatePromptTemplateRequest } from '@/entities/prompt'
import { promptApi } from '../api/promptApi'

export const promptKeys = {
  all: ['prompts'] as const,
  lists: () => [...promptKeys.all, 'list'] as const,
  detail: (key: string) => [...promptKeys.all, 'detail', key] as const,
  versions: (key: string) => [...promptKeys.all, 'versions', key] as const,
  versionDetail: (key: string, version: number) => [...promptKeys.all, 'version', key, version] as const,
  dryRunLogs: (key: string) => [...promptKeys.all, 'dryRunLogs', key] as const,
}

export const usePromptTemplates = () =>
  useQuery({
    queryKey: promptKeys.lists(),
    queryFn: () => promptApi.getAll().then((r) => r.data.data ?? []),
  })

export const usePromptTemplate = (key: string) =>
  useQuery({
    queryKey: promptKeys.detail(key),
    queryFn: () => promptApi.getByKey(key).then((r) => r.data.data),
    enabled: !!key,
  })

export const usePromptVersions = (key: string) =>
  useQuery({
    queryKey: promptKeys.versions(key),
    queryFn: () => promptApi.getVersions(key).then((r) => r.data.data ?? []),
    enabled: !!key,
  })

export const usePromptVersionDetail = (key: string, version: number) =>
  useQuery({
    queryKey: promptKeys.versionDetail(key, version),
    queryFn: () => promptApi.getVersionDetail(key, version).then((r) => r.data.data),
    enabled: !!key && version > 0,
  })

export const useDryRunLogs = (key: string) =>
  useQuery({
    queryKey: promptKeys.dryRunLogs(key),
    queryFn: () => promptApi.getDryRunLogs(key).then((r) => r.data.data ?? []),
    enabled: !!key,
  })

export const useUpdatePrompt = (key: string) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (body: UpdatePromptTemplateRequest) => promptApi.update(key, body),
    onSuccess: (res) => {
      toast.success(res.data.data?.message ?? '저장되었습니다.')
      qc.invalidateQueries({ queryKey: promptKeys.detail(key) })
      qc.invalidateQueries({ queryKey: promptKeys.versions(key) })
      qc.invalidateQueries({ queryKey: promptKeys.lists() })
    },
    onError: () => toast.error('저장에 실패했습니다.'),
  })
}

export const useActivatePromptVersion = (key: string) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (version: number) => promptApi.activate(key, version),
    onSuccess: (res) => {
      toast.success(res.data.data?.message ?? '활성화되었습니다.')
      qc.invalidateQueries({ queryKey: promptKeys.detail(key) })
      qc.invalidateQueries({ queryKey: promptKeys.versions(key) })
      qc.invalidateQueries({ queryKey: promptKeys.lists() })
    },
    onError: () => toast.error('활성화에 실패했습니다.'),
  })
}

export const useRollbackPromptVersion = (key: string) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (version: number) => promptApi.rollback(key, version),
    onSuccess: (res) => {
      toast.success(res.data.data?.message ?? '롤백되었습니다.')
      qc.invalidateQueries({ queryKey: promptKeys.detail(key) })
      qc.invalidateQueries({ queryKey: promptKeys.versions(key) })
      qc.invalidateQueries({ queryKey: promptKeys.lists() })
    },
    onError: () => toast.error('롤백에 실패했습니다.'),
  })
}

export const useDryRun = (key: string) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (body: DryRunRequest) => promptApi.dryRun(key, body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: promptKeys.dryRunLogs(key) })
    },
    onError: () => toast.error('드라이런에 실패했습니다.'),
  })
}
