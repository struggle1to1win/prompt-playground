<template>
  <div class="settings-page">
    <header class="page-header">
      <h2>API 配置</h2>
      <el-button type="primary" @click="showAdd">+ 新增</el-button>
    </header>

    <el-table :data="list" stripe style="width: 100%" v-loading="loading">
      <el-table-column prop="name" label="名称" width="180" />
      <el-table-column prop="provider" label="Provider" width="120" />
      <el-table-column prop="apiKey" label="API Key" width="220" />
      <el-table-column prop="model" label="默认模型" width="160" />
      <el-table-column label="创建时间" min-width="160">
        <template #default="{ row }">
          {{ row.createdAt?.slice(0, 19).replace('T', ' ') }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="showEdit(row)">编辑</el-button>
          <el-button text type="danger" size="small" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isEditing ? '编辑配置' : '新增配置'" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="例如：我的 DeepSeek" />
        </el-form-item>
        <el-form-item label="Provider" prop="provider">
          <el-select v-model="form.provider" style="width: 100%">
            <el-option label="OpenAI" value="openai" />
            <el-option label="DeepSeek" value="deepseek" />
            <el-option label="Claude" value="claude" />
            <el-option label="Qwen (通义千问)" value="qwen" />
            <el-option label="文心一言" value="ernie" />
            <el-option label="智谱" value="zhipu" />
            <el-option label="Kimi" value="kimi" />
            <el-option label="MiniMax" value="minimax" />
          </el-select>
        </el-form-item>
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="form.apiKey" type="password" show-password placeholder="sk-..." />
        </el-form-item>
        <el-form-item label="默认模型" prop="model">
          <el-input v-model="form.model" placeholder="例如：gpt-4o, deepseek-chat" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { get, post, put, del } from '@/api/request'

interface ConfigItem {
  id: number
  name: string
  provider: string
  apiKey: string
  model: string
  createdAt: string
  updatedAt: string
}

const list = ref<ConfigItem[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const isEditing = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const formRef = ref<any>(null)

const form = ref({
  name: '',
  provider: 'deepseek' as string,
  apiKey: '',
  model: '',
})

const rules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  provider: [{ required: true, message: '请选择 Provider', trigger: 'change' }],
  apiKey: [{ required: true, message: '请输入 API Key', trigger: 'blur' }],
  model: [{ required: true, message: '请输入默认模型', trigger: 'blur' }],
}

async function fetchList() {
  loading.value = true
  try {
    list.value = await get<ConfigItem[]>('/v1/configs')
  } finally {
    loading.value = false
  }
}

function showAdd() {
  isEditing.value = false
  editingId.value = null
  form.value = { name: '', provider: 'deepseek', apiKey: '', model: '' }
  dialogVisible.value = true
}

function showEdit(item: ConfigItem) {
  isEditing.value = true
  editingId.value = item.id
  form.value = {
    name: item.name,
    provider: item.provider,
    apiKey: '',
    model: item.model,
  }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (isEditing.value && editingId.value) {
      await put(`/v1/configs/${editingId.value}`, form.value)
    } else {
      await post('/v1/configs', form.value)
    }
    dialogVisible.value = false
    await fetchList()
  } finally {
    saving.value = false
  }
}

async function handleDelete(id: number) {
  try {
    await del(`/v1/configs/${id}`)
    await fetchList()
  } catch {
    // error already handled by request.ts
  }
}

onMounted(fetchList)
</script>

<style scoped>
.settings-page {
  max-width: 960px;
  margin: 0 auto;
  padding: 32px 24px;
}
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}
.page-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}
</style>
