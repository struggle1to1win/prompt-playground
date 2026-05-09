<template>
  <div class="compare">
    <!-- Top bar -->
    <div class="top-bar">
      <div class="provider-select">
        <label class="bar-label">Providers</label>
        <el-select v-model="store.compareProviders" multiple placeholder="选择 Provider" style="width: 300px">
          <el-option v-for="p in availableProviders" :key="p" :label="p" :value="p" />
        </el-select>
      </div>
      <el-button
        type="primary"
        :loading="store.compareStreaming"
        :disabled="store.compareProviders.length < 1"
        @click="handleSend"
        size="large"
        round
      >
        {{ store.compareStreaming ? '停止' : '对比发送' }}
      </el-button>

      <div class="top-actions">
        <el-button text size="small" @click="handleNewChat">
          新建对话
        </el-button>
        <el-button text size="small" @click="showCompareConfig = !showCompareConfig">
          {{ showCompareConfig ? '收起参数' : '参数配置' }}
        </el-button>
        <el-button text size="small" @click="handleLoadClick">
          加载
        </el-button>
        <el-button text size="small" @click="handleReset">
          重置
        </el-button>
      </div>
    </div>

    <!-- Prompt Editor -->
    <div class="editor-section">
      <!-- System Prompt -->
      <div class="prompt-block">
        <div class="prompt-block-header">
          <label class="section-label">System Prompt</label>
          <el-button text size="small" @click="store.sysExpanded = !store.sysExpanded" class="expand-btn">
            {{ store.sysExpanded ? '收起' : '展开' }}
          </el-button>
        </div>
        <div v-if="!store.sysExpanded" class="prompt-textarea-wrap">
          <textarea
            class="prompt-textarea"
            :value="store.systemPrompt"
            @input="handleSysInput"
            placeholder="系统提示词 — 设定 AI 的角色和行为…"
            spellcheck="false"
          />
        </div>
        <div v-else class="prompt-grid" :style="{ gridTemplateColumns: repeatGrid }">
          <div v-for="label in promptLabels" :key="'sys-' + label" class="prompt-cell">
            <div class="cell-label">{{ label }}</div>
            <textarea
              class="prompt-textarea cell-textarea"
              :value="store.sysPrompts[label] ?? ''"
              @input="handleSysCellInput(label, ($event.target as HTMLTextAreaElement).value)"
              :placeholder="'System Prompt for ' + label"
              spellcheck="false"
            />
          </div>
        </div>
      </div>

      <!-- User Prompt -->
      <div class="prompt-block">
        <div class="prompt-block-header">
          <label class="section-label">User Prompt</label>
          <el-button text size="small" @click="store.userExpanded = !store.userExpanded" class="expand-btn">
            {{ store.userExpanded ? '收起' : '展开' }}
          </el-button>
        </div>
        <div v-if="!store.userExpanded" class="prompt-textarea-wrap">
          <textarea
            class="prompt-textarea"
            :value="store.userPrompt"
            @input="handleUserInput"
            placeholder="用户提示词 — 输入你的问题或指令…"
            spellcheck="false"
          />
        </div>
        <div v-else class="prompt-grid" :style="{ gridTemplateColumns: repeatGrid }">
          <div v-for="label in promptLabels" :key="'user-' + label" class="prompt-cell">
            <div class="cell-label">{{ label }}</div>
            <textarea
              class="prompt-textarea cell-textarea"
              :value="store.userPrompts[label] ?? ''"
              @input="handleUserCellInput(label, ($event.target as HTMLTextAreaElement).value)"
              :placeholder="'User Prompt for ' + label"
              spellcheck="false"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- Shared Model Config -->
    <div v-show="showCompareConfig" class="compare-config">
      <div class="config-row">
        <div class="config-field">
          <label>Temperature <span class="val">{{ compareParams.temperature }}</span></label>
          <el-slider v-model="compareParams.temperature" :min="0" :max="2" :step="0.1" @change="onParamChange" />
        </div>
        <div class="config-field">
          <label>Top P <span class="val">{{ compareParams.topP }}</span></label>
          <el-slider v-model="compareParams.topP" :min="0" :max="1" :step="0.05" @change="onParamChange" />
        </div>
        <div class="config-field">
          <label>Max Tokens</label>
          <el-input-number v-model="compareParams.maxTokens" :min="64" :max="32768" :step="256" style="width:100%" @change="onParamChange" />
        </div>
      </div>
    </div>

    <!-- Side-by-side result panels -->
    <div class="panels" v-if="compareItems.length > 0">
      <div
        v-for="item in compareItems"
        :key="item.id"
        class="panel"
        :class="{ 'panel-done': itemDone(item.id), 'panel-error': !!itemError(item.id) }"
      >
        <div class="panel-header">
          <span class="provider-name">{{ item.label }}</span>
          <div class="panel-header-actions">
            <el-button v-if="!store.compareStreaming" text size="small" class="panel-save-btn" @click="handlePanelSave(item)">保存</el-button>
            <span v-if="store.compareStreaming && !itemDone(item.id)" class="status-tag streaming">流式输出中...</span>
            <span v-else-if="itemDone(item.id) && !itemError(item.id)" class="status-tag done">完成</span>
            <span v-else-if="itemError(item.id)" class="status-tag error">出错</span>
          </div>
        </div>

        <div class="panel-body">
          <!-- Empty state -->
          <div v-if="panelTurns(item.id).length === 0" class="placeholder">
            等待发送...
          </div>

          <!-- Chat turns -->
          <div v-else class="chat-log">
            <div
              v-for="(turn, i) in panelTurns(item.id)"
              :key="i"
              class="turn"
              :class="{ 'turn-streaming': turn.streaming }"
            >
              <div class="turn-header">
                <span class="turn-label">对话 {{ i + 1 }}</span>
                <el-button
                  v-if="!turn.streaming"
                  text
                  size="small"
                  class="turn-delete"
                  @click="handleDeleteTurn(item.id, i)"
                >
                  删除
                </el-button>
              </div>

              <!-- User message -->
              <div class="message user">
                <div class="msg-label">User</div>
                <div class="msg-content user-content">{{ turn.user.content }}</div>
              </div>

              <!-- Assistant message -->
              <div class="message assistant">
                <div class="msg-label">Assistant</div>
                <div class="msg-content markdown-body" v-html="renderMarkdown(turn.assistant.content)" />
                <div v-if="turn.streaming" class="cursor" />
              </div>
            </div>
          </div>
        </div>

        <div v-if="itemError(item.id)" class="panel-error-msg">
          {{ itemError(item.id) }}
        </div>

        <div class="panel-footer">
          <span class="token-item">Prompt: {{ itemUsage(item.id)?.promptTokens ?? '-' }}</span>
          <span class="token-item">Completion: {{ itemUsage(item.id)?.completionTokens ?? '-' }}</span>
          <span class="token-item">Total: {{ itemTotal(item.id) }}</span>
        </div>
      </div>
    </div>
    <PromptList ref="promptListRef" :on-load="handleCompareLoad" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { usePlaygroundStore, type Message } from '@/stores/playground'
