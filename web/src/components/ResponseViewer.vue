<template>
  <div class="response-viewer" ref="container">
    <div v-if="store.messages.length === 0" class="placeholder">
      <p>发送 prompt 后，响应将在此展示</p>
    </div>
    <div v-else class="chat-log">
      <div
        v-for="(turn, i) in turns"
        :key="i"
        class="turn"
        :class="{ 'turn-streaming': isLastTurn(i) && store.streaming }"
      >
        <div class="turn-header">
          <span class="turn-label">对话 {{ i + 1 }}</span>
          <el-button
            text
            size="small"
            class="turn-delete"
            @click="handleDeleteTurn(i)"
            :disabled="isLastTurn(i) && store.streaming"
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
          <div v-if="isLastTurn(i) && store.streaming" class="cursor" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, watch, ref, nextTick } from 'vue'
import { usePlaygroundStore, type Message } from '@/stores/playground'
import { Marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github-dark.css'

const store = usePlaygroundStore()
const container = ref<HTMLElement | null>(null)

interface Turn {
  user: Message
  assistant: Message
}

const turns = computed<Turn[]>(() => {
  const result: Turn[] = []
  for (let i = 0; i < store.messages.length; i += 2) {
    const user = store.messages[i]
    const assistant = store.messages[i + 1]
    if (user && assistant) {
      result.push({ user, assistant })
    }
  }
  return result
})

function isLastTurn(i: number) {
  return i === turns.value.length - 1
}

function handleDeleteTurn(i: number) {
  store.removeTurn(i * 2)
}

const marked = new Marked({
  gfm: true,
  breaks: true,
})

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

// Auto-scroll when messages change or content grows
watch(
  () => store.messages.map(m => m.content.length),
  () => {
    nextTick(() => {
      if (container.value) {
        container.value.scrollTop = container.value.scrollHeight
      }
    })
  },
  { deep: true }
)
</script>

<style scoped>
.response-viewer {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px;
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
  position: relative;
}

.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--text-tertiary);
  font-size: 14px;
}
.placeholder p {
  margin: 0;
}

.chat-log {
  display: flex;
  flex-direction: column;
  gap: 20px;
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
