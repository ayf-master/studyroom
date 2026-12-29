<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createSeatReservation,
  getReservation,
  getReservationSilent,
  cancelReservation,
  checkInReservation,
  endReservation,
} from '../api/reservation'

const STORAGE_KEY = 'studyroom_reservation_ids'

// 教室、座位取自 docs/sql/reservation_seed.sql；后端提供列表接口后可改为动态加载
const classrooms = [{ id: 1, name: 'A101 智慧教室', latitude: 30.23, longitude: 120.14 }]
const seats = [
  { id: 101, no: 'A-01' },
  { id: 102, no: 'A-02' },
  { id: 103, no: 'A-03' },
]

// 生成 30 分钟时段选项（08:00 - 22:00）
const slots = []
for (let h = 8; h <= 21; h++) {
  for (const m of [0, 30]) {
    const hh = String(h).padStart(2, '0')
    const mm = String(m).padStart(2, '0')
    slots.push(`${hh}:${mm}:00`)
  }
}
slots.push('22:00:00')

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const formRef = ref()
const creating = ref(false)
const form = reactive({
  classroomId: 1,
  seatId: 101,
  date: today(),
  startTime: '10:00:00',
  endTime: '11:00:00',
})

const rules = {
  classroomId: [{ required: true, message: '请选择教室', trigger: 'change' }],
  seatId: [{ required: true, message: '请选择座位', trigger: 'change' }],
  date: [{ required: true, message: '请选择日期', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
}

const startTimeOptions = computed(() => slots.slice(0, -1))
const endTimeOptions = computed(() => slots.filter((s) => s > form.startTime))

// 我的预约：后端暂无列表接口，这里按本机保存的 ID 逐条查实时状态，也支持手动输入 ID
const loading = ref(false)
const list = ref([])
const queryId = ref('')

const statusMap = {
  PENDING_CHECKIN: { label: '待签到', type: 'warning' },
  IN_USE: { label: '使用中', type: 'primary' },
  COMPLETED: { label: '已完成', type: 'success' },
  ENDED_EARLY: { label: '提前结束', type: 'info' },
  CANCELLED: { label: '已取消', type: 'info' },
  NO_SHOW: { label: '已爽约', type: 'danger' },
}

function statusTag(s) {
  return statusMap[s] || { label: s || '-', type: 'info' }
}

function storedIds() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    const arr = raw ? JSON.parse(raw) : []
    return Array.isArray(arr) ? arr : []
  } catch {
    return []
  }
}

function saveId(id) {
  const ids = storedIds()
  if (!ids.includes(id)) {
    ids.unshift(id)
    localStorage.setItem(STORAGE_KEY, JSON.stringify(ids))
  }
}

async function load() {
  const ids = storedIds()
  loading.value = true
  try {
    const result = await Promise.all(ids.map((id) => getReservationSilent(id)))
    list.value = result.filter(Boolean)
  } finally {
    loading.value = false
  }
}

async function onCreate() {
  await formRef.value.validate()
  if (form.startTime >= form.endTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  creating.value = true
  try {
    const data = await createSeatReservation({ ...form })
    saveId(data.id)
    ElMessage.success(`预约成功，预约编号 ${data.id}`)
    await load()
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    creating.value = false
  }
}

async function onQuery() {
  const id = Number(queryId.value)
  if (!id) {
    ElMessage.warning('请输入预约编号')
    return
  }
  try {
    const data = await getReservation(id)
    const idx = list.value.findIndex((r) => r.id === data.id)
    if (idx >= 0) list.value.splice(idx, 1, data)
    else list.value.unshift(data)
    saveId(data.id)
    ElMessage.success('查询成功')
  } catch {
    // 错误提示已在拦截器里统一弹出
  }
}

// 签到弹窗
const checkInVisible = ref(false)
const checkInSaving = ref(false)
const checkInForm = reactive({ id: null, latitude: 30.23, longitude: 120.14, accuracy: 10 })

function openCheckIn(row) {
  Object.assign(checkInForm, {
    id: row.id,
    latitude: form.classroomId === 1 ? 30.23 : 30.23,
    longitude: 120.14,
    accuracy: 10,
  })
  checkInVisible.value = true
}

function locate() {
  if (!navigator.geolocation) {
    ElMessage.warning('当前浏览器不支持定位，请手动填写坐标')
    return
  }
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      checkInForm.latitude = Number(pos.coords.latitude.toFixed(7))
      checkInForm.longitude = Number(pos.coords.longitude.toFixed(7))
      checkInForm.accuracy = Number((pos.coords.accuracy || 0).toFixed(1))
      ElMessage.success('已获取当前位置')
    },
    () => ElMessage.warning('获取定位失败，请手动填写坐标'),
    { enableHighAccuracy: true, timeout: 8000 },
  )
}