import { useCompareStream, type CompareVariant } from '@/composables/useCompareStream'
import { get, post } from '@/api/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Marked } from 'marked'
import hljs from 'highlight.js'
import PromptList from '@/components/PromptList.vue'

const store = usePlaygroundStore()
const promptListRef = ref<InstanceType<typeof PromptList> | null>(null)

const availableProviders = ref<string[]>([])
const showCompareConfig = ref(false)
const compareParams = ref({
  temperature: store.modelConfig.temperature,
  topP: store.modelConfig.topP,
  maxTokens: store.modelConfig.maxTokens,
})

function onParamChange() {
  store.setModelConfig({ ...compareParams.value })
}

// Compute labels for expanded prompt boxes
const promptLabels = computed(() => {
  const n = store.compareProviders.length
  if (n === 0) return []
  if (n === 1) return ['Prompt A', 'Prompt B']
  return [...store.compareProviders]
})

// Computed grid columns
const repeatGrid = computed(() => {
  const n = promptLabels.value.length
  return `repeat(${n}, 1fr)`
})

// Comparison items: maps providers + prompt variants to panels
interface CompareItem {
  id: string
  label: string
  provider: string
}

const compareItems = computed<CompareItem[]>(() => {
  const items: CompareItem[] = []
  const providers = store.compareProviders

  if (providers.length === 1 && (store.sysExpanded || store.userExpanded)) {
    for (const label of promptLabels.value) {
      items.push({
        id: providers[0] + '-' + label,
        label: providers[0] + ' (' + label + ')',
        provider: providers[0],
      })
    }
  } else {
    for (const p of providers) {
      items.push({ id: p, label: p, provider: p })
    }
  }
  return items
})

