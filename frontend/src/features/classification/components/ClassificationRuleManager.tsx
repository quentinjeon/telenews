'use client';

import { useState, useCallback } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import { Separator } from '@/components/ui/separator';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
import {
  Plus,
  Pencil,
  Trash2,
  Tags,
  Zap,
  Activity,
  BarChart3,
  Search,
  Globe,
  Sparkles,
  Loader2,
} from 'lucide-react';
import {
  useClassificationRules,
  useClassificationStats,
  useCreateClassificationRule,
  useUpdateClassificationRule,
  useDeleteClassificationRule,
  useToggleClassificationRule,
  useClassifyUnclassified,
  useReclassifyAll,
} from '../hooks/useClassification';
import { useThemeList } from '@/features/themes/hooks/useThemes';
import type {
  CategoryRule,
  RuleType,
  CreateRuleRequest,
  UpdateRuleRequest,
} from '@/entities/classification';
import { RULE_TYPE_LABELS, MATCH_FIELD_LABELS, MATCH_MODE_LABELS } from '@/entities/classification';
import { EmptyState } from '@/shared/components/common/EmptyState';

// ─── Main Component ──────────────────────────────────────────
export const ClassificationRuleManager = () => {
  const { data: rulesData, isLoading: rulesLoading } = useClassificationRules();
  const { data: statsData, isLoading: statsLoading } = useClassificationStats();
  const classifyMutation = useClassifyUnclassified();
  const reclassifyAllMutation = useReclassifyAll();
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [filterType, setFilterType] = useState<RuleType | 'ALL'>('ALL');

  const rules = rulesData?.data ?? [];
  const stats = statsData?.data;

  const filteredRules =
    filterType === 'ALL' ? rules : rules.filter((r) => r.ruleType === filterType);

  const handleClassifyAll = useCallback(() => {
    classifyMutation.mutate();
  }, [classifyMutation]);

  // handoff §4.2 followup-cls2 / CLS-004 — 전체 백필 (발행 포함)
  const handleReclassifyAll = useCallback(() => {
    const ok = window.confirm(
      '⚠️ 전체 기사를 분류 규칙으로 재분류합니다.\n발행된 기사의 카테고리/테마도 변경될 수 있으며, 대량 처리로 수분이 소요됩니다.\n진행하시겠습니까?',
    );
    if (ok) reclassifyAllMutation.mutate();
  }, [reclassifyAllMutation]);

  return (
    <div className="space-y-8">
      {/* 페이지 헤더 */}
      <div className="flex items-start justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">분류 규칙 관리</h1>
          <p className="mt-1 text-muted-foreground">
            뉴스 기사를 테마별로 자동 분류하는 규칙을 설정합니다.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            onClick={handleClassifyAll}
            disabled={classifyMutation.isPending || reclassifyAllMutation.isPending}
            title="DRAFT 상태 중 아직 분류되지 않은 기사만 분류"
          >
            {classifyMutation.isPending ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <Zap className="mr-2 h-4 w-4" />
            )}
            미분류 분류
          </Button>
          <Button
            variant="outline"
            onClick={handleReclassifyAll}
            disabled={classifyMutation.isPending || reclassifyAllMutation.isPending}
            title="발행 포함 전체 기사를 분류 규칙으로 재분류 (백필)"
          >
            {reclassifyAllMutation.isPending ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <Sparkles className="mr-2 h-4 w-4" />
            )}
            전체 재분류
          </Button>
          <Button onClick={() => setShowCreateForm(true)}>
            <Plus className="mr-2 h-4 w-4" />
            규칙 추가
          </Button>
        </div>
      </div>

      {/* 통계 카드 */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatsCard
          title="전체 규칙"
          value={stats?.totalRules}
          icon={<Tags className="h-5 w-5 text-blue-500" />}
          isLoading={statsLoading}
        />
        <StatsCard
          title="활성 규칙"
          value={stats?.activeRules}
          icon={<Activity className="h-5 w-5 text-green-500" />}
          isLoading={statsLoading}
        />
        <StatsCard
          title="분류된 기사"
          value={stats?.totalClassified}
          subtitle={stats?.totalMappings ? `테마 매핑 ${stats.totalMappings.toLocaleString()}건` : undefined}
          icon={<BarChart3 className="h-5 w-5 text-purple-500" />}
          isLoading={statsLoading}
        />
        <StatsCard
          title="미분류 기사"
          value={stats?.unclassifiedArticles}
          icon={<Search className="h-5 w-5 text-orange-500" />}
          isLoading={statsLoading}
        />
      </div>

      {/* 테마별 분류 현황 */}
      {stats && stats.byTheme.length > 0 && (
        <Card>
          <CardHeader className="pb-3">
            <CardTitle className="text-base">테마별 분류 현황</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {stats.byTheme.map((item) => (
                <div
                  key={item.themeId}
                  className="flex items-center justify-between rounded-lg border px-4 py-3"
                >
                  <div>
                    <p className="text-sm font-medium">{item.themeName}</p>
                    <p className="text-xs text-muted-foreground">{item.ruleCount}개 규칙</p>
                  </div>
                  <Badge variant="secondary" className="text-xs">
                    {item.classifiedCount}건
                  </Badge>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
      )}

      <Separator />

      {/* 규칙 생성 폼 */}
      {showCreateForm && (
        <CreateRuleForm onClose={() => setShowCreateForm(false)} />
      )}

      {/* 타입 필터 */}
      <div className="flex items-center gap-2">
        {(['ALL', 'KEYWORD', 'SOURCE_BASED', 'AI_PROMPT'] as const).map((type) => (
          <Button
            key={type}
            variant={filterType === type ? 'default' : 'outline'}
            size="sm"
            onClick={() => setFilterType(type)}
          >
            {type === 'ALL' ? '전체' : RULE_TYPE_LABELS[type]}
            {type !== 'ALL' && (
              <Badge variant="secondary" className="ml-1.5 text-[10px]">
                {rules.filter((r) => r.ruleType === type).length}
              </Badge>
            )}
          </Button>
        ))}
        <span className="ml-auto text-sm text-muted-foreground">
          총 {filteredRules.length}개 규칙
        </span>
      </div>

      {/* 규칙 목록 */}
      {rulesLoading ? (
        <RuleListSkeleton />
      ) : filteredRules.length === 0 ? (
        <EmptyState
          title="등록된 분류 규칙이 없습니다"
          description="규칙을 추가하여 뉴스 기사를 테마별로 자동 분류할 수 있습니다."
        />
      ) : (
        <div className="space-y-3">
          {filteredRules.map((rule) => (
            <RuleCard key={rule.id} rule={rule} />
          ))}
        </div>
      )}
    </div>
  );
};

// ─── Stats Card ──────────────────────────────────────────────
const StatsCard = ({
  title,
  value,
  subtitle,
  icon,
  isLoading,
}: {
  title: string;
  value?: number;
  subtitle?: string;
  icon: React.ReactNode;
  isLoading: boolean;
}) => (
  <Card>
    <CardContent className="pt-6">
      <div className="flex items-center justify-between">
        <div>
          <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
            {title}
          </p>
          {isLoading ? (
            <Skeleton className="mt-2 h-8 w-16" />
          ) : (
            <>
              <p className="mt-1 text-3xl font-bold">{value ?? 0}</p>
              {subtitle && (
                <p className="mt-0.5 text-[11px] text-muted-foreground">{subtitle}</p>
              )}
            </>
          )}
        </div>
        <div className="rounded-lg bg-muted p-2.5">{icon}</div>
      </div>
    </CardContent>
  </Card>
);

// ─── Rule Card ───────────────────────────────────────────────
const RuleCard = ({ rule }: { rule: CategoryRule }) => {
  const [confirmDelete, setConfirmDelete] = useState(false);
  const toggleMutation = useToggleClassificationRule();
  const deleteMutation = useDeleteClassificationRule();
  const { data: themesData } = useThemeList();
  const themes = themesData?.data ?? [];

  const themeName = themes.find((t) => t.id === rule.themeId)?.name ?? `테마 #${rule.themeId}`;

  const handleToggle = useCallback(() => {
    toggleMutation.mutate(rule.id);
  }, [toggleMutation, rule.id]);

  const handleDelete = useCallback(() => {
    deleteMutation.mutate(rule.id, {
      onSuccess: () => setConfirmDelete(false),
    });
  }, [deleteMutation, rule.id]);

  const ruleTypeIcon =
    rule.ruleType === 'KEYWORD' ? (
      <Search className="h-4 w-4 text-blue-500" />
    ) : rule.ruleType === 'SOURCE_BASED' ? (
      <Globe className="h-4 w-4 text-green-500" />
    ) : (
      <Sparkles className="h-4 w-4 text-purple-500" />
    );

  return (
    <Card className={`transition-all ${!rule.isActive ? 'opacity-60 bg-muted/30' : ''}`}>
      <CardContent className="pt-5 pb-4">
        <div className="flex items-start gap-4">
          {/* 아이콘 */}
          <div className="mt-0.5 rounded-lg bg-muted p-2">{ruleTypeIcon}</div>

          {/* 정보 */}
          <div className="flex-1 min-w-0">
            <div className="flex items-center gap-2 mb-1">
              <h3 className="text-sm font-semibold truncate">{rule.name}</h3>
              <Badge variant="outline" className="text-[10px] shrink-0">
                {RULE_TYPE_LABELS[rule.ruleType]}
              </Badge>
              <Badge variant="secondary" className="text-[10px] shrink-0">
                우선순위: {rule.priority}
              </Badge>
            </div>

            {rule.description && (
              <p className="text-xs text-muted-foreground mb-2 line-clamp-1">
                {rule.description}
              </p>
            )}

            <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
              <span className="inline-flex items-center gap-1">
                <Tags className="h-3 w-3" />
                {themeName}
              </span>
              <span>•</span>
              <span>매칭 {rule.matchCount}건</span>

              {/* 키워드 규칙 상세 */}
              {rule.ruleType === 'KEYWORD' && rule.config.keywords && (
                <>
                  <span>•</span>
                  <span className="truncate max-w-[300px]">
                    키워드: {rule.config.keywords.slice(0, 5).join(', ')}
                    {rule.config.keywords.length > 5 && ` 외 ${rule.config.keywords.length - 5}개`}
                  </span>
                </>
              )}

              {/* 소스 기반 규칙 상세 */}
              {rule.ruleType === 'SOURCE_BASED' && rule.config.sourceIds && (
                <>
                  <span>•</span>
                  <span>소스 {rule.config.sourceIds.length}개</span>
                </>
              )}
            </div>
          </div>

          {/* 액션 */}
          <div className="flex items-center gap-2 shrink-0">
            <Switch
              checked={rule.isActive}
              onCheckedChange={handleToggle}
              className="scale-75"
            />
            <EditRuleDialog rule={rule} />
            {confirmDelete ? (
              <div className="flex items-center gap-1">
                <Button
                  variant="destructive"
                  size="sm"
                  className="h-7 text-xs"
                  onClick={handleDelete}
                  disabled={deleteMutation.isPending}
                >
                  확인
                </Button>
                <Button
                  variant="ghost"
                  size="sm"
                  className="h-7 text-xs"
                  onClick={() => setConfirmDelete(false)}
                >
                  취소
                </Button>
              </div>
            ) : (
              <Button
                variant="ghost"
                size="icon"
                className="h-7 w-7"
                onClick={() => setConfirmDelete(true)}
                disabled={rule.isActive}
                title={rule.isActive ? '활성 상태에서는 삭제할 수 없습니다. 먼저 비활성화하세요.' : '규칙 삭제'}
              >
                <Trash2 className="h-3.5 w-3.5 text-destructive" />
              </Button>
            )}
          </div>
        </div>
      </CardContent>
    </Card>
  );
};

// ─── Create Rule Form ────────────────────────────────────────
const CreateRuleForm = ({ onClose }: { onClose: () => void }) => {
  const createMutation = useCreateClassificationRule();
  const { data: themesData } = useThemeList(true);
  const themes = themesData?.data ?? [];

  const [formData, setFormData] = useState<CreateRuleRequest>({
    name: '',
    ruleType: 'KEYWORD',
    themeId: themes[0]?.id ?? 0,
    priority: 100,
    isActive: true,
    keywords: [],
    matchField: 'TITLE_AND_CONTENT',
    matchMode: 'OR',
    caseSensitive: false,
  });

  const [keywordInput, setKeywordInput] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.name || !formData.themeId) return;
    await createMutation.mutateAsync(formData);
    onClose();
  };

  const handleAddKeywords = () => {
    if (!keywordInput.trim()) return;
    const newKeywords = keywordInput
      .split(',')
      .map((k) => k.trim())
      .filter((k) => k.length > 0);
    setFormData((prev) => ({
      ...prev,
      keywords: [...(prev.keywords ?? []), ...newKeywords],
    }));
    setKeywordInput('');
  };

  const handleRemoveKeyword = (index: number) => {
    setFormData((prev) => ({
      ...prev,
      keywords: (prev.keywords ?? []).filter((_, i) => i !== index),
    }));
  };

  return (
    <Card className="border-dashed border-primary/50">
      <CardHeader className="pb-3">
        <CardTitle className="text-base flex items-center gap-2">
          <Plus className="h-4 w-4" />
          새 분류 규칙 추가
        </CardTitle>
        <CardDescription>
          뉴스 기사를 특정 테마로 자동 분류하는 규칙을 정의합니다.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          {/* 기본 정보 */}
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label>규칙명 *</Label>
              <Input
                placeholder="예: 반도체 키워드 분류"
                value={formData.name}
                onChange={(e) => setFormData({ ...formData, name: e.target.value })}
              />
            </div>
            <div className="space-y-1.5">
              <Label>규칙 유형 *</Label>
              <select
                className="flex h-9 w-full rounded-md border border-input bg-transparent px-3 py-1 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                value={formData.ruleType}
                onChange={(e) =>
                  setFormData({ ...formData, ruleType: e.target.value as string })
                }
              >
                <option value="KEYWORD">키워드 매칭</option>
                <option value="SOURCE_BASED">소스 기반</option>
                <option value="AI_PROMPT">AI 프롬프트 (예정)</option>
              </select>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label>대상 테마 *</Label>
              <select
                className="flex h-9 w-full rounded-md border border-input bg-transparent px-3 py-1 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                value={formData.themeId}
                onChange={(e) =>
                  setFormData({ ...formData, themeId: Number(e.target.value) })
                }
              >
                {themes.map((theme) => (
                  <option key={theme.id} value={theme.id}>
                    {theme.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label>우선순위 (낮을수록 우선)</Label>
              <Input
                type="number"
                min={1}
                max={1000}
                value={formData.priority ?? 100}
                onChange={(e) =>
                  setFormData({ ...formData, priority: Number(e.target.value) })
                }
              />
            </div>
          </div>

          <div className="space-y-1.5">
            <Label>설명 (선택)</Label>
            <Textarea
              placeholder="이 규칙의 목적을 설명해주세요"
              value={formData.description ?? ''}
              onChange={(e) =>
                setFormData({ ...formData, description: e.target.value || undefined })
              }
              rows={2}
            />
          </div>

          {/* 키워드 설정 */}
          {formData.ruleType === 'KEYWORD' && (
            <div className="space-y-3 rounded-lg border p-4">
              <h4 className="text-sm font-medium flex items-center gap-2">
                <Search className="h-4 w-4" />
                키워드 설정
              </h4>

              <div className="grid gap-3 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <Label>매칭 대상</Label>
                  <select
                    className="flex h-9 w-full rounded-md border border-input bg-transparent px-3 py-1 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                    value={formData.matchField ?? 'TITLE_AND_CONTENT'}
                    onChange={(e) =>
                      setFormData({ ...formData, matchField: e.target.value })
                    }
                  >
                    <option value="TITLE_ONLY">제목만</option>
                    <option value="CONTENT_ONLY">본문만</option>
                    <option value="TITLE_AND_CONTENT">제목+본문</option>
                  </select>
                </div>
                <div className="space-y-1.5">
                  <Label>매칭 모드</Label>
                  <select
                    className="flex h-9 w-full rounded-md border border-input bg-transparent px-3 py-1 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                    value={formData.matchMode ?? 'OR'}
                    onChange={(e) =>
                      setFormData({ ...formData, matchMode: e.target.value })
                    }
                  >
                    <option value="OR">OR (하나라도 포함)</option>
                    <option value="AND">AND (모두 포함)</option>
                  </select>
                </div>
              </div>

              <div className="space-y-1.5">
                <Label>키워드 추가</Label>
                <div className="flex gap-2">
                  <Input
                    placeholder="키워드를 입력 후 Enter (쉼표로 여러 개 입력)"
                    value={keywordInput}
                    onChange={(e) => setKeywordInput(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') {
                        e.preventDefault();
                        handleAddKeywords();
                      }
                    }}
                  />
                  <Button type="button" variant="outline" size="sm" onClick={handleAddKeywords}>
                    추가
                  </Button>
                </div>
              </div>

              {(formData.keywords ?? []).length > 0 && (
                <div className="flex flex-wrap gap-1.5">
                  {(formData.keywords ?? []).map((keyword, index) => (
                    <Badge
                      key={index}
                      variant="secondary"
                      className="text-xs cursor-pointer hover:bg-destructive/20"
                      onClick={() => handleRemoveKeyword(index)}
                    >
                      {keyword} ×
                    </Badge>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* 소스 기반 설정 */}
          {formData.ruleType === 'SOURCE_BASED' && (
            <div className="space-y-3 rounded-lg border p-4">
              <h4 className="text-sm font-medium flex items-center gap-2">
                <Globe className="h-4 w-4" />
                소스 기반 설정
              </h4>
              <div className="space-y-1.5">
                <Label>소스 ID (쉼표로 구분)</Label>
                <Input
                  placeholder="예: 1,2,3"
                  value={(formData.sourceIds ?? []).join(',')}
                  onChange={(e) =>
                    setFormData({
                      ...formData,
                      sourceIds: e.target.value
                        .split(',')
                        .map((s) => s.trim())
                        .filter((s) => s.length > 0)
                        .map(Number)
                        .filter((n) => !isNaN(n)),
                    })
                  }
                />
              </div>
            </div>
          )}

          {/* AI 프롬프트 설정 */}
          {formData.ruleType === 'AI_PROMPT' && (
            <div className="space-y-3 rounded-lg border p-4">
              <h4 className="text-sm font-medium flex items-center gap-2">
                <Sparkles className="h-4 w-4" />
                AI 프롬프트 설정 (Phase 2)
              </h4>
              <div className="space-y-1.5">
                <Label>AI 프롬프트</Label>
                <Textarea
                  placeholder="AI에게 전달할 분류 프롬프트를 입력하세요"
                  rows={3}
                  value={formData.aiPrompt ?? ''}
                  onChange={(e) =>
                    setFormData({ ...formData, aiPrompt: e.target.value || undefined })
                  }
                />
              </div>
              <p className="text-xs text-muted-foreground">
                ※ AI 프롬프트 기반 분류는 Phase 2에서 구현됩니다.
              </p>
            </div>
          )}

          {/* 버튼 */}
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={onClose}>
              취소
            </Button>
            <Button
              type="submit"
              disabled={createMutation.isPending || !formData.name || !formData.themeId}
            >
              {createMutation.isPending ? (
                <>
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                  생성 중...
                </>
              ) : (
                '규칙 생성'
              )}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
};

// ─── Edit Rule Dialog ────────────────────────────────────────
const EditRuleDialog = ({ rule }: { rule: CategoryRule }) => {
  const [open, setOpen] = useState(false);
  const updateMutation = useUpdateClassificationRule();
  const { data: themesData } = useThemeList(true);
  const themes = themesData?.data ?? [];

  const [formData, setFormData] = useState<UpdateRuleRequest>({
    name: rule.name,
    description: rule.description,
    themeId: rule.themeId,
    priority: rule.priority,
    keywords: rule.config.keywords,
    matchField: rule.config.matchField,
    matchMode: rule.config.matchMode,
    caseSensitive: rule.config.caseSensitive,
    sourceIds: rule.config.sourceIds?.map(Number),
    aiPrompt: rule.config.aiPrompt,
  });

  const [keywordInput, setKeywordInput] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    await updateMutation.mutateAsync({ id: rule.id, data: formData });
    setOpen(false);
  };

  const handleAddKeywords = () => {
    if (!keywordInput.trim()) return;
    const newKeywords = keywordInput
      .split(',')
      .map((k) => k.trim())
      .filter((k) => k.length > 0);
    setFormData((prev) => ({
      ...prev,
      keywords: [...(prev.keywords ?? []), ...newKeywords],
    }));
    setKeywordInput('');
  };

  const handleRemoveKeyword = (index: number) => {
    setFormData((prev) => ({
      ...prev,
      keywords: (prev.keywords ?? []).filter((_, i) => i !== index),
    }));
  };

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger
        render={
          <Button variant="ghost" size="icon" className="h-7 w-7">
            <Pencil className="h-3.5 w-3.5" />
          </Button>
        }
      />
      <DialogContent className="sm:max-w-lg max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>분류 규칙 수정</DialogTitle>
          <DialogDescription>
            &quot;{rule.name}&quot; 규칙을 수정합니다.
          </DialogDescription>
        </DialogHeader>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-1.5">
            <Label>규칙명</Label>
            <Input
              value={formData.name ?? ''}
              onChange={(e) => setFormData({ ...formData, name: e.target.value })}
            />
          </div>

          <div className="space-y-1.5">
            <Label>설명</Label>
            <Textarea
              value={formData.description ?? ''}
              onChange={(e) =>
                setFormData({ ...formData, description: e.target.value || undefined })
              }
              rows={2}
            />
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label>대상 테마</Label>
              <select
                className="flex h-9 w-full rounded-md border border-input bg-transparent px-3 py-1 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                value={formData.themeId ?? rule.themeId}
                onChange={(e) => setFormData({ ...formData, themeId: Number(e.target.value) })}
              >
                {themes.map((theme) => (
                  <option key={theme.id} value={theme.id}>
                    {theme.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label>우선순위</Label>
              <Input
                type="number"
                min={1}
                max={1000}
                value={formData.priority ?? rule.priority}
                onChange={(e) => setFormData({ ...formData, priority: Number(e.target.value) })}
              />
            </div>
          </div>

          {/* 키워드 규칙 상세 */}
          {rule.ruleType === 'KEYWORD' && (
            <div className="space-y-3 rounded-lg border p-3">
              <h4 className="text-sm font-medium">키워드 설정</h4>
              <div className="grid gap-2 sm:grid-cols-2">
                <div className="space-y-1">
                  <Label className="text-xs">매칭 대상</Label>
                  <select
                    className="flex h-8 w-full rounded-md border border-input bg-transparent px-2 py-1 text-xs shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                    value={formData.matchField ?? 'TITLE_AND_CONTENT'}
                    onChange={(e) => setFormData({ ...formData, matchField: e.target.value })}
                  >
                    <option value="TITLE_ONLY">제목만</option>
                    <option value="CONTENT_ONLY">본문만</option>
                    <option value="TITLE_AND_CONTENT">제목+본문</option>
                  </select>
                </div>
                <div className="space-y-1">
                  <Label className="text-xs">매칭 모드</Label>
                  <select
                    className="flex h-8 w-full rounded-md border border-input bg-transparent px-2 py-1 text-xs shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                    value={formData.matchMode ?? 'OR'}
                    onChange={(e) => setFormData({ ...formData, matchMode: e.target.value })}
                  >
                    <option value="OR">OR (하나라도 포함)</option>
                    <option value="AND">AND (모두 포함)</option>
                  </select>
                </div>
              </div>

              <div className="flex gap-2">
                <Input
                  className="h-8 text-xs"
                  placeholder="키워드 추가 (쉼표로 구분)"
                  value={keywordInput}
                  onChange={(e) => setKeywordInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      handleAddKeywords();
                    }
                  }}
                />
                <Button type="button" variant="outline" size="sm" className="h-8" onClick={handleAddKeywords}>
                  추가
                </Button>
              </div>

              {(formData.keywords ?? []).length > 0 && (
                <div className="flex flex-wrap gap-1">
                  {(formData.keywords ?? []).map((keyword, index) => (
                    <Badge
                      key={index}
                      variant="secondary"
                      className="text-[10px] cursor-pointer hover:bg-destructive/20"
                      onClick={() => handleRemoveKeyword(index)}
                    >
                      {keyword} ×
                    </Badge>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* 소스 기반 규칙 상세 */}
          {rule.ruleType === 'SOURCE_BASED' && (
            <div className="space-y-2 rounded-lg border p-3">
              <h4 className="text-sm font-medium">소스 기반 설정</h4>
              <Input
                className="h-8 text-xs"
                placeholder="소스 ID (쉼표로 구분)"
                value={(formData.sourceIds ?? []).join(',')}
                onChange={(e) =>
                  setFormData({
                    ...formData,
                    sourceIds: e.target.value
                      .split(',')
                      .map((s) => s.trim())
                      .filter((s) => s.length > 0)
                      .map(Number)
                      .filter((n) => !isNaN(n)),
                  })
                }
              />
            </div>
          )}

          <DialogFooter>
            <Button variant="outline" type="button" onClick={() => setOpen(false)}>
              취소
            </Button>
            <Button type="submit" disabled={updateMutation.isPending}>
              {updateMutation.isPending ? '수정 중...' : '수정'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
};

// ─── Skeleton ────────────────────────────────────────────────
const RuleListSkeleton = () => (
  <div className="space-y-3">
    {Array.from({ length: 4 }).map((_, i) => (
      <Card key={i}>
        <CardContent className="pt-5 pb-4">
          <div className="flex items-start gap-4">
            <Skeleton className="h-10 w-10 rounded-lg" />
            <div className="flex-1 space-y-2">
              <Skeleton className="h-4 w-48" />
              <Skeleton className="h-3 w-full" />
              <Skeleton className="h-3 w-2/3" />
            </div>
            <div className="flex gap-2">
              <Skeleton className="h-5 w-10" />
              <Skeleton className="h-7 w-7" />
              <Skeleton className="h-7 w-7" />
            </div>
          </div>
        </CardContent>
      </Card>
    ))}
  </div>
);
