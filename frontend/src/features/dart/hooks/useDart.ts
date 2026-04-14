'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { dartApi } from '../api/dartApi';
import type { AutoPublishSettings, DartCollectRequest } from '../api/dartApi';
import { toast } from 'sonner';

export const dartKeys = {
  all: ['dart'] as const,
  status: () => [...dartKeys.all, 'status'] as const,
  collectionStatus: () => [...dartKeys.all, 'collection-status'] as const,
  autoPublish: () => [...dartKeys.all, 'auto-publish'] as const,
};

/**
 * DART 수집기 전체 상태 조회
 */
export const useDartStatus = () => {
  return useQuery({
    queryKey: dartKeys.status(),
    queryFn: dartApi.getCollectorStatus,
    staleTime: 1000 * 30, // 30초
    refetchInterval: 1000 * 30,
  });
};

/**
 * DART 수집 작업 상태 조회 (폴링)
 */
export const useDartCollectionStatus = (enabled: boolean = true) => {
  return useQuery({
    queryKey: dartKeys.collectionStatus(),
    queryFn: dartApi.getCollectionStatus,
    enabled,
    refetchInterval: (query) => {
      const data = query.state.data?.data;
      // RUNNING 상태면 3초 간격으로 폴링
      if (data?.status === 'RUNNING') return 3000;
      return false;
    },
    staleTime: 1000 * 5,
  });
};

/**
 * DART 수집 트리거 뮤테이션
 */
export const useTriggerDartCollection = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request?: DartCollectRequest) => dartApi.triggerCollection(request),
    onSuccess: () => {
      toast.success('DART 공시 수집을 시작합니다...');
      queryClient.invalidateQueries({ queryKey: dartKeys.collectionStatus() });
      queryClient.invalidateQueries({ queryKey: dartKeys.status() });
    },
    onError: (error: unknown) => {
      const axiosError = error as { response?: { status?: number; data?: { message?: string } } };
      if (axiosError?.response?.status === 409) {
        toast.warning('이미 DART 수집이 진행 중입니다.');
      } else if (axiosError?.response?.status === 503) {
        toast.error('DART API Key가 설정되지 않았습니다.');
      } else {
        toast.error('DART 수집 트리거 실패');
      }
    },
  });
};

/**
 * DART 자동 발행 설정 조회
 */
export const useDartAutoPublishSettings = () => {
  return useQuery({
    queryKey: dartKeys.autoPublish(),
    queryFn: dartApi.getAutoPublishSettings,
    staleTime: 1000 * 60, // 1분
  });
};

/**
 * DART 자동 발행 설정 변경 뮤테이션
 */
export const useUpdateDartAutoPublish = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (settings: AutoPublishSettings) => dartApi.updateAutoPublishSettings(settings),
    onSuccess: () => {
      toast.success('자동 발행 설정이 변경되었습니다.');
      queryClient.invalidateQueries({ queryKey: dartKeys.autoPublish() });
      queryClient.invalidateQueries({ queryKey: dartKeys.status() });
    },
    onError: () => {
      toast.error('설정 변경에 실패했습니다.');
    },
  });
};
