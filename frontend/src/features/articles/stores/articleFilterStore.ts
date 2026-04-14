import { create } from 'zustand';
import { devtools } from 'zustand/middleware';
import type { ArticleCategory, ContentType } from '@/entities/article';

interface ArticleFilterState {
  category: ArticleCategory | null;
  contentType: ContentType | null;
  keyword: string;
  setCategory: (category: ArticleCategory | null) => void;
  setContentType: (contentType: ContentType | null) => void;
  setKeyword: (keyword: string) => void;
  reset: () => void;
}

export const useArticleFilterStore = create<ArticleFilterState>()(
  devtools(
    (set) => ({
      category: null,
      contentType: null,
      keyword: '',
      setCategory: (category) => set({ category }),
      setContentType: (contentType) => set({ contentType }),
      setKeyword: (keyword) => set({ keyword }),
      reset: () => set({ category: null, contentType: null, keyword: '' }),
    }),
    { name: 'article-filter' },
  ),
);