interface PanelTurn {
  user: Message
  assistant: Message
  streaming: boolean
}

function panelTurns(id: string): PanelTurn[] {
  const history = store.compareChatHistories[id] || []
  const turns: PanelTurn[] = []
  const isStreaming = store.compareStreaming
  for (let i = 0; i < history.length; i += 2) {
    const user = history[i]
    const assistant = history[i + 1]
    if (user && assistant) {
      turns.push({
        user,
        assistant,
        streaming: isStreaming && i === history.length - 2,
      })
    }
  }
  return turns
}

function handleDeleteTurn(id: string, turnIndex: number) {
  const history = store.compareChatHistories[id]
  if (!history) return
  // Remove both user and assistant messages for this turn
  history.splice(turnIndex * 2, 2)
  store.compareChatHistories[id] = [...history]
}

const marked = new Marked({ gfm: true, breaks: true })
marked.use({
  renderer: {
    code({ text, lang }: { text: string; lang?: string }) {
      const language = lang && hljs.getLanguage(lang) ? lang : ''
      let highlighted: string
      try {
        highlighted = language
          ? hljs.highlight(text, { language }).value
          : hljs.highlightAuto(text).value
      } catch {
        highlighted = text
      }
      return `<pre><code class="hljs${language ? ` language-${language}` : ''}">${highlighted}</code></pre>`
    },
  } as any,
})

function renderMarkdown(text: string): string {
  if (!text) return ''
  return marked.parse(text) as string
}

const stream = useCompareStream()

function itemDone(id: string): boolean {
  return store.compareDone.has(id)
}
function itemError(id: string): string | undefined {
  return store.compareErrors[id]
}
function itemResp(id: string): string {
  return store.compareResponses[id] || ''
}
function itemUsage(id: string): { promptTokens: number; completionTokens: number } | undefined {
  return store.compareUsages[id]
}
function itemTotal(id: string): string {
  const u = itemUsage(id)
  if (!u) return '-'
  return String((u.promptTokens ?? 0) + (u.completionTokens ?? 0))
}

function handleSend() {
  if (store.compareStreaming) {
    stream.abort()
    return
  }

  if (store.sysExpanded || store.userExpanded) {
    const variants: CompareVariant[] = compareItems.value.map(item => {
      let sys = store.systemPrompt
      let usr = store.userPrompt

      if (store.sysExpanded) {
        const label = store.compareProviders.length === 1
          ? item.label.slice(item.provider.length + 2, -1)
          : item.provider
        sys = store.sysPrompts[label] ?? store.systemPrompt
      }
      if (store.userExpanded) {
        const label = store.compareProviders.length === 1
          ? item.label.slice(item.provider.length + 2, -1)
          : item.provider
        usr = store.userPrompts[label] ?? store.userPrompt
      }

      return { key: item.id, provider: item.provider, systemPrompt: sys, userPrompt: usr }
    })

    stream.send(
      [], '', '',
      store.modelConfig.temperature,
      store.modelConfig.topP,
      store.modelConfig.maxTokens,
      undefined, undefined, variants,
    )
  } else {
    stream.send(
      store.compareProviders,
      store.systemPrompt,
      store.userPrompt,
      store.modelConfig.temperature,
      store.modelConfig.topP,
      store.modelConfig.maxTokens,
    )
  }
}

function handleNewChat() {
  stream.clearHistory()
}

