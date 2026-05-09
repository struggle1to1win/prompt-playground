<template>
  <div class="token-usage" v-if="show">
    <span class="token-item">
      Prompt <strong>{{ usage.promptTokens }}</strong>
    </span>
    <span class="divider" />
    <span class="token-item">
      Completion <strong>{{ usage.completionTokens }}</strong>
    </span>
    <span class="divider" />
    <span class="token-item total">
      Total <strong>{{ usage.promptTokens + usage.completionTokens }}</strong>
    </span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { usePlaygroundStore } from '@/stores/playground'

const store = usePlaygroundStore()
const usage = computed(() => store.tokenUsage)
const show = computed(() => usage.value.promptTokens > 0 || usage.value.completionTokens > 0)
</script>

<style scoped>
.token-usage {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  font-size: 12px;
  color: var(--text-secondary);
  background: var(--bg-surface);
  border: 1px solid var(--border-default);
  border-radius: var(--radius-md);
  white-space: nowrap;
}

.token-item strong {
  font-family: var(--font-mono);
  font-weight: 600;
  color: var(--text-primary);
  margin-left: 4px;
}

.token-item.total strong {
  color: var(--color-primary);
}

.divider {
  width: 1px;
  height: 14px;
  background: var(--border-default);
}
</style>