async function onCheckIn() {
  checkInSaving.value = true
  try {
    await checkInReservation(checkInForm.id, {
      latitude: checkInForm.latitude,
      longitude: checkInForm.longitude,
      accuracy: checkInForm.accuracy,
    })
    ElMessage.success('签到成功')
    checkInVisible.value = false
    load()
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    checkInSaving.value = false
  }
}

// 取消弹窗
const cancelVisible = ref(false)
const cancelSaving = ref(false)
const cancelForm = reactive({ id: null, reason: '' })

function openCancel(row) {
  Object.assign(cancelForm, { id: row.id, reason: '' })
  cancelVisible.value = true
}

async function onCancel() {
  cancelSaving.value = true
  try {
    await cancelReservation(cancelForm.id, cancelForm.reason)
    ElMessage.success('已取消预约')
    cancelVisible.value = false
    load()
  } catch {
    // 错误提示已在拦截器里统一弹出
  } finally {
    cancelSaving.value = false
  }
}

async function onEnd(row, early) {
  await ElMessageBox.confirm(
    early ? '确定提前结束本次使用吗？' : '确定结束本次使用吗？',
    '提示',
    { type: 'warning' },
  )
  await endReservation(row.id, early)
  ElMessage.success(early ? '已提前结束' : '已结束使用')
  load()
}

// 详情弹窗
const detailVisible = ref(false)
const current = ref(null)

function openDetail(row) {
  current.value = row
  detailVisible.value = true
}

