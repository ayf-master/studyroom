<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { getTeacherInfo, saveTeacherInfo } from '../api/teacher'

const auth = useAuthStore()

const queryUserId = ref(auth.user?.userId || null)
const loading = ref(false)
const saving = ref(false)
const formRef = ref()

const form = reactive({
  userId: auth.user?.userId || null,
  title: '',
  department: '',
  office: '',
  intro: '',
})

const rules = {
  userId: [{ required: true, message: '请输入用户 ID', trigger: 'blur' }],
}

function applyInfo(data) {
  Object.assign(form, {
    userId: data?.userId ?? queryUserId.value,
    title: data?.title || '',
    department: data?.department || '',
    office: data?.office || '',
    intro: data?.intro || '',
  })
}

async function onQuery() {
  if (!queryUserId.value) {
    ElMessage.warning('请输入要查询的用户 ID')
    return
  }
  loading.value = true
  try {
    const data = await getTeacherInfo(queryUserId.value)
    if (data) {
      applyInfo(data)
      ElMessage.success('已加载教师资料')
    } else {
      applyInfo(null)
      ElMessage.info('该用户暂无教师资料，可填写后保存')
    }
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    loading.value = false
  }
}

async function onSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    const data = await saveTeacherInfo({ ...form })
    applyInfo(data)
    ElMessage.success('保存成功')
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-title">教师资料</div>
    </template>

    <div class="toolbar">
      <span class="hint">教师可维护自己的职称、院系、办公室与简介；输入其他教师的用户 ID 也可查看其资料</span>
      <div class="actions">
        <el-input-number v-model="queryUserId" :min="1" controls-position="right" style="width: 120px" />
        <el-button :loading="loading" @click="onQuery">查询</el-button>
      </div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="info-form">
      <el-form-item label="用户 ID" prop="userId">
        <el-input-number v-model="form.userId" :min="1" style="width: 180px" />
      </el-form-item>
      <el-form-item label="职称">
        <el-input v-model="form.title" placeholder="如 副教授" />
      </el-form-item>
      <el-form-item label="院系">
        <el-input v-model="form.department" placeholder="如 计算机科学与技术学院" />
      </el-form-item>
      <el-form-item label="办公室">
        <el-input v-model="form.office" placeholder="如 信息楼 A-305" />
      </el-form-item>
      <el-form-item label="个人简介">
        <el-input v-model="form.intro" type="textarea" :rows="4" placeholder="研究方向、答疑安排等" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="onSave">保存资料</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<style scoped>
.card-title {
  font-size: 15px;
  font-weight: 600;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}
.actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.hint {
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
}
.info-form {
  max-width: 620px;
}
</style>
