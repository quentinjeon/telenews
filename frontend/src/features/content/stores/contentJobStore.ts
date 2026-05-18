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

  /**
   * 출력 형식별 1회성 프롬프트 override.
   * PRD 20260518-content-make-prompt-control-prd.md F1:
   *   사용자가 Step 2 에서 "프롬프트 편집 → 이번 작업에만 적용" 클릭 시 저장.
   *   작업 생성 후 자동 초기화되지 않으므로 reset() 또는 clearPromptOverride() 호출 필요.
   */
  promptOverrides: Partial<Record<OutputFormat, string>>;
  setPromptOverride: (format: OutputFormat, prompt: string) => void;
  clearPromptOverride: (format: OutputFormat) => void;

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

  promptOverrides: {},
  setPromptOverride: (format, prompt) =>
    set((state) => ({
      promptOverrides: { ...state.promptOverrides, [format]: prompt },
    })),
  clearPromptOverride: (format) =>
    set((state) => {
      const next = { ...state.promptOverrides };
      delete next[format];
      return { promptOverrides: next };
    }),

  reset: () =>
    set({
      step: 1,
      selectionMode: 'MANUAL',
      selectedArticles: [],
      latestNFilter: DEFAULT_FILTER,
      outputFormat: 'TWITTER',
      jobTitle: '',
      createdJobId: null,
      promptOverrides: {},
    }),
}));
