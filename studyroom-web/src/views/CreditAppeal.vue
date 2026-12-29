<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { getCreditAccount, listMyAppeals, createAppeal, auditAppeal } from '../api/credit'

const auth = useAuthStore()
const studentId = computed(() => auth.user?.userId)

const loading = ref(false)
const account = ref(null)
const appeals = ref([])

const statusMap = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  AUTO_APPROVED: { label: '超时自动通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
}

function statusTag(s) {
  return statusMap[s] || { label: s || '-', type: 'info' }
}

function fmtTime(s) {
  if (!s) return '-'
  return String(s).replace('T', ' ').slice(0, 19)
}

async function load() {
  if (!studentId.value) return
  loading.value = true
  try {
    const [acc, list] = await Promise.all([
      getCreditAccount(studentId.value),
      listMyAppeals(),
    ])
    account.value = acc
    appeals.value = list || []
  } finally {
    loading.value = false
  }
}

// 发起申诉
const appealVisible = ref(false)
const appealSaving = ref(false)
const appealForm = reactive({ violationId: null, reason: '' })
const appealRules = {
  violationId: [{ required: true, message: '请输入违约记录编号', trigger: 'blur' }],
  reason: [{ required: true, message: '请输入申诉理由', trigger: 'blur' }],
}
const appealFormRef = ref()

function openAppeal() {
  Object.assign(appealForm, { violationId: null, reason: '' })
  appealVisible.value = true
}

async function onAppeal() {
  await appealFormRef.value.validate()
  appealSaving.value = true
  try {
    await createAppeal({ violationId: Number(appealForm.violationId), reason: appealForm.reason })
    ElMessage.success('申诉已提交，请等待审核')
    appealVisible.value = false
    load()
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    appealSaving.value = false
  }
}

// 申诉审核（后端暂未做角色限制，演示时可直接审核）
const auditVisible = ref(false)
const auditSaving = ref(false)
const auditForm = reactive({ id: null, approved: true, comment: '' })
const auditFormRef = ref()

function openAudit(row) {
  Object.assign(auditForm, { id: row.id, approved: true, comment: '' })
  auditVisible.value = true
}

async function onAudit() {
  await auditFormRef.value.validate()
  auditSaving.value = true
  try {
    await auditAppeal(auditForm.id, {
      approved: auditForm.approved,
      comment: auditForm.comment,
      auditorId: studentId.value,
    })
    ElMessage.success(auditForm.approved ? '已通过申诉' : '已驳回申诉')
    auditVisible.value = false
    load()
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    auditSaving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <!-- 信誉账户 -->
    <el-card v-loading="loading" class="block">
      <template #header>
        <div class="toolbar">
          <span class="card-title">我的信誉账户</span>
          <el-button link type="primary" @click="load">刷新</el-button>
        </div>
      </template>
      <el-row :gutter="16">
        <el-col :span="6">
          <div class="stat">
            <div class="label">当前信誉分</div>
            <div class="value" :class="account?.score < 60 ? 'danger' : 'primary'">
              {{ account?.score ?? '-' }}
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat">
            <div class="label">禁约状态</div>
            <div class="value">
              <el-tag v-if="account" :type="account.banned ? 'danger' : 'success'" size="small">
                {{ account.banned ? '禁约中' : '正常' }}
              </el-tag>
              <span v-else>-</span>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat">
            <div class="label">禁约截止时间</div>
            <div class="value small">{{ fmtTime(account?.banUntil) }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat">
            <div class="label">连续履约次数</div>
            <div class="value">{{ account?.consecutiveFulfillment ?? '-' }}</div>
          </div>
        </el-col>
      </el-row>
      <div class="hint" style="margin-top: 12px">
        分数低于禁约阈值时会被限制预约；申诉通过后相应扣分会自动撤销。
      </div>
    </el-card>

    <!-- 我的申诉 -->
    <el-card class="block">
      <div class="toolbar">
        <span class="hint">违约后 24 小时内可申诉，每月有次数上限；审核接口当前未做角色限制，便于演示</span>
        <el-button type="primary" @click="openAppeal">发起申诉</el-button>
      </div>

      <el-table v-loading="loading" :data="appeals" style="width: 100%">
        <el-table-column prop="id" label="编号" width="80" />
        <el-table-column prop="violationId" label="违约记录" width="100" />
        <el-table-column prop="reservationId" label="关联预约" width="100" />
        <el-table-column prop="reason" label="申诉理由" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status).type" size="small">
              {{ statusTag(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditComment" label="审核意见" min-width="180" show-overflow-tooltip />
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="审核时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.auditedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" link type="primary" @click="openAudit(row)">
              审核
            </el-button>
            <span v-else class="done">—</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && appeals.length === 0" description="暂无申诉记录" />
    </el-card>

    <!-- 发起申诉 -->
    <el-dialog v-model="appealVisible" title="发起申诉" width="500px">
      <el-form ref="appealFormRef" :model="appealForm" :rules="appealRules" label-width="100px">
        <el-form-item label="违约记录编号" prop="violationId">
          <el-input-number
            v-model="appealForm.violationId"
            :min="1"
            placeholder="违约记录 ID"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="申诉理由" prop="reason">
          <el-input
            v-model="appealForm.reason"
            type="textarea"
            :rows="4"
            placeholder="请说明申诉原因，如已按时签到、系统定位异常等"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealVisible = false">取消</el-button>
        <el-button type="primary" :loading="appealSaving" @click="onAppeal">提交申诉</el-button>
      </template>
    </el-dialog>

    <!-- 审核申诉 -->
    <el-dialog v-model="auditVisible" title="审核申诉" width="500px">
      <el-form ref="auditFormRef" :model="auditForm" label-width="100px">
        <el-form-item label="审核结果">
          <el-radio-group v-model="auditForm.approved">
            <el-radio :value="true">通过（撤销扣分）</el-radio>
            <el-radio :value="false">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input
            v-model="auditForm.comment"
            type="textarea"
            :rows="3"
            placeholder="填写审核说明，驳回时会通知学生"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditSaving" @click="onAudit">确认审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.card-title {
  font-size: 15px;
  font-weight: 600;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.stat {
  background: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 16px;
  text-align: center;
}
.label {
  color: #909399;
  font-size: 13px;
  margin-bottom: 10px;
}
.value {
  font-size: 24px;
  font-weight: 600;
}
.value.small {
  font-size: 15px;
  line-height: 34px;
}
.value.primary {
  color: #409eff;
}
.value.danger {
  color: #f56c6c;
}
.hint {
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
}
.done {
  color: #c0c4cc;
}
</style>
