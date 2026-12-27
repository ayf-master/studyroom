<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listTemplates, saveTemplate, updateTemplateStatus } from '../api/notify'

const loading = ref(false)
const list = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref()

const form = reactive({
  id: null,
  code: '',
  name: '',
  type: '',
  priority: 'NORMAL',
  title: '',
  content: '',
  actionUrl: '',
})

const rules = {
  code: [{ required: true, message: '请输入模板编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
  title: [{ required: true, message: '请输入标题模板', trigger: 'blur' }],
  content: [{ required: true, message: '请输入正文模板', trigger: 'blur' }],
}

async function load() {
  loading.value = true
  try {
    list.value = await listTemplates()
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, {
    id: null,
    code: '',
    name: '',
    type: '',
    priority: 'NORMAL',
    title: '',
    content: '',
    actionUrl: '',
  })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    code: row.code,
    name: row.name,
    type: row.type,
    priority: row.priority || 'NORMAL',
    title: row.title,
    content: row.content,
    actionUrl: row.actionUrl,
  })
  dialogVisible.value = true
}

async function onSubmit() {
  await formRef.value.validate()
  saving.value = true
  try {
    await saveTemplate({ ...form })
    ElMessage.success(form.id ? '修改成功' : '新增成功')
    dialogVisible.value = false
    load()
  } catch (e) {
    // 错误提示已在拦截器里统一弹出
  } finally {
    saving.value = false
  }
}

async function onToggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  const text = next === 1 ? '启用' : '停用'
  await ElMessageBox.confirm(`确定${text}模板「${row.name}」吗？`, '提示', { type: 'warning' })
  await updateTemplateStatus(row.id, next)
  ElMessage.success(`已${text}`)
  load()
}
</script>

<template>
  <el-card>
    <div class="toolbar">
      <span class="hint">占位符用 {参数名} 表示，发送时会替换成实际内容</span>
      <el-button type="primary" @click="openAdd">新增模板</el-button>
    </div>

    <el-table v-loading="loading" :data="list" style="width: 100%">
      <el-table-column prop="code" label="编号" width="180" />
      <el-table-column prop="name" label="名称" width="160" />
      <el-table-column prop="type" label="类型" width="180" />
      <el-table-column label="优先级" width="90">
        <template #default="{ row }">
          <el-tag :type="row.priority === 'HIGH' ? 'danger' : 'info'" size="small">
            {{ row.priority === 'HIGH' ? '高' : '普通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题模板" min-width="180" show-overflow-tooltip />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button
            link
            :type="row.status === 1 ? 'danger' : 'success'"
            @click="onToggleStatus(row)"
          >
            {{ row.status === 1 ? '停用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <!-- 新增/编辑弹窗 -->
  <el-dialog
    v-model="dialogVisible"
    :title="form.id ? '编辑模板' : '新增模板'"
    width="560px"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="模板编号" prop="code">
        <el-input v-model="form.code" placeholder="如 ACTIVITY_CLASSROOM" />
      </el-form-item>
      <el-form-item label="模板名称" prop="name">
        <el-input v-model="form.name" placeholder="如 活动教室通知" />
      </el-form-item>
      <el-form-item label="消息类型">
        <el-input v-model="form.type" placeholder="消息类型，可填英文 code" />
      </el-form-item>
      <el-form-item label="优先级">
        <el-radio-group v-model="form.priority">
          <el-radio value="NORMAL">普通</el-radio>
          <el-radio value="HIGH">高（置顶 + 强提示）</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="标题模板" prop="title">
        <el-input v-model="form.title" placeholder="如 活动「{activityName}」通知" />
      </el-form-item>
      <el-form-item label="正文模板" prop="content">
        <el-input v-model="form.content" type="textarea" :rows="4" placeholder="正文，可含 {xxx} 占位符" />
      </el-form-item>
      <el-form-item label="跳转链接">
        <el-input v-model="form.actionUrl" placeholder="可选，跳转链接模板" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="onSubmit">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.hint {
  color: #909399;
  font-size: 13px;
}
</style>
