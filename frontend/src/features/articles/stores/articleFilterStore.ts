import { create } from 'zustand';
import { devtools } from 'zustand/middleware';
import type { ArticleCategory } from '@/entities/article';

interface ArticleFilterState {
  category: ArticleCategory | null;
  keyword: string;
  setCategory: (category: ArticleCategory | null) => void;
  setKeyword: (keyword: string) => void;
  reset: () => void;
}

export const useArticleFilterStore = create<ArticleFilterState>()(
  devtools(
    (set) => ({
      category: null,
      keyword: '',
      setCategory: (category) => set({ category }),
      setKeyword: (keyword) => set({ keyword }),
      reset: () => set({ category: null, keyword: '' }),
    }),
    { name: 'article-filter' },
  ),
);
