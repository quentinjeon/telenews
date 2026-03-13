'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { curationApi } from '../api/curationApi';
import type { ReviewRequest, RejectRequest, HoldRequest, EditArticleRequest, EditorNoteRequest, CollectionResult } from '../api/curationApi';
import { toast } from 'sonner';

/**
 * 큐레이션 Query Key 팩토리
 */
export const curationKeys = {
  all: ['curation'] as const,
  queue: (page: number, size: number) => ['curation', 'queue', { page, size }] as const,
  byStatus: (status: string, page: number, size: number) =>
    ['curation', 'by-status', status, { page, size }] as const,
  stats: () => ['curation', 'stats'] as const,
};

/**
 * 큐레이션 대기 아티클 목록
 */
export function useCurationQueue(page = 0, size = 20) {
  return useQuery({
    queryKey: curationKeys.queue(page, size),
    queryFn: () => curationApi.getCurationQueue(page, size),
    staleTime: 30 * 1000, // 30초
  });
}

/**
 * 상태별 아티클 목록
 */
export function useCurationByStatus(status: string, page = 0, size = 20) {
  return useQuery({
    queryKey: curationKeys.byStatus(status, page, size),
    queryFn: () => curationApi.getByStatus(status, page, size),
    enabled: !!status,
    staleTime: 30 * 1000,
  });
}

/**
 * 큐레이션 통계
 */
export function useCurationStats() {
  return useQuery({
    queryKey: curationKeys.stats(),
    queryFn: () => curationApi.getCurationStats(),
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
    onError: () => {
      toast.error('검토 시작에 실패했습니다.');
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
    onError: () => {
      toast.error('발행에 실패했습니다.');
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
    onSuccess: (_, articleIds) => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      toast.success(`${articleIds.length}개 아티클이 발행되었습니다!`);
    },
    onError: () => {
      toast.error('일괄 발행에 실패했습니다.');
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
    onError: () => {
      toast.error('반려에 실패했습니다.');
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
    onError: () => {
      toast.error('보류에 실패했습니다.');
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
    onError: () => {
      toast.error('수정에 실패했습니다.');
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
    onError: () => {
      toast.error('노트 수정에 실패했습니다.');
    },
  });
}

/**
 * RSS 뉴스 수동 수집 Mutation
 */
export function useCollectRss() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => curationApi.collectRss(),
    onSuccess: (result) => {
      queryClient.invalidateQueries({ queryKey: curationKeys.all });
      const data = result.data;
      if (data) {
        const msg = `${data.totalCollected}건 수집, ${data.totalSkipped}건 중복 스킵`;
        const errorMsg = data.errors.length > 0 ? `, ${data.errors.length}건 오류` : '';
        toast.success(`RSS 수집 완료: ${msg}${errorMsg}`);
      } else {
        toast.success('RSS 수집이 완료되었습니다.');
      }
    },
    onError: () => {
      toast.error('RSS 수집에 실패했습니다.');
    },
  });
}
