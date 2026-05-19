'use client';

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { watchlistApi } from '../api/watchlistApi';
import { extractErrorMessage } from '@/shared/api/errorMessage';
import type {
  AddWatchlistRequest,
  UpdateWatchlistRequest,
} from '@/entities/user';

export const watchlistKeys = {
  all: ['watchlist'] as const,
  list: () => [...watchlistKeys.all, 'list'] as const,
};

export const useWatchlist = () =>
  useQuery({
    queryKey: watchlistKeys.list(),
    queryFn: () => watchlistApi.list(),
    staleTime: 1000 * 60,
  });

export const useAddToWatchlist = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (req: AddWatchlistRequest) => watchlistApi.add(req),
    onSuccess: (response) => {
      if (response.success) {
        toast.success('관심종목에 추가되었습니다');
        qc.invalidateQueries({ queryKey: watchlistKeys.list() });
      } else {
        toast.error(response.error?.message ?? '추가에 실패했습니다');
      }
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '추가에 실패했습니다'));
    },
  });
};

export const useUpdateWatchlist = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      stockCode,
      request,
    }: {
      stockCode: string;
      request: UpdateWatchlistRequest;
    }) => watchlistApi.update(stockCode, request),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: watchlistKeys.list() });
    },
    onError: () => {
      toast.error('수정에 실패했습니다');
    },
  });
};

export const useRemoveFromWatchlist = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (stockCode: string) => watchlistApi.remove(stockCode),
    onSuccess: () => {
      toast.success('관심종목에서 제거되었습니다');
      qc.invalidateQueries({ queryKey: watchlistKeys.list() });
    },
    onError: () => {
      toast.error('삭제에 실패했습니다');
    },
  });
};
