<template>
  <div class="prompt-editor">
    <div class="editor-section">
      <label class="section-label">System Prompt</label>
      <div class="editor-wrap">
        <div class="highlight-overlay" v-text="highlightedSystem" aria-hidden="true" />
        <textarea
          class="editor-input"
          :value="systemPrompt"
          @input="handleSystemInput"
          placeholder="系统提示词 — 设定 AI 的角色和行为…"
          spellcheck="false"
        />
      </div>
    </div>

    <div class="editor-section">
      <label class="section-label">User Prompt</label>
      <div class="editor-wrap">
        <div class="highlight-overlay" v-text="highlightedUser" aria-hidden="true" />
        <textarea
          class="editor-input"
          :value="userPrompt"
          @input="handleUserInput"
          placeholder="用户提示词 — 输入你的问题或指令…"
          spellcheck="false"
        />
      </div>
    </div>
  </div>

  <div v-if="variableKeys.length > 0" class="variables-panel">
    <label class="section-label">Variables</label>
    <div v-for="key in variableKeys" :key="key" class="variable-field">
      <label class="var-label"><code>{{ key }}</code></label>
      <el-input
        :model-value="store.variables[key]"
        @input="(val: string) => store.variables[key] = val"
        :placeholder="`输入 {{${key}}} 的值...`"
        size="small"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { usePlaygroundStore } from '@/stores/playground'

const store = usePlaygroundStore()

const systemPrompt = computed(() => store.systemPrompt)
const userPrompt = computed(() => store.userPrompt)

const variableKeys = computed(() => Object.keys(store.variables))

const highlightedSystem = computed(() => highlightVariables(systemPrompt.value))
const highlightedUser = computed(() => highlightVariables(userPrompt.value))

function highlightVariables(text: string): string {
  return text.replace(
    /\{\{(\w+)\}\}/g,
    (_, name) => `{{${name}}}`,
  )
}

function handleSystemInput(e: Event) {
  const el = e.target as HTMLTextAreaElement
  store.setSystemPrompt(el.value)
  store.detectVariables()
}

function handleUserInput(e: Event) {
  const el = e.target as HTMLTextAreaElement
  store.setUserPrompt(el.value)
  store.detectVariables()
}
</script>

<style scoped>
.prompt-editor {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
}

.editor-section {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}

.editor-section:first-child {
  flex: 0 0 40%;
}

.section-label {
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

.editor-wrap {
  position: relative;
  flex: 1;
  min-height: 0;
}

.editor-input,
.highlight-overlay {
  width: 100%;
  height: 100%;
  padding: 12px;
  font-family: var(--font-mono);
  font-size: 13px;
  line-height: 1.55;
  white-space: pre-wrap;
  word-wrap: break-word;
  overflow: auto;
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
  background: var(--bg-surface);
  color: var(--text-primary);
  resize: none;
}

.editor-input {
  position: absolute;
  top: 0;
  left: 0;
  color: transparent;
  caret-color: var(--text-primary);
  z-index: 2;
  background: transparent;
  transition: border-color var(--duration-fast) var(--ease-out);
}

.editor-input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: var(--shadow-glow);
}

.editor-input::placeholder {
  color: var(--text-tertiary);
}

.highlight-overlay {
  position: absolute;
  top: 0;
  left: 0;
  pointer-events: none;
  z-index: 1;
  border-color: transparent;
  color: var(--text-primary);
}

.highlight-overlay ::v-deep(var-highlight) {
  color: var(--color-primary);
  background: var(--bg-primary);
  border-radius: 2px;
  padding: 0 2px;
}

.variables-panel {
  flex-shrink: 0;
  padding: 12px;
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
}

.variable-field {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}

.variable-field:first-child {
  margin-top: 6px;
}

.var-label code {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-primary);
  background: var(--bg-primary);
  padding: 2px 6px;
  border-radius: 3px;
  white-space: nowrap;
}
</style>