function handleReset() {
  store.systemPrompt = ''
  store.userPrompt = ''
  store.setModelConfig({ provider: 'deepseek', model: 'deepseek-v4-flash', temperature: 0.7, topP: 1.0, maxTokens: 4096 })
  compareParams.value = { temperature: 0.7, topP: 1.0, maxTokens: 4096 }
  store.compareProviders = []
  store.compareChatHistories = {}
  store.resetCompare()
  store.sysExpanded = false
  store.userExpanded = false
  store.sysPrompts = {}
  store.userPrompts = {}
}

async function handlePanelSave(item: CompareItem) {
  const name = await ElMessageBox.prompt('保存当前对话', '保存', {
    inputValue: `${item.provider} - ${new Date().toLocaleString()}`,
  }).then(r => r.value).catch(() => null)
  if (!name) return

  // Capture effective prompts for this panel (expanded mode uses per-provider prompts)
  let sysPrompt = store.systemPrompt
  let usrPrompt = store.userPrompt
  if (store.sysExpanded) {
    const label = store.compareProviders.length === 1
      ? item.label.slice(item.provider.length + 2, -1)
      : item.provider
    sysPrompt = store.sysPrompts[label] ?? store.systemPrompt
  }
  if (store.userExpanded) {
    const label = store.compareProviders.length === 1
      ? item.label.slice(item.provider.length + 2, -1)
      : item.provider
    usrPrompt = store.userPrompts[label] ?? store.userPrompt
  }

  try {
    await post('/v1/prompts', {
      name,
      systemPrompt: sysPrompt,
      userPrompt: usrPrompt,
      modelProvider: item.provider,
      modelName: store.modelConfig.model,
      temperature: store.modelConfig.temperature,
      topP: store.modelConfig.topP,
      maxTokens: store.modelConfig.maxTokens,
      messages: JSON.stringify(store.compareChatHistories[item.id] || []),
    })
    ElMessage.success('已保存')
  } catch {
    // handled by request.ts
  }
}

function handleCompareLoad(item: any) {
  const provider = item.modelProvider || 'unknown'

  if (item.modelProvider) {
    if (!store.compareProviders.includes(item.modelProvider)) {
      store.compareProviders = [...store.compareProviders, item.modelProvider]
    }
    store.setModelConfig({
      provider: item.modelProvider,
      model: item.modelName || store.modelConfig.model,
      temperature: item.temperature ?? store.modelConfig.temperature,
      topP: item.topP ?? store.modelConfig.topP,
      maxTokens: item.maxTokens ?? store.modelConfig.maxTokens,
    })
    compareParams.value = {
      temperature: item.temperature ?? store.modelConfig.temperature,
      topP: item.topP ?? store.modelConfig.topP,
      maxTokens: item.maxTokens ?? store.modelConfig.maxTokens,
    }
  }

  const hasExistingContent = store.systemPrompt || store.userPrompt
    || Object.keys(store.compareChatHistories).length > 0

  if (hasExistingContent && (item.systemPrompt || item.userPrompt)) {
    // Enter expanded mode to separate existing and loaded content
    store.sysExpanded = true
    store.userExpanded = true

    if (store.compareProviders.length === 1) {
      // Single provider → variant-based labels: Prompt A (existing), Prompt B (loaded)
      store.sysPrompts['Prompt A'] = store.systemPrompt || ''
      store.userPrompts['Prompt A'] = store.userPrompt || ''
      store.sysPrompts['Prompt B'] = item.systemPrompt || ''
      store.userPrompts['Prompt B'] = item.userPrompt || ''
      // Move existing history to Prompt A key
      if (store.compareChatHistories[provider]) {
        store.compareChatHistories[provider + '-Prompt A'] = store.compareChatHistories[provider]
        delete store.compareChatHistories[provider]
      }
    } else {
      // Multiple providers → per-provider textareas
      for (const p of store.compareProviders) {
        if (p !== provider) {
          if (!store.sysPrompts[p]) store.sysPrompts[p] = store.systemPrompt || ''
          if (!store.userPrompts[p]) store.userPrompts[p] = store.userPrompt || ''
        }
      }
      store.sysPrompts[provider] = item.systemPrompt || ''
      store.userPrompts[provider] = item.userPrompt || ''
    }

    // Clear shared prompts
    store.systemPrompt = ''
    store.userPrompt = ''

    // Set loaded history under the correct panel key
    if (item.messages) {
      try {
        const parsed = JSON.parse(item.messages) as Message[]
        const historyKey = store.compareProviders.length === 1
          ? provider + '-Prompt B'
          : provider
        store.compareChatHistories[historyKey] = parsed
      } catch {
        // ignore invalid JSON
      }
    }
  } else {
    // No existing content — simple load to shared prompts
    store.setSystemPrompt(item.systemPrompt || '')
    store.setUserPrompt(item.userPrompt || '')
    if (item.messages) {
      try {
        const parsed = JSON.parse(item.messages) as Message[]
        store.compareChatHistories[provider] = parsed
      } catch {
        // ignore invalid JSON
      }
    }
  }
}

