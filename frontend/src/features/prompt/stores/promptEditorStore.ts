import { create } from 'zustand'
import { devtools } from 'zustand/middleware'
import type { PromptTemplateDetail } from '@/entities/prompt'

type EditorTab = 'view' | 'edit' | 'dryrun' | 'history'

interface PromptEditorState {
  activeTab: EditorTab
  editedPrompt: string
  changeReason: string
  activateImmediately: boolean
  selectedVersionForPreview: number | null
  dryRunArticleIds: number[]
  setActiveTab: (tab: EditorTab) => void
  initEditor: (template: PromptTemplateDetail) => void
  setEditedPrompt: (value: string) => void
  setChangeReason: (value: string) => void
  setActivateImmediately: (value: boolean) => void
  setSelectedVersionForPreview: (version: number | null) => void
  toggleDryRunArticle: (id: number) => void
  resetEditor: () => void
}

export const usePromptEditorStore = create<PromptEditorState>()(
  devtools(
    (set) => ({
      activeTab: 'view',
      editedPrompt: '',
      changeReason: '',
      activateImmediately: true,
      selectedVersionForPreview: null,
      dryRunArticleIds: [],

      setActiveTab: (tab) => set({ activeTab: tab }),

      initEditor: (template) =>
        set({ editedPrompt: template.systemPrompt, changeReason: '', activateImmediately: true }),

      setEditedPrompt: (value) => set({ editedPrompt: value }),
      setChangeReason: (value) => set({ changeReason: value }),
      setActivateImmediately: (value) => set({ activateImmediately: value }),
      setSelectedVersionForPreview: (version) => set({ selectedVersionForPreview: version }),

      toggleDryRunArticle: (id) =>
        set((s) => ({
          dryRunArticleIds: s.dryRunArticleIds.includes(id)
            ? s.dryRunArticleIds.filter((x) => x !== id)
            : [...s.dryRunArticleIds, id].slice(-5),
        })),

      resetEditor: () =>
        set({
          activeTab: 'view',
          editedPrompt: '',
          changeReason: '',
          selectedVersionForPreview: null,
          dryRunArticleIds: [],
        }),
    }),
    { name: 'prompt-editor' },
  ),
)
