'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { channelApi } from '../api/channelApi';
import type {
  CreateChannelRequest,
  UpdateChannelRequest,
  UpdateLicensePolicyRequest,
} from '@/entities/channel';
import { toast } from 'sonner';

export const channelKeys = {
  all: ['channels'] as const,
  list: () => [...channelKeys.all, 'list'] as const,
  detail: (id: number) => [...channelKeys.all, 'detail', id] as const,
};

/** 전체 채널 목록 조회 */
export const useChannelList = () => {
  return useQuery({
    queryKey: channelKeys.list(),
    queryFn: () => channelApi.getAll(),
    staleTime: 1000 * 60 * 1,
  });
};

/** 채널 상세 조회 */
export const useChannelDetail = (id: number) => {
  return useQuery({
    queryKey: channelKeys.detail(id),
    queryFn: () => channelApi.getById(id),
    enabled: id > 0,
  });
};

/** 채널 등록 */
export const useCreateChannel = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateChannelRequest) => channelApi.create(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('채널이 등록되었습니다.');
    },
    onError: () => {
      toast.error('채널 등록에 실패했습니다.');
    },
  });
};

/** 채널 수정 */
export const useUpdateChannel = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateChannelRequest }) =>
      channelApi.update(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('채널 정보가 수정되었습니다.');
    },
    onError: () => {
      toast.error('채널 수정에 실패했습니다.');
    },
  });
};

/** 채널 활성화 */
export const useActivateChannel = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => channelApi.activate(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('채널이 활성화되었습니다.');
    },
    onError: () => {
      toast.error('채널 활성화에 실패했습니다.');
    },
  });
};

/** 채널 비활성화 */
export const useDeactivateChannel = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => channelApi.deactivate(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('채널이 비활성화되었습니다.');
    },
    onError: () => {
      toast.error('채널 비활성화에 실패했습니다.');
    },
  });
};

/** 채널 삭제 */
export const useDeleteChannel = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => channelApi.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('채널이 삭제되었습니다.');
    },
    onError: () => {
      toast.error('채널 삭제에 실패했습니다.');
    },
  });
};

/** 채널 저작권 라이선스 정책 변경 */
export const useUpdateLicensePolicy = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateLicensePolicyRequest }) =>
      channelApi.updateLicensePolicy(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('저작권 정책이 변경되었습니다.');
    },
    onError: () => {
      toast.error('정책 변경에 실패했습니다.');
    },
  });
};