function handleLoadClick() {
  promptListRef.value?.openLoad()
}

function handleSysInput(e: Event) {
  store.setSystemPrompt((e.target as HTMLTextAreaElement).value)
}
function handleUserInput(e: Event) {
  store.setUserPrompt((e.target as HTMLTextAreaElement).value)
}
function handleSysCellInput(label: string, value: string) {
  store.sysPrompts[label] = value
}
function handleUserCellInput(label: string, value: string) {
  store.userPrompts[label] = value
}

onMounted(async () => {
  try {
    availableProviders.value = await get<string[]>('/v1/providers')
  } catch {
    availableProviders.value = ['openai', 'deepseek', 'claude', 'qwen', 'ernie', 'zhipu', 'kimi', 'minimax']
  }
  // Only init default selection if not already set (preserved via store)
  if (store.compareProviders.length === 0) {
    try {
      const configs = await get<any[]>('/v1/configs')
      const configured = configs.map(c => c.provider).filter(Boolean)
      if (configured.length >= 2) {
        store.compareProviders = configured.slice(0, 2)
      } else if (availableProviders.value.length >= 2) {
        store.compareProviders = availableProviders.value.slice(0, 2)
      }
    } catch {
      if (availableProviders.value.length >= 2) {
        store.compareProviders = availableProviders.value.slice(0, 2)
      }
    }
  }
})
</script>

<style scoped>
.compare {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px 20px;
  gap: 12px;
}

.top-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.bar-label {
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--text-secondary);
  margin-right: 8px;
}

.provider-select {
  display: flex;
  align-items: center;
}

.top-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 4px;
}

.top-actions .el-button {
  color: var(--text-tertiary);
}

.editor-section {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow: visible;
}

.prompt-block {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.prompt-block-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.section-label {
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--text-secondary);
}

.expand-btn {
  color: var(--text-tertiary);
}
.expand-btn:hover {
  color: var(--color-primary);
}

.prompt-textarea-wrap {
  height: 80px;
}

.prompt-textarea {
  width: 100%;
  height: 100%;
  padding: 10px;
  font-family: var(--font-mono);
  font-size: 13px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-wrap: break-word;
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
  background: var(--bg-surface);
  color: var(--text-primary);
  resize: none;
  outline: none;
  box-sizing: border-box;
}
.prompt-textarea:focus {
  border-color: var(--color-primary);
  box-shadow: var(--shadow-glow);
}
.prompt-textarea::placeholder {
  color: var(--text-tertiary);
}

.prompt-grid {
  display: grid;
  gap: 8px;
  min-height: 80px;
}

.prompt-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.cell-label {
  font-size: 11px;
  font-weight: 600;
  font-family: var(--font-mono);
  color: var(--text-tertiary);
  text-transform: capitalize;
}

.cell-textarea {
  min-height: 70px;
}

.panels {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 16px;
}

.panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
  background: var(--bg-surface);
  overflow: hidden;
}

.panel-done {
  border-color: var(--border-subtle);
}

