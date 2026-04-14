import { create } from 'zustand';
import type { OutputFormat, SelectionMode } from '@/entities/content';

type WizardStep = 1 | 2 | 3;

interface SelectedArticle {
  id: number;
  title: string;
  importanceScore: number;
  sentiment: string;
  contentType: string;
  category: string;
}

interface LatestNFilter {
  filterContentType: string;
  filterCategory: string;
  filterMinScore: number;
  filterHoursAgo: number;
  filterN: number;
}

interface ContentJobState {
  // 위저드 단계
  step: WizardStep;
  setStep: (step: WizardStep) => void;

  // 선택 모드
  selectionMode: SelectionMode;
  setSelectionMode: (mode: SelectionMode) => void;

  // 수동 선택 모드
  selectedArticles: SelectedArticle[];
  toggleArticle: (article: SelectedArticle) => void;
  clearSelectedArticles: () => void;

  // LATEST_N 모드 필터
  latestNFilter: LatestNFilter;
  setLatestNFilter: (filter: Partial<LatestNFilter>) => void;

  // 출력 설정
  outputFormat: OutputFormat;
  setOutputFormat: (format: OutputFormat) => void;
  jobTitle: string;
  setJobTitle: (title: string) => void;

  // 생성된 작업 ID (Step 3 결과 확인)
  createdJobId: number | null;
  setCreatedJobId: (id: number | null) => void;

  // 전체 초기화
  reset: () => void;
}

const DEFAULT_FILTER: LatestNFilter = {
  filterContentType: '',
  filterCategory: '',
  filterMinScore: 0.5,
  filterHoursAgo: 24,
  filterN: 5,
};

export const useContentJobStore = create<ContentJobState>((set) => ({
  step: 1,
  setStep: (step) => set({ step }),

  selectionMode: 'MANUAL',
  setSelectionMode: (selectionMode) => set({ selectionMode }),

  selectedArticles: [],
  toggleArticle: (article) =>
    set((state) => {
      const exists = state.selectedArticles.some((a) => a.id === article.id);
      if (exists) {
        return { selectedArticles: state.selectedArticles.filter((a) => a.id !== article.id) };
      }
      if (state.selectedArticles.length >= 20) return state;
      return { selectedArticles: [...state.selectedArticles, article] };
    }),
  clearSelectedArticles: () => set({ selectedArticles: [] }),

  latestNFilter: DEFAULT_FILTER,
  setLatestNFilter: (filter) =>
    set((state) => ({ latestNFilter: { ...state.latestNFilter, ...filter } })),

  outputFormat: 'TWITTER',
  setOutputFormat: (outputFormat) => set({ outputFormat }),
  jobTitle: '',
  setJobTitle: (jobTitle) => set({ jobTitle }),

  createdJobId: null,
  setCreatedJobId: (createdJobId) => set({ createdJobId }),

  reset: () =>
    set({
      step: 1,
      selectionMode: 'MANUAL',
      selectedArticles: [],
      latestNFilter: DEFAULT_FILTER,
      outputFormat: 'TWITTER',
      jobTitle: '',
      createdJobId: null,
    }),
}));
