import { ElMessage } from 'element-plus'
import { usePlaygroundStore } from '@/stores/playground'

export interface CompareVariant {
  key: string
  provider: string
  systemPrompt?: string
  userPrompt?: string
}

export function useCompareStream() {
  const store = usePlaygroundStore()
  let abortController: AbortController | null = null

  /**
   * Send a compare request.
   *
   * When `variants` is provided, each variant carries its own prompts and history.
   * When `variants` is absent, `providers`/`systemPrompt`/`userPrompt` are used
   * with shared history from `store.compareChatHistories`.
   *
   * userPromptsMap – maps variant key → the user prompt text displayed for that panel's history.
   *                  Only needed for non-variant mode (where keys = provider names).
   */
  function send(
    providers: string[],
    systemPrompt: string,
    userPrompt: string,
    temperature: number,
    topP: number,
    maxTokens: number,
    systemPrompts?: Record<string, string>,
    userPrompts?: Record<string, string>,
    variants?: CompareVariant[],
  ) {
    const keys = variants ? variants.map(v => v.key) : providers

    // Build key→userPrompt mapping for history tracking
    const keyToUserPrompt: Record<string, string> = {}
    if (variants) {
      for (const v of variants) {
        keyToUserPrompt[v.key] = v.userPrompt || userPrompt
      }
    } else {
      for (const k of keys) {
        keyToUserPrompt[k] = userPrompt
      }
    }

    // Push user messages + assistant placeholders to per-panel history
    for (const key of keys) {
      const history = store.compareChatHistories[key] || []
      history.push({ role: 'user', content: keyToUserPrompt[key] })
      history.push({ role: 'assistant', content: '' })
      store.compareChatHistories[key] = history
    }

    // Reset streaming state (does NOT touch compareChatHistories)
    store.resetCompare()
    for (const key of keys) {
      store.compareResponses[key] = ''
      store.compareUsages[key] = { promptTokens: 0, completionTokens: 0 }
    }
    store.compareStreaming = true
    abortController = new AbortController()

    const acceptKeys = new Set(keys)

    const body: Record<string, any> = { temperature, topP, maxTokens }

    if (variants) {
      // Attach per-variant history as context
      body.variants = variants.map(v => ({
        ...v,
        history: store.compareChatHistories[v.key]
          ?.filter(m => m.role === 'user' || m.role === 'assistant')
          .slice(0, -1), // exclude the current streaming placeholder
      }))
      body.providers = [...new Set(variants.map(v => v.provider))]
    } else {
      body.providers = providers
      body.systemPrompt = systemPrompt
      body.userPrompt = userPrompt
      if (systemPrompts) body.systemPrompts = systemPrompts
      if (userPrompts) body.userPrompts = userPrompts
      // Attach per-provider history as context
      body.history = store.compareChatHistories[providers[0]]
        ?.filter(m => m.role === 'user' || m.role === 'assistant')
        .slice(0, -1) // exclude the current streaming placeholder
    }

    fetch('/api/v1/compare', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      signal: abortController.signal,
      body: JSON.stringify(body),
    }).then(async (resp) => {
      if (!resp.ok) {
        const err = await resp.json().catch(() => ({}))
        throw new Error(err.message || `请求失败 (${resp.status})`)
      }

      const reader = resp.body?.getReader()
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
          if (!data) continue

          try {
            const json = JSON.parse(data)
            const id = json.provider as string
            if (!id || !acceptKeys.has(id)) continue

            if (json.content) {
              store.compareResponses[id] += json.content
              // Also update the assistant placeholder in history for live display
              const hist = store.compareChatHistories[id]
              if (hist && hist.length > 0) {
                hist[hist.length - 1].content += json.content
              }
            }
            if (json.usage) {
              store.compareUsages[id] = {
                promptTokens: json.usage.promptTokens ?? 0,
                completionTokens: json.usage.completionTokens ?? 0,
              }
            }
            if (json.done) {
              store.compareDone = new Set([...store.compareDone, id])
            }
            if (json.error) {
              store.compareErrors[id] = json.error
              store.compareDone = new Set([...store.compareDone, id])
            }
          } catch {
            // ignore parse errors
          }
        }
      }
    }).catch((e: any) => {
      if (e.name === 'AbortError') return
      ElMessage.error(e.message || '请求异常')
    }).finally(() => {
      store.compareStreaming = false
      abortController = null
    })
  }

  function abort() {
    abortController?.abort()
    store.compareStreaming = false
  }

  function clearHistory() {
    store.compareChatHistories = {}
    store.resetCompare()
  }

  return { send, abort, clearHistory }
}
