import { ref, watch } from 'vue'

const STORAGE_KEY = 'prompt-draft'

export function usePromptDraft() {
  const systemPrompt = ref('')
  const userPrompt = ref('')

  function load() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY)
      if (raw) {
        const draft = JSON.parse(raw)
        systemPrompt.value = draft.systemPrompt || ''
        userPrompt.value = draft.userPrompt || ''
      }
    } catch {
      // ignore
    }
  }

  function save() {
    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        systemPrompt: systemPrompt.value,
        userPrompt: userPrompt.value,
      }),
    )
  }

  watch([systemPrompt, userPrompt], save, { deep: true })

  load()

  return { systemPrompt, userPrompt, load, save }
}
