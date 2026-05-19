'use client';

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { decisionsApi } from '../api/decisionsApi';
import { extractErrorMessage } from '@/shared/api/errorMessage';
import type { RecordDecisionRequest } from '@/entities/user';

export const decisionKeys = {
  all: ['decisions'] as const,
  list: (limit: number) => [...decisionKeys.all, 'list', limit] as const,
  byStock: (stockCode: string) => [...decisionKeys.all, 'stock', stockCode] as const,
};

export const useDecisions = (limit: number = 50) =>
  useQuery({
    queryKey: decisionKeys.list(limit),
    queryFn: () => decisionsApi.list(limit),
    staleTime: 1000 * 60,
  });

export const useDecisionsByStock = (stockCode: string) =>
  useQuery({
    queryKey: decisionKeys.byStock(stockCode),
    queryFn: () => decisionsApi.listByStock(stockCode),
    enabled: !!stockCode,
    staleTime: 1000 * 60,
  });

export const useRecordDecision = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (request: RecordDecisionRequest) => decisionsApi.record(request),
    onSuccess: (response) => {
      if (response.success) {
        toast.success('의사결정이 기록되었습니다');
        qc.invalidateQueries({ queryKey: decisionKeys.all });
      } else {
        toast.error(response.error?.message ?? '기록에 실패했습니다');
      }
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '기록에 실패했습니다'));
    },
  });
};
