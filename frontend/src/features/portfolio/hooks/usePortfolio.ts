'use client';

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { portfolioApi } from '../api/portfolioApi';
import { extractErrorMessage } from '@/shared/api/errorMessage';
import type { AddPositionRequest, ReducePositionRequest } from '@/entities/user';

export const portfolioKeys = {
  all: ['portfolio'] as const,
  list: () => [...portfolioKeys.all, 'list'] as const,
};

export const usePortfolio = () =>
  useQuery({
    queryKey: portfolioKeys.list(),
    queryFn: () => portfolioApi.list(),
    staleTime: 1000 * 60,
  });

export const useAddPosition = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (req: AddPositionRequest) => portfolioApi.addPosition(req),
    onSuccess: (response) => {
      if (response.success) {
        toast.success('매수 기록이 추가되었습니다');
        qc.invalidateQueries({ queryKey: portfolioKeys.list() });
      } else {
        toast.error(response.error?.message ?? '추가에 실패했습니다');
      }
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '추가에 실패했습니다'));
    },
  });
};

export const useReducePosition = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      stockCode,
      request,
    }: {
      stockCode: string;
      request: ReducePositionRequest;
    }) => portfolioApi.reducePosition(stockCode, request),
    onSuccess: () => {
      toast.success('매도 기록이 반영되었습니다');
      qc.invalidateQueries({ queryKey: portfolioKeys.list() });
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '매도에 실패했습니다'));
    },
  });
};

export const useRemovePortfolio = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (stockCode: string) => portfolioApi.remove(stockCode),
    onSuccess: () => {
      toast.success('포트폴리오에서 제거되었습니다');
      qc.invalidateQueries({ queryKey: portfolioKeys.list() });
    },
    onError: () => {
      toast.error('삭제에 실패했습니다');
    },
  });
};