function fmtTime(s) {
  if (!s) return '-'
  return String(s).replace('T', ' ').slice(0, 19)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <!-- 发起预约 -->
    <el-card class="block">
      <template #header>
        <div class="card-title">发起座位预约</div>
      </template>
      <el-form ref="formRef" :model="form" :rules="rules" inline>
        <el-form-item label="教室" prop="classroomId">
          <el-select v-model="form.classroomId" style="width: 170px">
            <el-option v-for="c in classrooms" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="座位" prop="seatId">
          <el-select v-model="form.seatId" style="width: 120px">
            <el-option v-for="s in seats" :key="s.id" :label="s.no" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期" prop="date">
          <el-date-picker
            v-model="form.date"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 150px"
          />
        </el-form-item>
        <el-form-item label="开始" prop="startTime">
          <el-select v-model="form.startTime" style="width: 120px">
            <el-option v-for="t in startTimeOptions" :key="t" :label="t.slice(0, 5)" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="结束" prop="endTime">
          <el-select v-model="form.endTime" style="width: 120px">
            <el-option v-for="t in endTimeOptions" :key="t" :label="t.slice(0, 5)" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="creating" @click="onCreate">提交预约</el-button>
        </el-form-item>
      </el-form>
      <div class="hint">
        时段按 30 分钟划分子区间；签到窗口为开始前 5 分钟至开始后 15 分钟，开始前 30 分钟内可免费取消。
        教室与座位数据来自初始化 SQL，待后端提供列表接口后可改为动态加载。
      </div>
    </el-card>

    <!-- 我的预约 -->
    <el-card class="block">
      <div class="toolbar">
        <span class="hint">后端暂无「我的预约」列表接口，这里展示本机创建过的预约并实时查询状态，也可按编号查找</span>
        <div class="actions">
          <el-input v-model="queryId" placeholder="输入预约编号" clearable style="width: 160px" />
          <el-button @click="onQuery">查询</el-button>
          <el-button @click="load">刷新</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column prop="id" label="编号" width="90" />
        <el-table-column label="教室 / 座位" width="170">
          <template #default="{ row }">
            {{ classrooms.find((c) => c.id === row.classroomId)?.name || row.classroomId }}
            / {{ seats.find((s) => s.id === row.seatId)?.no || row.seatId }}
          </template>
        </el-table-column>
        <el-table-column prop="reservationDate" label="日期" width="120" />
        <el-table-column label="时段" width="130">
          <template #default="{ row }">
            {{ String(row.startTime || '').slice(0, 5) }} - {{ String(row.endTime || '').slice(0, 5) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status).type" size="small">
              {{ statusTag(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="签到时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.checkInAt) }}</template>
        </el-table-column>
        <el-table-column label="取消扣分" width="100">
          <template #default="{ row }">{{ row.cancelPenaltyPoints ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 'PENDING_CHECKIN'"
              link
              type="success"
              @click="openCheckIn(row)"
            >
              签到
            </el-button>
            <el-button
              v-if="row.status === 'PENDING_CHECKIN'"
              link
              type="danger"
              @click="openCancel(row)"
            >
              取消
            </el-button>
            <template v-if="row.status === 'IN_USE'">
              <el-button link type="primary" @click="onEnd(row, false)">结束</el-button>
              <el-button link type="warning" @click="onEnd(row, true)">提前结束</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && list.length === 0" description="暂无预约记录，先在上方发起一次预约吧" />
    </el-card>

    <!-- 位置签到 -->
    <el-dialog v-model="checkInVisible" title="位置签到" width="480px">
      <div class="hint" style="margin-bottom: 12px">
        后端校验定位精度不超过 100 米，且需在教室半径范围内。演示可直接使用教室默认坐标，真实场景请点「获取当前位置」。
      </div>
      <el-form :model="checkInForm" label-width="80px">
        <el-form-item label="纬度">
          <el-input-number v-model="checkInForm.latitude" :precision="7" :step="0.0001" style="width: 100%" />
        </el-form-item>
        <el-form-item label="经度">
          <el-input-number v-model="checkInForm.longitude" :precision="7" :step="0.0001" style="width: 100%" />
        </el-form-item>
        <el-form-item label="精度(米)">
          <el-input-number v-model="checkInForm.accuracy" :min="1" :max="500" style="width: 100%" />
        </el-form-item>
        <el-form-item>
          <el-button @click="locate">获取当前位置</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkInVisible = false">取消</el-button>
        <el-button type="primary" :loading="checkInSaving" @click="onCheckIn">确认签到</el-button>
      </template>
    </el-dialog>

    <!-- 取消预约 -->
    <el-dialog v-model="cancelVisible" title="取消预约" width="460px">
      <el-form :model="cancelForm" label-width="80px">
        <el-form-item label="取消原因">
          <el-input v-model="cancelForm.reason" type="textarea" :rows="3" placeholder="可选，填写后便于后续核对" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelVisible = false">再想想</el-button>
        <el-button type="danger" :loading="cancelSaving" @click="onCancel">确认取消</el-button>
      </template>
    </el-dialog>

    <!-- 预约详情 -->
    <el-dialog v-model="detailVisible" title="预约详情" width="520px">
      <el-descriptions v-if="current" :column="2" border>
        <el-descriptions-item label="预约编号">{{ current.id }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusTag(current.status).label }}</el-descriptions-item>
        <el-descriptions-item label="用户 ID">{{ current.userId }}</el-descriptions-item>
        <el-descriptions-item label="预约类型">{{ current.type }}</el-descriptions-item>
        <el-descriptions-item label="教室 ID">{{ current.classroomId }}</el-descriptions-item>
        <el-descriptions-item label="座位 ID">{{ current.seatId }}</el-descriptions-item>
        <el-descriptions-item label="日期">{{ current.reservationDate }}</el-descriptions-item>
        <el-descriptions-item label="时段">
          {{ String(current.startTime || '').slice(0, 5) }} - {{ String(current.endTime || '').slice(0, 5) }}
        </el-descriptions-item>
        <el-descriptions-item label="签到时间">{{ fmtTime(current.checkInAt) }}</el-descriptions-item>
        <el-descriptions-item label="取消时间">{{ fmtTime(current.cancelAt) }}</el-descriptions-item>
        <el-descriptions-item label="取消扣分">{{ current.cancelPenaltyPoints ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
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
  margin-bottom: 16px;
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
</style>
