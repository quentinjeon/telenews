'use client';

import { useEffect, useState } from 'react';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Checkbox } from '@/components/ui/checkbox';
import { Skeleton } from '@/components/ui/skeleton';
import { Label } from '@/components/ui/label';
import { Tag, Plus } from 'lucide-react';
import {
  useThemeList,
  useThemesBySource,
  useAssignThemesToSource,
} from '@/features/themes/hooks/useThemes';

interface ThemeAssignDialogProps {
  sourceId: number;
  sourceName: string;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export const ThemeAssignDialog = ({
  sourceId,
  sourceName,
  open,
  onOpenChange,
}: ThemeAssignDialogProps) => {
  const { data: allThemesData, isLoading: themesLoading } = useThemeList();
  const { data: assignedThemesData, isLoading: assignedLoading } = useThemesBySource(sourceId);
  const assignMutation = useAssignThemesToSource();

  const allThemes = allThemesData?.data ?? [];
  const assignedThemes = assignedThemesData?.data ?? [];
  const assignedThemeIds = new Set(assignedThemes.map((t) => t.id));

  const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set());

  // 현재 할당된 테마로 초기화
  useEffect(() => {
    if (assignedThemes.length > 0) {
      setSelectedIds(new Set(assignedThemes.map((t) => t.id)));
    }
  }, [assignedThemes]);

  const handleToggle = (themeId: number) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(themeId)) {
        next.delete(themeId);
      } else {
        next.add(themeId);
      }
      return next;
    });
  };

  const handleSave = async () => {
    await assignMutation.mutateAsync({
      sourceId,
      data: { themeIds: Array.from(selectedIds) },
    });
    onOpenChange(false);
  };

  const isLoading = themesLoading || assignedLoading;
  const hasChanges =
    selectedIds.size !== assignedThemeIds.size ||
    Array.from(selectedIds).some((id) => !assignedThemeIds.has(id));

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <Tag className="h-5 w-5" />
            테마 할당
          </DialogTitle>
          <DialogDescription>
            <strong>{sourceName}</strong>에 테마를 할당하세요. 뉴스 분류에 활용됩니다.
          </DialogDescription>
        </DialogHeader>

        <div className="max-h-[50vh] overflow-y-auto space-y-2 py-2">
          {isLoading ? (
            <div className="space-y-3">
              {Array.from({ length: 5 }).map((_, i) => (
                <div key={i} className="flex items-center gap-3">
                  <Skeleton className="h-4 w-4" />
                  <Skeleton className="h-4 flex-1" />
                </div>
              ))}
            </div>
          ) : allThemes.length === 0 ? (
            <div className="text-center py-8 space-y-2">
              <p className="text-sm text-muted-foreground">등록된 테마가 없습니다.</p>
              <p className="text-xs text-muted-foreground">
                테마 관리 페이지에서 먼저 테마를 생성하세요.
              </p>
            </div>
          ) : (
            allThemes
              .filter((theme) => theme.isActive)
              .map((theme) => (
                <label
                  key={theme.id}
                  className="flex items-center gap-3 rounded-lg border p-3 cursor-pointer hover:bg-muted/50 transition-colors"
                >
                  <Checkbox
                    checked={selectedIds.has(theme.id)}
                    onCheckedChange={() => handleToggle(theme.id)}
                  />
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-medium">{theme.name}</span>
                      {assignedThemeIds.has(theme.id) && (
                        <Badge variant="secondary" className="text-[10px]">
                          할당됨
                        </Badge>
                      )}
                    </div>
                    {theme.description && (
                      <p className="text-xs text-muted-foreground line-clamp-1 mt-0.5">
                        {theme.description}
                      </p>
                    )}
                  </div>
                </label>
              ))
          )}
        </div>

        <div className="flex items-center justify-between text-xs text-muted-foreground">
          <span>
            {selectedIds.size}개 선택됨
            {hasChanges && <span className="ml-1 text-blue-600">(변경됨)</span>}
          </span>
        </div>

        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            취소
          </Button>
          <Button
            onClick={handleSave}
            disabled={!hasChanges || assignMutation.isPending}
          >
            {assignMutation.isPending ? '저장 중...' : '저장'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
};
