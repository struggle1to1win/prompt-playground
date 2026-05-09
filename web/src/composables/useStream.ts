import { ref } from 'vue'
import { usePlaygroundStore } from '@/stores/playground'
import { ElMessage } from 'element-plus'

export function useStream() {
  const store = usePlaygroundStore()
  const error = ref('')
  let abortController: AbortController | null = null

  async function send() {
    error.value = ''
    store.detectVariables()

    // Capture history BEFORE adding current turn messages
    const history = store.messages.map(m => ({ role: m.role, content: m.content }))

    // Add user message and a placeholder assistant message for streaming
    const userMsg = store.interpolate(store.userPrompt)
    store.addMessage('user', userMsg)
    store.addMessage('assistant', '')
    store.streaming = true
    abortController = new AbortController()

    try {
      const response = await fetch('/api/v1/chat/stream', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        signal: abortController.signal,
        body: JSON.stringify({
          systemPrompt: store.interpolate(store.systemPrompt),
          userPrompt: store.interpolate(store.userPrompt),
          history,
          provider: store.modelConfig.provider,
          model: store.modelConfig.model,
          temperature: store.modelConfig.temperature,
          topP: store.modelConfig.topP,
          maxTokens: store.modelConfig.maxTokens,
        }),
      })

      if (!response.ok) {
        const err = await response.json().catch(() => ({}))
        throw new Error(err.message || `请求失败 (${response.status})`)
      }

      const reader = response.body?.getReader()
      if (!reader) throw new Error('不支持流式读取')

      const decoder = new TextDecoder()
      let buffer = ''

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() || ''

        for (const line of lines) {
          if (!line.startsWith('data:')) continue
          const data = line.slice(5).trim()
          if (data === '[DONE]') continue
          try {
            const json = JSON.parse(data)
            if (json.content) store.appendToLastMessage(json.content)
            if (json.usage) {
              store.tokenUsage = {
                promptTokens: json.usage.promptTokens ?? 0,
                completionTokens: json.usage.completionTokens ?? 0,
              }
            }
          } catch {
            if (data) store.appendToLastMessage(data)
          }
        }
      }
    } catch (e: any) {
      if (e.name === 'AbortError') return
      error.value = e.message || '请求异常'
      ElMessage.error(error.value)
    } finally {
      store.streaming = false
      abortController = null
    }
  }

  function abort() {
    abortController?.abort()
    store.streaming = false
  }

  return { send, abort, error }
}
