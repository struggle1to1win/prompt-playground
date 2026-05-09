<template>
  <div class="model-config">
    <h3 class="section-title">模型参数</h3>

    <div class="field">
      <label class="field-label">Provider</label>
      <el-select v-model="config.provider" @change="onProviderChange" style="width:100%">
        <el-option v-for="p in providers" :key="p" :label="p" :value="p" />
      </el-select>
    </div>

    <div class="field">
      <label class="field-label">模型</label>
      <el-input v-model="config.model" @input="onChange" placeholder="deepseek-chat, gpt-4o..." />
    </div>

    <div class="field">
      <label class="field-label">Temperature <span class="val">{{ config.temperature }}</span></label>
      <el-slider v-model="config.temperature" :min="0" :max="2" :step="0.1" @change="onChange" />
    </div>

    <div class="field">
      <label class="field-label">Top P <span class="val">{{ config.topP }}</span></label>
      <el-slider v-model="config.topP" :min="0" :max="1" :step="0.05" @change="onChange" />
    </div>

    <div class="field">
      <label class="field-label">Max Tokens</label>
      <el-input-number
        v-model="config.maxTokens"
        :min="64"
        :max="32768"
        :step="256"
        style="width:100%"
        @change="onChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { usePlaygroundStore } from '@/stores/playground'
import { get } from '@/api/request'

const store = usePlaygroundStore()
const config = ref({ ...store.modelConfig })
const providers = ref<string[]>([])
const providerModelMap = ref<Record<string, string>>({})

watch(() => store.modelConfig, (v) => {
  Object.assign(config.value, v)
}, { deep: true })

function onChange() {
  store.setModelConfig({ ...config.value })
}

function onProviderChange() {
  const model = providerModelMap.value[config.value.provider]
  if (model) {
    config.value.model = model
  }
  store.setModelConfig({ ...config.value })
}

onMounted(async () => {
  try {
    providers.value = await get<string[]>('/v1/providers')
  } catch {
    providers.value = ['openai', 'deepseek', 'qwen', 'ernie', 'zhipu', 'kimi', 'minimax']
  }
  // Fetch saved configs to auto-populate model when provider is selected
  try {
    const configs = await get<any[]>('/v1/configs')
    for (const cfg of configs) {
      if (cfg.provider && cfg.model && !providerModelMap.value[cfg.provider]) {
        providerModelMap.value[cfg.provider] = cfg.model
      }
    }
    // Auto-populate model for the current provider if saved config exists
    const saved = providerModelMap.value[config.value.provider]
    if (saved) {
      config.value.model = saved
      onChange()
    }
  } catch {
    // ignore — user can type model manually
  }
})
</script>

<style scoped>
.model-config {
  padding: 16px;
  background: var(--bg-surface);
  border-radius: var(--radius-md);
  border: 1px solid var(--border-default);
}

.section-title {
  margin: 0 0 16px;
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--text-secondary);
}

.field {
  margin-bottom: 14px;
}
.field:last-child {
  margin-bottom: 0;
}

.field-label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  margin-bottom: 6px;
}
.field-label .val {
  float: right;
  color: var(--text-tertiary);
  font-family: var(--font-mono);
  font-size: 12px;
}
</style>
