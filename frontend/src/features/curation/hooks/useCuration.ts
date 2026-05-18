'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useEffect, useCallback, useRef } from 'react';
import { curationApi } from '../api/curationApi';
import type { ReviewRequest, RejectRequest, HoldRequest, EditArticleRequest, EditorNoteRequest } from '../api/curationApi';
import { toast } from 'sonner';

/**
 * Axios 에러에서 백엔드 메시지 추출
 * - 백엔드 표준 응답: { success: false, error: { code, message }, ... }
 * - ECONNABORTED (timeout) 시 백엔드는 계속 진행 중일 수 있음을 안내
 */
function extractErrorMessage(error: unknown, fallback: string): string {
  const axErr = error as {
    code?: string;
    response?: { data?: { error?: { message?: string; code?: string } } };
    message?: string;
  };
  if (axErr?.code === 'ECONNABORTED' || /timeout/i.test(axErr?.message ?? '')) {
    return '요청 시간 초과 — 백엔드 작업은 계속 진행 중일 수 있습니다. 잠시 후 새로고침해 결과를 확인하세요.';
  }
  return axErr?.response?.data?.error?.message ?? axErr?.message ?? fallback;
}

/**
 * 큐레이션 Query Key 팩토리
 */
export const curationKeys = {
  all: ['curation'] as const,
  queue: (page: number, size: number, contentType?: string) =>
    ['curation', 'queue', { page, size, contentType }] as const,
  byStatus: (status: string, page: number, size: number, contentType?: string) =>
    ['curation', 'by-status', status, { page, size, contentType }] as const,
  stats: (contentType?: string) => ['curation', 'stats', { contentType }] as const,
};

/**
 * 큐레이션 대기 아티클 목록 (contentType 필터 지원)
 */
export function useCurationQueue(page = 0, size = 20, contentType?: string) {
  return useQuery({
    queryKey: curationKeys.queue(page, size, contentType),
    queryFn: () => curationApi.getCurationQueue(page, size, contentType),
    staleTime: 30 * 1000, // 30초
  });
}

/**
 * 상태별 아티클 목록 (contentType 필터 지원)
 */
export function useCurationByStatus(status: string, page = 0, size = 20, contentType?: string) {
  return useQuery({
    queryKey: curationKeys.byStatus(status, page, size, contentType),
    queryFn: () => curationApi.getByStatus(status, page, size, contentType),
    enabled: !!status,
    staleTime: 30 * 1000,
  });
}

/**
 * 큐레이션 통계 (contentType 필터 지원)
 */
export function useCurationStats(contentType?: string) {
  return useQuery({
    queryKey: curationKeys.stats(contentType),
    queryFn: () => curationApi.getCurationStats(contentType),
    staleTime: 15 * 1000, // 15초
  });
}

/**
 * 검토 시작 Mutation
 */
export function useStartReview() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: ReviewRequest }) =>
      curationApi.startReview(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success('검토가 시작되었습니다.');
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '검토 시작에 실패했습니다.'));
    },
  });
}

/**
 * 아티클 발행 Mutation
 */
export function usePublishArticle() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => curationApi.publish(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success('아티클이 발행되었습니다!');
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '발행에 실패했습니다.'));
    },
  });
}

/**
 * 일괄 발행 Mutation
 */
export function useBatchPublish() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (articleIds: number[]) =>
      curationApi.batchPublish({ articleIds }),
    onSuccess: (response, articleIds) => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      // 실제 발행된 건수는 응답의 PUBLISHED 상태 개수로 카운트
      const publishedCount = (response?.data ?? []).filter((a) => a.status === 'PUBLISHED').length;
      const skipped = articleIds.length - publishedCount;
      if (publishedCount > 0 && skipped === 0) {
        toast.success(`${publishedCount}개 아티클이 발행되었습니다!`);
      } else if (publishedCount > 0 && skipped > 0) {
        toast.success(`${publishedCount}개 발행, ${skipped}개 건너뜀 (이미 발행되었거나 발행 불가 상태)`);
      } else {
        toast.warning(`발행 가능한 아티클이 없습니다. (${skipped}개 모두 건너뜀)`);
      }
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '일괄 발행에 실패했습니다.'));
    },
  });
}

/**
 * 전체 발행 Mutation (필터 기반)
 */
export function usePublishAllArticles() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ status, contentType }: { status?: string; contentType?: string }) =>
      curationApi.publishAll(status, contentType),
    onSuccess: (response) => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      const result = response?.data;
      if (!result) {
        toast.success('전체 발행이 완료되었습니다.');
        return;
      }
      const { published, skipped, failed } = result;
      const parts: string[] = [`${published}건 발행`];
      if (skipped > 0) parts.push(`${skipped}건 건너뜀`);
      if (failed > 0) parts.push(`${failed}건 실패`);
      if (published > 0) {
        toast.success(`전체 발행 완료: ${parts.join(', ')}`);
      } else {
        toast.warning(`발행할 기사가 없습니다: ${parts.join(', ')}`);
      }
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '전체 발행에 실패했습니다.'));
    },
  });
}

/**
 * 반려 Mutation
 */
export function useRejectArticle() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: RejectRequest }) =>
      curationApi.reject(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success('아티클이 반려되었습니다.');
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '반려에 실패했습니다.'));
    },
  });
}

/**
 * 보류 Mutation
 */
export function useHoldArticle() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: HoldRequest }) =>
      curationApi.putOnHold(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success('아티클이 보류되었습니다.');
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '보류에 실패했습니다.'));
    },
  });
}

/**
 * 아티클 편집 Mutation
 */