.panel-error {
  border-color: var(--color-error);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: var(--bg-elevated);
  border-bottom: 1px solid var(--border-default);
  flex-shrink: 0;
}

.provider-name {
  font-size: 14px;
  font-weight: 600;
  font-family: var(--font-mono);
  color: var(--text-primary);
  text-transform: capitalize;
}

.status-tag {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: var(--radius-full);
  font-weight: 500;
}

.status-tag.streaming {
  background: var(--bg-primary);
  color: var(--color-primary);
}

.status-tag.done {
  background: var(--bg-success);
  color: var(--color-success);
}

.status-tag.error {
  background: var(--bg-error);
  color: var(--color-error);
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 14px;
  position: relative;
}

.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--text-tertiary);
  font-size: 13px;
}

/* Chat turn styles (same as ResponseViewer) */
.chat-log {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.turn {
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
  padding: 12px;
  background: var(--bg-base);
}

.turn-streaming {
  border-color: var(--color-primary);
}

.turn-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-default);
}

.turn-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-tertiary);
}

.turn-delete {
  color: var(--text-tertiary);
}
.turn-delete:hover {
  color: var(--color-danger);
}

.message {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 8px;
}

.message:first-child {
  margin-top: 0;
}

.msg-label {
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--text-tertiary);
}

.user-content {
  white-space: pre-wrap;
  word-wrap: break-word;
  line-height: 1.6;
  color: var(--text-primary);
  font-size: 14px;
}

.cursor {
  display: inline-block;
  width: 2px;
  height: 16px;
  background: var(--color-primary);
  animation: blink 1s step-end infinite;
  margin-left: 2px;
  vertical-align: text-bottom;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

.panel-error-msg {
  padding: 8px 14px;
  font-size: 12px;
  color: var(--color-error);
  background: var(--bg-error);
  border-top: 1px solid var(--border-default);
}

.panel-footer {
  display: flex;
  gap: 16px;
  padding: 8px 14px;
  border-top: 1px solid var(--border-default);
  background: var(--bg-elevated);
  flex-shrink: 0;
}

.token-item {
  font-size: 11px;
  font-family: var(--font-mono);
  color: var(--text-tertiary);
}

.panel-header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.panel-save-btn {
  color: var(--text-tertiary);
}
.panel-save-btn:hover {
  color: var(--color-primary);
}

.compare-config {
  flex-shrink: 0;
  padding: 12px 16px;
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
}

.config-row {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.config-field {
  flex: 1;
  min-width: 0;
}

.config-field label {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

.config-field label .val {
  float: right;
  color: var(--text-tertiary);
  font-family: var(--font-mono);
  font-size: 11px;
}
</style>

<style>
.markdown-body {
  line-height: 1.7;
  color: var(--text-primary);
  word-wrap: break-word;
}
.markdown-body p { margin: 0 0 12px; }
.markdown-body p:last-child { margin-bottom: 0; }
.markdown-body pre {
  margin: 8px 0;
  padding: 12px;
  border-radius: var(--radius-sm);
  background: var(--bg-base);
  overflow-x: auto;
  font-size: 13px;
  font-family: var(--font-mono);
}
.markdown-body code {
  font-family: var(--font-mono);
  font-size: 13px;
  background: var(--bg-muted);
  padding: 2px 6px;
  border-radius: 3px;
}
.markdown-body pre code {
  background: none;
  padding: 0;
}
.markdown-body h1, .markdown-body h2, .markdown-body h3 { margin: 16px 0 8px; font-weight: 600; }
.markdown-body ul, .markdown-body ol { padding-left: 20px; margin: 8px 0; }
.markdown-body blockquote {
  margin: 8px 0;
  padding-left: 12px;
  border-left: 3px solid var(--color-primary);
  color: var(--text-secondary);
}
.markdown-body table {
  border-collapse: collapse;
  width: 100%;
  margin: 8px 0;
}
.markdown-body th, .markdown-body td {
  padding: 6px 10px;
  border: 1px solid var(--border-default);
  text-align: left;
}
.markdown-body th {
  background: var(--bg-muted);
  font-weight: 600;
}
</style>
