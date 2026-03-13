'use client';

import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
// Note: base-ui Dialog uses 'render' prop instead of 'asChild'
import {
  Plus,
  Pencil,
  Trash2,
  Tag,
} from 'lucide-react';
import {
  useThemeList,
  useCreateTheme,
  useUpdateTheme,
  useDeleteTheme,
} from '../hooks/useThemes';
import type { Theme } from '@/entities/theme';
import { EmptyState } from '@/shared/components/common/EmptyState';

// ─── Create Theme Form Schema ────────────────────────────────
const themeSchema = z.object({
  name: z.string().min(1, '테마명을 입력해주세요').max(100, '100자 이하로 입력'),
  description: z.string().max(500).optional(),
});

type ThemeFormData = z.infer<typeof themeSchema>;

// ─── Main Component ──────────────────────────────────────────
export const ThemeManager = () => {
  const { data, isLoading } = useThemeList();
  const themes = data?.data ?? [];
  const [showCreateForm, setShowCreateForm] = useState(false);

  return (
    <div className="space-y-6">
      {/* 테마 생성 영역 */}
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-lg font-semibold">테마 목록</h2>
          <p className="text-sm text-muted-foreground">
            총 {themes.length}개 테마 • 활성 {themes.filter((t) => t.isActive).length}개
          </p>
        </div>
        <Button onClick={() => setShowCreateForm(!showCreateForm)}>
          <Plus className="mr-2 h-4 w-4" />
          새 테마 추가
        </Button>
      </div>

      {showCreateForm && (
        <CreateThemeForm onClose={() => setShowCreateForm(false)} />
      )}

      {/* 테마 목록 */}
      {isLoading ? (
        <ThemeListSkeleton />
      ) : themes.length === 0 ? (
        <EmptyState
          title="등록된 테마가 없습니다"
          description="뉴스를 분류할 테마를 생성해주세요. (예: 경제, IT/기술, 정치, 부동산)"
        />
      ) : (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {themes.map((theme) => (
            <ThemeCard key={theme.id} theme={theme} />
          ))}
        </div>
      )}
    </div>
  );
};

// ─── Create Theme Form ───────────────────────────────────────
const CreateThemeForm = ({ onClose }: { onClose: () => void }) => {
  const createMutation = useCreateTheme();
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ThemeFormData>({
    resolver: zodResolver(themeSchema),
  });

  const onSubmit = async (data: ThemeFormData) => {
    await createMutation.mutateAsync({
      name: data.name,
      description: data.description || undefined,
    });
    reset();
    onClose();
  };

  return (
    <Card className="border-dashed">
      <CardHeader className="pb-3">
        <CardTitle className="text-base flex items-center gap-2">
          <Tag className="h-4 w-4" />
          새 테마 추가
        </CardTitle>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label htmlFor="theme-name">테마명 *</Label>
              <Input
                id="theme-name"
                placeholder="예: 경제, IT/기술, 부동산"
                {...register('name')}
              />
              {errors.name && (
                <p className="text-xs text-destructive">{errors.name.message}</p>
              )}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="theme-desc">설명 (선택)</Label>
              <Input
                id="theme-desc"
                placeholder="테마에 대한 간단한 설명"
                {...register('description')}
              />
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" size="sm" onClick={onClose}>
              취소
            </Button>
            <Button type="submit" size="sm" disabled={createMutation.isPending}>
              {createMutation.isPending ? '추가 중...' : '추가'}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
};

// ─── Theme Card ──────────────────────────────────────────────
const ThemeCard = ({ theme }: { theme: Theme }) => {
  const [editing, setEditing] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const updateMutation = useUpdateTheme();
  const deleteMutation = useDeleteTheme();

  const handleToggleActive = async () => {
    await updateMutation.mutateAsync({
      id: theme.id,
      data: { isActive: !theme.isActive },
    });
  };

  const handleDelete = async () => {
    await deleteMutation.mutateAsync(theme.id);
    setConfirmDelete(false);
  };

  return (
    <Card
      className={`relative transition-all ${
        !theme.isActive ? 'opacity-60 bg-muted/30' : ''
      }`}
    >
      <CardHeader className="pb-2">
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-2">
            <Tag className="h-4 w-4 text-violet-500" />
            <CardTitle className="text-sm">{theme.name}</CardTitle>
          </div>
          <div className="flex items-center gap-1">
            <Switch
              checked={theme.isActive}
              onCheckedChange={handleToggleActive}
              className="scale-75"
            />
          </div>
        </div>
        {theme.description && (
          <CardDescription className="text-xs line-clamp-2">
            {theme.description}
          </CardDescription>
        )}
      </CardHeader>
      <CardContent className="pt-0">
        <div className="flex items-center justify-between">
          <Badge variant={theme.isActive ? 'default' : 'secondary'} className="text-[10px]">
            {theme.isActive ? '활성' : '비활성'}
          </Badge>
          <div className="flex items-center gap-1">
            <EditThemeDialog theme={theme} />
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
              >
                <Trash2 className="h-3 w-3 text-destructive" />
              </Button>
            )}
          </div>
        </div>
      </CardContent>
    </Card>
  );
};

// ─── Edit Theme Dialog ───────────────────────────────────────
const EditThemeDialog = ({ theme }: { theme: Theme }) => {
  const [open, setOpen] = useState(false);
  const updateMutation = useUpdateTheme();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ThemeFormData>({
    resolver: zodResolver(themeSchema),
    defaultValues: {
      name: theme.name,
      description: theme.description || '',
    },
  });

  const onSubmit = async (data: ThemeFormData) => {
    await updateMutation.mutateAsync({
      id: theme.id,
      data: {
        name: data.name,
        description: data.description || undefined,
      },
    });
    setOpen(false);
  };

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger
        render={
          <Button variant="ghost" size="icon" className="h-7 w-7">
            <Pencil className="h-3 w-3" />
          </Button>
        }
      />
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>테마 수정</DialogTitle>
          <DialogDescription>테마 이름과 설명을 수정합니다.</DialogDescription>
        </DialogHeader>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="space-y-2">
            <Label htmlFor="edit-name">테마명 *</Label>
            <Input id="edit-name" {...register('name')} />
            {errors.name && (
              <p className="text-xs text-destructive">{errors.name.message}</p>
            )}
          </div>
          <div className="space-y-2">
            <Label htmlFor="edit-desc">설명 (선택)</Label>
            <Textarea id="edit-desc" rows={3} {...register('description')} />
          </div>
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
const ThemeListSkeleton = () => (
  <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
    {Array.from({ length: 6 }).map((_, i) => (
      <Card key={i}>
        <CardHeader className="pb-2">
          <div className="flex items-center gap-2">
            <Skeleton className="h-4 w-4" />
            <Skeleton className="h-4 w-24" />
          </div>
          <Skeleton className="h-3 w-full mt-1" />
        </CardHeader>
        <CardContent className="pt-0">
          <div className="flex items-center justify-between">
            <Skeleton className="h-5 w-12" />
            <div className="flex gap-1">
              <Skeleton className="h-7 w-7" />
              <Skeleton className="h-7 w-7" />
            </div>
          </div>
        </CardContent>
      </Card>
    ))}
  </div>
);
