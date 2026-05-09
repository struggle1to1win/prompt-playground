import { defineStore } from 'pinia'
import { ref } from 'vue'

export interface ModelConfig {
  provider: string
  model: string
  temperature: number
  topP: number
  maxTokens: number
}

export interface Message {
  role: 'user' | 'assistant'
  content: string
}

export const usePlaygroundStore = defineStore('playground', () => {
  const systemPrompt = ref('')
  const userPrompt = ref('')
  const modelConfig = ref<ModelConfig>({
    provider: 'deepseek',
    model: 'deepseek-v4-flash',
    temperature: 0.7,
    topP: 1.0,
    maxTokens: 4096,
  })
  const messages = ref<Message[]>([])
  const streaming = ref(false)
  const tokenUsage = ref({ promptTokens: 0, completionTokens: 0 })
  const variables = ref<Record<string, string>>({})

  // Compare view state
  const compareProviders = ref<string[]>([])
  const sysExpanded = ref(false)
  const userExpanded = ref(false)
  const sysPrompts = ref<Record<string, string>>({})
  const userPrompts = ref<Record<string, string>>({})
  const compareResponses = ref<Record<string, string>>({})
  const compareUsages = ref<Record<string, { promptTokens: number; completionTokens: number }>>({})
  const compareDone = ref<Set<string>>(new Set())
  const compareErrors = ref<Record<string, string>>({})
  const compareStreaming = ref(false)
  const compareChatHistories = ref<Record<string, Message[]>>({})

  function setSystemPrompt(text: string) {
    systemPrompt.value = text
    detectVariables()
  }

  function setUserPrompt(text: string) {
    userPrompt.value = text
    detectVariables()
  }

  function setModelConfig(config: Partial<ModelConfig>) {
    Object.assign(modelConfig.value, config)
  }

  function addMessage(role: Message['role'], content: string) {
    messages.value.push({ role, content })
  }

  function appendToLastMessage(chunk: string) {
    const last = messages.value[messages.value.length - 1]
    if (last) last.content += chunk
  }

  function clearMessages() {
    messages.value = []
  }

  function removeTurn(startIndex: number) {
    messages.value.splice(startIndex, 2)
  }

  function detectVariables() {
    const combined = systemPrompt.value + '\n' + userPrompt.value
    const matches = combined.match(/\{\{(\w+)\}\}/g)
    const detected: Record<string, string> = {}
    if (matches) {
      for (const match of matches) {
        const name = match.slice(2, -2)
        if (name in variables.value) {
          detected[name] = variables.value[name]
        } else {
          detected[name] = ''
        }
      }
    }
    // Keep values for variables that still exist, remove ones that disappeared
    const newVars: Record<string, string> = {}
    for (const [key, val] of Object.entries(detected)) {
      newVars[key] = val
    }
    variables.value = newVars
  }

  function interpolate(text: string): string {
    let result = text
    for (const [key, value] of Object.entries(variables.value)) {
      result = result.replace(new RegExp(`\\{\\{${key}\\}\\}`, 'g'), value || '')
    }
    return result
  }

  function resetCompare() {
    compareResponses.value = {}
    compareUsages.value = {}
    compareDone.value = new Set()
    compareErrors.value = {}
    compareStreaming.value = false
  }

  return {
    systemPrompt,
    userPrompt,
    modelConfig,
    messages,
    streaming,
    tokenUsage,
    variables,
    compareProviders,
    sysExpanded,
    userExpanded,
    sysPrompts,
    userPrompts,
    compareResponses,
    compareUsages,
    compareDone,
    compareErrors,
    compareStreaming,
    compareChatHistories,
    setSystemPrompt,
    setUserPrompt,
    setModelConfig,
    resetCompare,
    addMessage,
    appendToLastMessage,
    clearMessages,
    removeTurn,
    detectVariables,
    interpolate,
  }
})
