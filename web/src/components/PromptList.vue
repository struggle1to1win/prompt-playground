<template>
  <el-dialog v-model="visible" title="保存的 Prompt" width="600px">
    <div v-if="loading" v-loading="loading" style="height: 100px" />
    <el-table v-else :data="list" stripe style="width: 100%" max-height="400">
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column label="用户提示词" min-width="200">
        <template #default="{ row }">
          <span class="truncate">{{ row.userPrompt?.slice(0, 80) }}{{ row.userPrompt?.length > 80 ? '...' : '' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" width="150">
        <template #default="{ row }">
          {{ row.updatedAt?.slice(0, 19).replace('T', ' ') }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="handleLoad(row)">加载</el-button>
          <el-button text type="danger" size="small" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div v-if="list.length === 0 && !loading" class="empty">
      暂无保存的 prompt
    </div>
  </el-dialog>

  <el-dialog v-model="saveVisible" title="保存 Prompt" width="400px">
    <el-form :model="saveForm" :rules="saveRules" ref="saveFormRef">
      <el-form-item label="名称" prop="name">
        <el-input v-model="saveForm.name" placeholder="给此 prompt 起个名字..." />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="saveVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { get, post, del } from '@/api/request'
import { usePlaygroundStore } from '@/stores/playground'
import { ElMessage } from 'element-plus'

const store = usePlaygroundStore()

const props = withDefaults(defineProps<{
  onLoad?: (item: PromptItem) => void
}>(), {})

interface PromptItem {
  id: number
  name: string
  systemPrompt: string
  userPrompt: string
  modelProvider: string | null
  modelName: string | null
  temperature: number | null
  topP: number | null
  maxTokens: number | null
  messages: string | null
  createdAt: string
  updatedAt: string
}

const visible = ref(false)
const saveVisible = ref(false)
const loading = ref(false)
const saving = ref(false)
const list = ref<PromptItem[]>([])
const saveFormRef = ref<any>(null)

const saveForm = ref({ name: '' })
const saveRules = { name: [{ required: true, message: '请输入名称', trigger: 'blur' }] }

async function fetchList() {
  loading.value = true
  try {
    list.value = await get<PromptItem[]>('/v1/prompts')
  } finally {
    loading.value = false
  }
}

function handleLoad(item: PromptItem) {
  if (props.onLoad) {
    props.onLoad(item)
  } else {
    store.setSystemPrompt(item.systemPrompt || '')
    store.setUserPrompt(item.userPrompt || '')
    if (item.modelProvider) {
      store.setModelConfig({
        provider: item.modelProvider,
        model: item.modelName || store.modelConfig.model,
        temperature: item.temperature ?? store.modelConfig.temperature,
        topP: item.topP ?? store.modelConfig.topP,
        maxTokens: item.maxTokens ?? store.modelConfig.maxTokens,
      })
    }
    store.clearMessages()
    if (item.messages) {
      try {
        const parsed = JSON.parse(item.messages)
        for (const msg of parsed) {
          store.addMessage(msg.role, msg.content)
        }
      } catch {
        // ignore invalid JSON
      }
    }
  }
  visible.value = false
  ElMessage.success(`已加载: ${item.name}`)
}

async function handleDelete(id: number) {
  try {
    await del(`/v1/prompts/${id}`)
    await fetchList()
  } catch {
    // error handled by request.ts
  }
}

function openLoad() {
  fetchList()
  visible.value = true
}

function openSave() {
  saveForm.value = { name: '' }
  saveVisible.value = true
}

async function handleSave() {
  const valid = await saveFormRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await post('/v1/prompts', {
      name: saveForm.value.name,
      systemPrompt: store.systemPrompt,
      userPrompt: store.userPrompt,
      modelProvider: store.modelConfig.provider,
      modelName: store.modelConfig.model,
      temperature: store.modelConfig.temperature,
      topP: store.modelConfig.topP,
      maxTokens: store.modelConfig.maxTokens,
      messages: JSON.stringify(store.messages),
    })
    saveVisible.value = false
    ElMessage.success('已保存')
  } finally {
    saving.value = false
  }
}

defineExpose({ openLoad, openSave })
</script>

<style scoped>
.truncate {
  color: var(--text-tertiary);
  font-size: 12px;
  font-family: var(--font-mono);
}

.empty {
  text-align: center;
  padding: 40px;
  color: var(--text-tertiary);
  font-size: 14px;
}
</style>
