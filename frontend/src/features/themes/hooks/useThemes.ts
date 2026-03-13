import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { themeApi, rssApi } from '../api/themeApi';
import { toast } from 'sonner';

/** 테마 Query Keys */
export const themeKeys = {
  all: ['themes'] as const,
  lists: () => [...themeKeys.all, 'list'] as const,
  list: (activeOnly: boolean) => [...themeKeys.lists(), { activeOnly }] as const,
  details: () => [...themeKeys.all, 'detail'] as const,
  detail: (id: number) => [...themeKeys.details(), id] as const,
  bySource: (sourceId: number) => [...themeKeys.all, 'source', sourceId] as const,
};

/** 전체 테마 목록 */
export const useThemeList = (activeOnly = false) =>
  useQuery({
    queryKey: themeKeys.list(activeOnly),
    queryFn: () => themeApi.getAll(activeOnly),
  });

/** 테마 상세 */
export const useThemeDetail = (id: number) =>
  useQuery({
    queryKey: themeKeys.detail(id),
    queryFn: () => themeApi.getById(id),
    enabled: id > 0,
  });

/** 소스별 테마 */
export const useThemesBySource = (sourceId: number) =>
  useQuery({
    queryKey: themeKeys.bySource(sourceId),
    queryFn: () => themeApi.getBySourceId(sourceId),
    enabled: sourceId > 0,
  });

/** 테마 생성 */
export const useCreateTheme = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: themeApi.create,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: themeKeys.lists() });
      toast.success('테마가 생성되었습니다');
    },
    onError: () => toast.error('테마 생성에 실패했습니다'),
  });
};

/** 테마 수정 */
export const useUpdateTheme = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: Parameters<typeof themeApi.update>[1] }) =>
      themeApi.update(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: themeKeys.lists() });
      toast.success('테마가 수정되었습니다');
    },
    onError: () => toast.error('테마 수정에 실패했습니다'),
  });
};

/** 테마 활성/비활성 토글 */
export const useToggleTheme = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: themeApi.toggle,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: themeKeys.lists() });
      toast.success('테마 상태가 변경되었습니다');
    },
    onError: () => toast.error('상태 변경에 실패했습니다'),
  });
};

/** 테마 삭제 */
export const useDeleteTheme = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: themeApi.delete,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: themeKeys.lists() });
      toast.success('테마가 삭제되었습니다');
    },
    onError: () => toast.error('테마 삭제에 실패했습니다'),
  });
};

/** 소스에 테마 할당 */
export const useAssignThemesToSource = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ sourceId, data }: { sourceId: number; data: Parameters<typeof themeApi.assignToSource>[1] }) =>
      themeApi.assignToSource(sourceId, data),
    onSuccess: (_, { sourceId }) => {
      queryClient.invalidateQueries({ queryKey: themeKeys.bySource(sourceId) });
      queryClient.invalidateQueries({ queryKey: themeKeys.lists() });
      toast.success('테마가 할당되었습니다');
    },
    onError: () => toast.error('테마 할당에 실패했습니다'),
  });
};

/** RSS URL 검증 */
export const useValidateRss = () =>
  useMutation({
    mutationFn: rssApi.validate,
    onError: () => toast.error('RSS URL 검증에 실패했습니다'),
  });
