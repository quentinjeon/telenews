import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { contentApi } from '../api/contentApi';
import type {
  CreateLatestNJobRequest,
  CreateManualJobRequest,
  PreviewSourcesRequest,
  SuggestJobTitleRequest,
} from '@/entities/content';
import { toast } from 'sonner';

export const contentKeys = {
  all: ['content'] as const,
  jobs: () => [...contentKeys.all, 'jobs'] as const,
  job: (id: number) => [...contentKeys.jobs(), id] as const,
  jobStatus: (id: number) => [...contentKeys.job(id), 'status'] as const,
  contents: () => [...contentKeys.all, 'generated-contents'] as const,
  content: (id: number) => [...contentKeys.contents(), id] as const,
};

/** 콘텐츠 생성 작업 목록 */
export const useContentJobs = (page = 0, size = 20) =>
  useQuery({
    queryKey: [...contentKeys.jobs(), page, size],
    queryFn: () => contentApi.getJobs(page, size),
  });

/** 작업 상세 */
export const useContentJob = (id: number) =>
  useQuery({
    queryKey: contentKeys.job(id),
    queryFn: () => contentApi.getJobById(id),
    enabled: id > 0,
  });

/**
 * 작업 상태 폴링 (진행 중일 때만 활성)
 *
 * PRD 20260518-content-make-stabilization-prd.md F3:
 *   - status 가 COMPLETED 또는 FAILED 에 도달하면 refetchInterval 을 false 로 전환해
 *     자동으로 폴링을 종료한다. 이후에도 마지막 응답은 캐시에 남아 UI 가 안정적으로 표시됨.
 *   - enabled 자체를 끄면 마지막 status 가 사라질 수 있으므로 refetchInterval 만 조정.
 */
export const useContentJobStatusPolling = (id: number, enabled: boolean) =>
  useQuery({
    queryKey: contentKeys.jobStatus(id),
    queryFn: () => contentApi.getJobStatus(id),
    enabled: enabled && id > 0,
    refetchInterval: (query) => {
      const status = query.state.data?.data?.status;
      if (status === 'COMPLETED' || status === 'FAILED') return false;
      return 3000;
    },
    refetchIntervalInBackground: false,
  });

/** 소스 미리보기 */
export const usePreviewSources = () =>
  useMutation({
    mutationFn: (request: PreviewSourcesRequest) => contentApi.previewSources(request),
  });

/**
 * 작업 제목 AI 추천 (소스 기반)
 * PRD 20260518-content-make-prompt-control-prd.md F3
 */
export const useSuggestJobTitle = () =>
  useMutation({
    mutationFn: (request: SuggestJobTitleRequest) => contentApi.suggestTitle(request),
    onError: () => toast.error('제목 추천에 실패했습니다'),
  });

/** 수동 선택 작업 생성 */
export const useCreateManualJob = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request: CreateManualJobRequest) => contentApi.createManualJob(request),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contentKeys.jobs() });
      toast.success('콘텐츠 생성 작업이 시작되었습니다');
    },
    onError: () => toast.error('콘텐츠 생성 작업 시작에 실패했습니다'),
  });
};

/** 최신 N개 작업 생성 */
export const useCreateLatestNJob = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request: CreateLatestNJobRequest) => contentApi.createLatestNJob(request),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contentKeys.jobs() });
      toast.success('콘텐츠 생성 작업이 시작되었습니다');
    },
    onError: () => toast.error('콘텐츠 생성 작업 시작에 실패했습니다'),
  });
};

/** 생성된 콘텐츠 목록 */
export const useGeneratedContents = (page = 0, size = 20, status?: string) =>
  useQuery({
    queryKey: [...contentKeys.contents(), page, size, status],
    queryFn: () => contentApi.getContents(page, size, status),
  });

/** 콘텐츠 승인 */
export const useApproveContent = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => contentApi.approveContent(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contentKeys.contents() });
      toast.success('콘텐츠가 승인되었습니다');
    },
    onError: () => toast.error('승인에 실패했습니다'),
  });
};

/** 콘텐츠 반려 */
export const useRejectContent = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) =>
      contentApi.rejectContent(id, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contentKeys.contents() });
      toast.success('콘텐츠가 반려되었습니다');
    },
    onError: () => toast.error('반려에 실패했습니다'),
  });
};

/** 콘텐츠 수정 */
export const useEditContent = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, editedBody }: { id: number; editedBody: string }) =>
      contentApi.editContent(id, editedBody),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contentKeys.contents() });
      toast.success('콘텐츠가 수정되었습니다');
    },
    onError: () => toast.error('수정에 실패했습니다'),
  });
};

/**
 * 콘텐츠 Soft Delete
 * PRD 20260518-content-make-stabilization-prd.md F5
 */
export const useDeleteContent = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => contentApi.deleteContent(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contentKeys.contents() });
      toast.success('콘텐츠가 삭제되었습니다');
    },
    onError: () => toast.error('삭제에 실패했습니다'),
  });
};