export function useEditArticle() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: EditArticleRequest }) =>
      curationApi.editArticle(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success('아티클이 수정되었습니다.');
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '수정에 실패했습니다.'));
    },
  });
}

/**
 * 편집자 노트 업데이트 Mutation
 */
export function useUpdateEditorNote() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: EditorNoteRequest }) =>
      curationApi.updateEditorNote(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success('편집자 노트가 수정되었습니다.');
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '노트 수정에 실패했습니다.'));
    },
  });
}

/**
 * RSS 수집 상태 Query Key
 */
export const rssCollectionKeys = {
  status: () => ['rss-collection', 'status'] as const,
};

/**
 * RSS 수집 상태 폴링 Hook
 * - 수집 중(RUNNING)이면 3초 간격으로 자동 폴링
 * - COMPLETED/FAILED 시 폴링 중지 + 결과 표시
 */
export function useRssCollectionStatus(enabled: boolean) {
  return useQuery({
    queryKey: rssCollectionKeys.status(),
    queryFn: () => curationApi.getRssCollectionStatus(),
    enabled,
    refetchInterval: (query) => {
      const status = query.state.data?.data?.status;
      // RUNNING 상태일 때만 3초 간격 폴링
      return status === 'RUNNING' ? 3000 : false;
    },
    staleTime: 0, // 항상 최신 데이터
  });
}

/**
 * RSS 뉴스 비동기 수집 Hook
 * - 수집 요청 → 로딩 토스트 → 폴링으로 진행 상태 추적 → 같은 토스트를 결과로 업데이트
 * - 페이지 재방문 시 이전 결과에 대한 중복 토스트 방지
 */
export function useCollectRss() {
  const queryClient = useQueryClient();

  // 이미 처리한 Job의 completedAt을 추적하여 중복 토스트 방지
  const handledCompletedAtRef = useRef<string | null>(null);
  // RUNNING 상태를 거쳤는지 추적 (초기 로드 시 COMPLETED 토스트 방지)
  const hasSeenRunningRef = useRef(false);
  // 로딩 토스트 ID — 하나의 토스트를 업데이트하기 위해 사용
  const toastIdRef = useRef<string | number | null>(null);

  // 수집 트리거 Mutation
  const triggerMutation = useMutation({
    mutationFn: () => curationApi.collectRss(),
    onSuccess: () => {
      // 로딩 토스트 표시 (스피너 + 메시지) — 나중에 같은 토스트를 결과로 업데이트
      toastIdRef.current = toast.loading('RSS 수집 작업이 시작되었습니다...');
      hasSeenRunningRef.current = true;
      // 상태 폴링 시작을 위해 즉시 refetch
      queryClient.invalidateQueries({ queryKey: rssCollectionKeys.status() });
    },
    onError: (error) => {
      // 409 Conflict — 이미 수집 중
      const axiosError = error as { response?: { status?: number } };
      if (axiosError.response?.status === 409) {
        toast.warning('이미 RSS 수집이 진행 중입니다.');
      } else {
        toast.error('RSS 수집 요청에 실패했습니다.');
      }
    },
  });

  // 상태 폴링 Query
  const statusQuery = useRssCollectionStatus(true);

  // RUNNING 상태 감지
  const currentStatus = statusQuery.data?.data?.status;
  useEffect(() => {
    if (currentStatus === 'RUNNING') {
      hasSeenRunningRef.current = true;
    }
  }, [currentStatus]);

  // 상태 변경 감지 — 완료/실패 시 같은 토스트를 업데이트
  const handleStatusChange = useCallback(() => {
    const job = statusQuery.data?.data;
    if (!job) return;

    // RUNNING을 거치지 않았으면 토스트 표시 안 함 (페이지 초기 로드 시 이전 결과)
    if (!hasSeenRunningRef.current) return;

    const completedAt = job.completedAt ?? null;

    // 이미 처리한 결과면 스킵
    if (completedAt && completedAt === handledCompletedAtRef.current) return;

    if (job.status === 'COMPLETED' && job.result) {
      handledCompletedAtRef.current = completedAt;
      const { totalCollected, totalSkipped, errors, sourcesProcessed, totalActiveSources } = job.result;
      const msg = `${sourcesProcessed}/${totalActiveSources}개 소스에서 ${totalCollected}건 수집, ${totalSkipped}건 중복 스킵`;
      const errorMsg = errors.length > 0 ? `, ${errors.length}건 오류` : '';

      // 기존 로딩 토스트를 성공으로 업데이트 (없으면 새 토스트)
      if (toastIdRef.current) {
        toast.success(`RSS 수집 완료: ${msg}${errorMsg}`, { id: toastIdRef.current });
        toastIdRef.current = null;
      } else {
        toast.success(`RSS 수집 완료: ${msg}${errorMsg}`);
      }
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
    }

    if (job.status === 'FAILED') {
      handledCompletedAtRef.current = completedAt;
      const errorMessage = `RSS 수집 실패: ${job.errorMessage || '알 수 없는 오류'}`;

      if (toastIdRef.current) {
        toast.error(errorMessage, { id: toastIdRef.current });
        toastIdRef.current = null;
      } else {
        toast.error(errorMessage);
      }
    }
  }, [statusQuery.data?.data?.status, statusQuery.data?.data?.completedAt]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    handleStatusChange();
  }, [handleStatusChange]);

  return {
    /** 수집 시작 */
    mutate: () => triggerMutation.mutate(),
    /** 수집 요청 중 */
    isPending: triggerMutation.isPending,
    /** 현재 Job 상태 */
    job: statusQuery.data?.data ?? null,
    /** 수집 진행 중 여부 */
    isCollecting: statusQuery.data?.data?.status === 'RUNNING',
  };
}
