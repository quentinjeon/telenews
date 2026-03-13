'use client';

import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useArticleFilterStore } from '../stores/articleFilterStore';
import { ALL_CATEGORIES, CATEGORY_MAP, type ArticleCategory } from '@/entities/article';
import { ScrollArea, ScrollBar } from '@/components/ui/scroll-area';

export const ArticleCategoryTabs = () => {
  const { category, setCategory } = useArticleFilterStore();

  return (
    <ScrollArea className="w-full whitespace-nowrap">
      <Tabs
        value={category ?? 'ALL'}
        onValueChange={(val) => setCategory(val === 'ALL' ? null : (val as ArticleCategory))}
      >
        <TabsList className="inline-flex h-9 gap-1 bg-transparent p-0">
          <TabsTrigger
            value="ALL"
            className="rounded-full border px-4 py-1.5 text-xs data-[state=active]:bg-primary data-[state=active]:text-primary-foreground data-[state=active]:border-primary"
          >
            전체
          </TabsTrigger>
          {ALL_CATEGORIES.map((cat) => {
            const info = CATEGORY_MAP[cat];
            return (
              <TabsTrigger
                key={cat}
                value={cat}
                className="rounded-full border px-4 py-1.5 text-xs data-[state=active]:bg-primary data-[state=active]:text-primary-foreground data-[state=active]:border-primary"
              >
                {info.emoji} {info.label}
              </TabsTrigger>
            );
          })}
        </TabsList>
      </Tabs>
      <ScrollBar orientation="horizontal" />
    </ScrollArea>
  );
};
