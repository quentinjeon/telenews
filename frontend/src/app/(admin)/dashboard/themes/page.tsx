'use client';

import { ThemeManager } from '@/features/themes/components/ThemeManager';
import { SourceThemeOverview } from '@/features/themes/components/SourceThemeOverview';
import { Separator } from '@/components/ui/separator';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Tag, LayoutList } from 'lucide-react';

export default function ThemesPage() {
  return (
    <div className="space-y-6">
      {/* 페이지 헤더 */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight">테마/카테고리 관리</h1>
        <p className="mt-1 text-muted-foreground">
          뉴스를 분류할 테마를 생성하고 소스에 할당하여 뉴스피드를 커스터마이징합니다.
        </p>
      </div>

      <Tabs defaultValue="themes">
        <TabsList>
          <TabsTrigger value="themes" className="gap-2">
            <Tag className="h-4 w-4" />
            테마 관리
          </TabsTrigger>
          <TabsTrigger value="mappings" className="gap-2">
            <LayoutList className="h-4 w-4" />
            소스-테마 매핑
          </TabsTrigger>
        </TabsList>

        <TabsContent value="themes" className="mt-4">
          <ThemeManager />
        </TabsContent>

        <TabsContent value="mappings" className="mt-4">
          <SourceThemeOverview />
        </TabsContent>
      </Tabs>
    </div>
  );
}
