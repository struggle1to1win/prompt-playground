import { ref } from 'vue'

const STORAGE_KEY = 'model-config'

export interface ModelParams {
  provider: string
  model: string
  temperature: number
  topP: number
  maxTokens: number
}

const defaults: ModelParams = {
  provider: 'deepseek',
  model: 'deepseek-v4-flash',
  temperature: 0.7,
  topP: 1.0,
  maxTokens: 4096,
}

export function useModelConfig() {
  const config = ref<ModelParams>({ ...defaults })

  function load() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY)
      if (raw) Object.assign(config.value, JSON.parse(raw))
    } catch {
      // ignore
    }
  }

  function save() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(config.value))
  }

  function reset() {
    Object.assign(config.value, defaults)
    save()
  }

  load()

  return { config, save, reset }
}
