import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { classificationApi } from '../api/classificationApi';
import { toast } from 'sonner';
import type { CreateRuleRequest, UpdateRuleRequest } from '@/entities/classification';

/** 분류 규칙 Query Keys */
export const classificationKeys = {
  all: ['classification'] as const,
  rules: () => [...classificationKeys.all, 'rules'] as const,
  rulesList: () => [...classificationKeys.rules(), 'list'] as const,
  ruleDetail: (id: number) => [...classificationKeys.rules(), 'detail', id] as const,
  rulesByTheme: (themeId: number) => [...classificationKeys.rules(), 'theme', themeId] as const,
  stats: () => [...classificationKeys.all, 'stats'] as const,
};

// ===== 규칙 조회 =====

/** 전체 규칙 목록 */
export const useClassificationRules = () =>
  useQuery({
    queryKey: classificationKeys.rulesList(),
    queryFn: classificationApi.getAllRules,
    staleTime: 1000 * 60, // 1분
  });

/** 규칙 상세 */
export const useClassificationRuleDetail = (id: number) =>
  useQuery({
    queryKey: classificationKeys.ruleDetail(id),
    queryFn: () => classificationApi.getRuleById(id),
    enabled: id > 0,
  });

/** 테마별 규칙 목록 */
export const useClassificationRulesByTheme = (themeId: number) =>
  useQuery({
    queryKey: classificationKeys.rulesByTheme(themeId),
    queryFn: () => classificationApi.getRulesByTheme(themeId),
    enabled: themeId > 0,
  });

/** 분류 통계 */
export const useClassificationStats = () =>
  useQuery({
    queryKey: classificationKeys.stats(),
    queryFn: classificationApi.getStats,
    staleTime: 1000 * 30, // 30초
  });

// ===== 규칙 변경 =====

/** 규칙 생성 */
export const useCreateClassificationRule = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateRuleRequest) => classificationApi.createRule(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: classificationKeys.rules() });
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
      toast.success('분류 규칙이 생성되었습니다');
    },
    onError: () => toast.error('분류 규칙 생성에 실패했습니다'),
  });
};

/** 규칙 수정 */
export const useUpdateClassificationRule = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateRuleRequest }) =>
      classificationApi.updateRule(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: classificationKeys.rules() });
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
      toast.success('분류 규칙이 수정되었습니다');
    },
    onError: () => toast.error('분류 규칙 수정에 실패했습니다'),
  });
};

/** 규칙 삭제 */
export const useDeleteClassificationRule = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => classificationApi.deleteRule(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: classificationKeys.rules() });
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
      toast.success('분류 규칙이 삭제되었습니다');
    },
    onError: () => toast.error('분류 규칙 삭제에 실패했습니다'),
  });
};

/** 규칙 활성/비활성 토글 */
export const useToggleClassificationRule = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => classificationApi.toggleRule(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: classificationKeys.rules() });
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
      toast.success('규칙 상태가 변경되었습니다');
    },
    onError: () => toast.error('규칙 상태 변경에 실패했습니다'),
  });
};

// ===== 분류 실행 =====

/** 미분류 기사 일괄 분류 */
export const useClassifyUnclassified = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: classificationApi.classifyUnclassified,
    onSuccess: (response) => {
      const result = response.data;
      if (result) {
        toast.success(
          `분류 완료: ${result.classified}건 분류, ${result.unclassified}건 미분류 (총 ${result.totalProcessed}건)`,
        );
      } else {
        toast.success('일괄 분류가 완료되었습니다');
      }
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
      queryClient.invalidateQueries({ queryKey: ['curation'] });
    },
    onError: () => toast.error('일괄 분류에 실패했습니다'),
  });
};

/**
 * 전체 기사 재분류 (백필) — 발행 포함 모든 상태 대상
 * handoff §4.2 followup-cls2 / CLS-004
 */
export const useReclassifyAll = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: classificationApi.reclassifyAll,
    onSuccess: (response) => {
      const result = response.data;
      if (result) {
        toast.success(
          `전체 재분류 완료: ${result.classified}건 분류, ${result.unclassified}건 미분류 (총 ${result.totalProcessed}건)`,
        );
      } else {
        toast.success('전체 재분류가 완료되었습니다');
      }
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
      queryClient.invalidateQueries({ queryKey: ['curation'] });
      queryClient.invalidateQueries({ queryKey: ['articles'] });
    },
    onError: () => toast.error('전체 재분류에 실패했습니다'),
  });
};

/** 단일 기사 분류 */
export const useClassifyArticle = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (articleId: number) => classificationApi.classifyArticle(articleId),
    onSuccess: (response) => {
      const themes = response.data;
      if (themes && themes.length > 0) {
        toast.success(`${themes.length}개 테마로 분류되었습니다`);
      } else {
        toast.info('매칭되는 규칙이 없습니다');
      }
      queryClient.invalidateQueries({ queryKey: classificationKeys.stats() });
    },
    onError: () => toast.error('기사 분류에 실패했습니다'),
  });
};
