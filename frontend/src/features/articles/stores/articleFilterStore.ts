import { create } from 'zustand';
import { devtools } from 'zustand/middleware';
import type { ArticleCategory, ArticleSortOption, ContentType } from '@/entities/article';

interface ArticleFilterState {
  category: ArticleCategory | null;
  contentType: ContentType | null;
  keyword: string;
  sort: ArticleSortOption;
  setCategory: (category: ArticleCategory | null) => void;
  setContentType: (contentType: ContentType | null) => void;
  setKeyword: (keyword: string) => void;
  setSort: (sort: ArticleSortOption) => void;
  reset: () => void;
}

export const useArticleFilterStore = create<ArticleFilterState>()(
  devtools(
    (set) => ({
      category: null,
      contentType: null,
      keyword: '',
      sort: 'latest',
      setCategory: (category) => set({ category }),
      setContentType: (contentType) => set({ contentType }),
      setKeyword: (keyword) => set({ keyword }),
      setSort: (sort) => set({ sort }),
      reset: () => set({ category: null, contentType: null, keyword: '', sort: 'latest' }),
    }),
    { name: 'article-filter' },
  ),
);
