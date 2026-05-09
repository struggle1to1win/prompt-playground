<template>
  <div class="playground" @keydown="onKeydown">
    <!-- Top bar -->
    <div class="top-bar">
      <el-button
        type="primary"
        :loading="store.streaming"
        @click="handleSend"
        size="large"
        round
      >
        {{ store.streaming ? '停止' : '发送' }}
      </el-button>
      <el-popover
        placement="bottom"
        trigger="click"
        v-model:visible="showModelPicker"
        :width="240"
        v-if="store.modelConfig.provider"
      >
        <template #reference>
          <span class="model-badge clickable">
            {{ store.modelConfig.provider }} / {{ store.modelConfig.model }}
          </span>
        </template>
        <div class="model-picker-list">
          <div
            v-for="cfg in savedConfigs"
            :key="cfg.id"
            class="model-picker-item"
            :class="{ active: cfg.provider === store.modelConfig.provider && cfg.model === store.modelConfig.model }"
            @click="selectConfig(cfg)"
          >
            <div class="mpi-name">{{ cfg.name }}</div>
            <div class="mpi-detail">{{ cfg.provider }} / {{ cfg.model }}</div>
          </div>
          <div v-if="savedConfigs.length === 0" class="mpi-empty">暂无已保存配置</div>
        </div>
      </el-popover>

      <div class="top-actions">
        <el-button text size="small" @click="handleNewChat">
          新建对话
        </el-button>
        <el-button text size="small" @click="showConfig = !showConfig" class="toggle-config">
          {{ showConfig ? '收起参数' : '参数配置' }}
        </el-button>
        <el-button text size="small" @click="promptListRef?.openLoad()">
          加载
        </el-button>
        <el-button text size="small" @click="promptListRef?.openSave()">
          保存
        </el-button>
        <el-button text size="small" @click="handleReset">
          重置
        </el-button>
      </div>
    </div>

    <!-- Workspace -->
    <div class="workspace">
      <div class="col-left">
        <PromptEditor />
        <ModelConfig v-show="showConfig" class="config-panel" />
      </div>
      <div class="col-right">
        <ResponseViewer />
        <TokenUsage class="token-panel" />
      </div>
    </div>
    <PromptList ref="promptListRef" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { usePlaygroundStore } from '@/stores/playground'
import { useStream } from '@/composables/useStream'
import PromptEditor from '@/components/PromptEditor.vue'
import ModelConfig from '@/components/ModelConfig.vue'
import ResponseViewer from '@/components/ResponseViewer.vue'
import TokenUsage from '@/components/TokenUsage.vue'
import PromptList from '@/components/PromptList.vue'
import { get } from '@/api/request'

const store = usePlaygroundStore()
const { send, abort } = useStream()
const showConfig = ref(false)
const showModelPicker = ref(false)
const savedConfigs = ref<any[]>([])
const promptListRef = ref<InstanceType<typeof PromptList> | null>(null)

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey && !store.streaming) {
    if (store.systemPrompt.trim() && store.userPrompt.trim()) {
      e.preventDefault()
      handleSend()
    }
  }
}

function selectConfig(cfg: any) {
  store.setModelConfig({
    provider: cfg.provider,
    model: cfg.model,
  })
  showModelPicker.value = false
}

function handleSend() {
  if (store.streaming) {
    abort()
  } else {
    send()
  }
}

function handleNewChat() {
  store.clearMessages()
  store.tokenUsage = { promptTokens: 0, completionTokens: 0 }
}

function handleReset() {
  store.systemPrompt = ''
  store.userPrompt = ''
  store.setModelConfig({ provider: 'deepseek', model: 'deepseek-v4-flash', temperature: 0.7, topP: 1.0, maxTokens: 4096 })
  store.clearMessages()
  store.tokenUsage = { promptTokens: 0, completionTokens: 0 }
}

onMounted(async () => {
  try {
    savedConfigs.value = await get<any[]>('/v1/configs')
  } catch {
    // ignore
  }
})
</script>

<style scoped>
.playground {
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

.model-badge {
  font-size: 13px;
  font-family: var(--font-mono);
  color: var(--text-tertiary);
  padding: 4px 10px;
  background: var(--bg-muted);
  border-radius: var(--radius-full);
}

.model-badge.clickable {
  cursor: pointer;
  transition: background var(--duration-fast) var(--ease-out);
}
.model-badge.clickable:hover {
  background: var(--bg-elevated);
  color: var(--text-primary);
}

.model-picker-list {
  max-height: 240px;
  overflow-y: auto;
}

.model-picker-item {
  padding: 8px 10px;
  cursor: pointer;
  border-radius: var(--radius-sm);
  transition: background var(--duration-fast) var(--ease-out);
}
.model-picker-item:hover {
  background: var(--bg-muted);
}
.model-picker-item.active {
  background: var(--bg-primary);
}

.mpi-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
}

.mpi-detail {
  font-size: 11px;
  font-family: var(--font-mono);
  color: var(--text-tertiary);
  margin-top: 2px;
}

.mpi-empty {
  padding: 16px;
  text-align: center;
  color: var(--text-tertiary);
  font-size: 13px;
}

.toggle-config {
  margin-left: auto;
  color: var(--text-tertiary);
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

.workspace {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 16px;
}

.col-left {
  flex: 0 0 45%;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
}

.col-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
  padding-top: 18px;
  box-sizing: border-box;
}

.config-panel,
.token-panel {
  flex-shrink: 0;
}
</style>
