<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageMessages, unreadCount, readMessage, readAll, strongRemind } from '../api/notify'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
// readFilter：'all' 全部、0 未读、1 已读
const readFilter = ref('all')
const topOnly = ref(false)
const unread = ref(0)
const strongList = ref([])
const detailVisible = ref(false)
const current = ref(null)

// 后端存的是英文 code，这里映射成中文显示
const typeMap = {
  CREDIT_BAN: '禁约通知',
  CREDIT_VIOLATION: '违约判定',
  TEACHER_AUDIT: '履约审核提醒',
  APPEAL_RESULT: '申诉结果',
  TEACHER_CANCEL: '教师取消预约',
  TEACHER_RESCHEDULE: '教师改期',
  WAITLIST_CONFIRM: '候补待确认',
  RESERVATION_REMIND: '开始前提醒',
  CHECKIN_TIMEOUT_SOON: '签到即将超时',
  WAITLIST_FAILED: '候补未成功',
  ACTIVITY_CLASSROOM_CANCEL: '活动取消通知',
  ACTIVITY_CLASSROOM: '活动教室通知',
  RESERVATION_NO_SHOW: '爽约判定',
  WAITLIST_TIMEOUT: '候补超时',
  MAKEUP_RESULT: '补签结果',
  QA_AUTO_CANCEL: '答疑自动取消',
}

function typeLabel(t) {
  return typeMap[t] || t || '-'
}

function priorityTag(p) {
  return p === 'HIGH' ? { type: 'danger', text: '高' } : { type: 'info', text: '普通' }
}

function fmtTime(s) {
  if (!s) return '-'
  return String(s).replace('T', ' ').slice(0, 19)
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (readFilter.value !== 'all') params.read = readFilter.value
    if (topOnly.value) params.top = true
    const data = await pageMessages(params)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadUnread() {
  unread.value = await unreadCount()
}

async function loadStrong() {
  strongList.value = await strongRemind()
}

async function refresh() {
  await Promise.all([load(), loadUnread(), loadStrong()])
}

async function doRead(row) {
  await readMessage(row.id)
  ElMessage.success('已标记为已读')
  refresh()
}

async function doReadAll() {
  await ElMessageBox.confirm('确定把所有消息都标记为已读吗？', '提示', { type: 'warning' })
  await readAll()
  ElMessage.success('已全部标记为已读')
  refresh()
}

function onFilterChange() {
  page.value = 1
  load()
}

function onPageChange(p) {
  page.value = p
  load()
}

// 只允许站内相对路径跳转，避免外部链接
function safeActionUrl(url) {
  if (!url) return ''
  const s = String(url).trim()
  return s.startsWith('/') && !s.startsWith('//') ? s : ''
}

async function markReadIfNeeded(row) {
  if (row.isRead === 0) {
    await readMessage(row.id)
    row.isRead = 1
    refresh()
  }
}

async function openAction(row) {
  const url = safeActionUrl(row.actionUrl)
  if (!url) return
  detailVisible.value = false
  await markReadIfNeeded(row)
  window.location.href = url
}

async function openDetail(row) {
  current.value = row
  detailVisible.value = true
  await markReadIfNeeded(row)
}

onMounted(refresh)
</script>

<template>
  <div>
    <!-- 登录强提示：优先展示在最上面，带消息内操作入口 -->
    <el-alert
      v-for="item in strongList"
      :key="item.id"
      :title="item.title"
      type="error"
      show-icon
      :closable="false"
      class="strong-item"
    >
      <template #default>
        <div class="strong-body">
          <span>{{ item.content }}</span>
          <el-button
            v-if="safeActionUrl(item.actionUrl)"
            link
            type="primary"
            @click="openAction(item)"
          >
            立即处理
          </el-button>
        </div>
      </template>
    </el-alert>

    <el-card>
      <!-- 工具栏 -->
      <div class="toolbar">
        <div class="filters">
          <el-radio-group v-model="readFilter" @change="onFilterChange">
            <el-radio-button value="all">全部</el-radio-button>
            <el-radio-button :value="0">未读</el-radio-button>
            <el-radio-button :value="1">已读</el-radio-button>
          </el-radio-group>
          <el-checkbox v-model="topOnly" @change="onFilterChange">只看置顶</el-checkbox>
        </div>
        <div class="actions">
          <el-badge :value="unread" :hidden="unread === 0" class="badge">
            <el-button>未读数</el-button>
          </el-badge>
          <el-button type="primary" @click="doReadAll">全部已读</el-button>
        </div>
      </div>

      <!-- 消息表格 -->
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="标题" min-width="220">
          <template #default="{ row }">
            <el-button link type="primary" class="title-link" @click="openDetail(row)">
              <span :class="{ unread: row.isRead === 0 }">{{ row.title }}</span>
            </el-button>
            <el-tag v-if="row.topFlag === 1" size="small" type="warning" class="tag">置顶</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="内容" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">{{ row.content }}</template>
        </el-table-column>
        <el-table-column label="类型" width="140">
          <template #default="{ row }">{{ typeLabel(row.type) }}</template>
        </el-table-column>
        <el-table-column label="优先级" width="90">
          <template #default="{ row }">
            <el-tag :type="priorityTag(row.priority).type" size="small">
              {{ priorityTag(row.priority).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.isRead === 1" type="success" size="small">已读</el-tag>
            <el-tag v-else type="danger" size="small">未读</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.isRead === 0" link type="primary" @click="doRead(row)">
              标记已读
            </el-button>
            <el-button
              v-if="safeActionUrl(row.actionUrl)"
              link
              type="warning"
              @click="openAction(row)"
            >
              去处理
            </el-button>
            <span v-if="row.isRead === 1 && !safeActionUrl(row.actionUrl)" class="done">—</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPageChange"
        />
      </div>
    </el-card>

    <!-- 消息详情弹窗：点标题打开，同时自动标记已读 -->
    <el-dialog v-model="detailVisible" title="消息详情" width="520px">
      <template v-if="current">
        <div class="detail-head">
          <span class="detail-title">{{ current.title }}</span>
          <el-tag v-if="current.topFlag === 1" size="small" type="warning">置顶</el-tag>
        </div>
        <div class="detail-meta">
          类型：{{ typeLabel(current.type) }} · 优先级：{{ priorityTag(current.priority).text }} · 时间：{{ fmtTime(current.createdAt) }}
        </div>
        <div class="detail-content">{{ current.content }}</div>
        <div v-if="safeActionUrl(current.actionUrl)" class="detail-action">
          <el-button type="primary" @click="openAction(current)">去处理</el-button>
        </div>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.strong-item {
  margin-bottom: 12px;
}
.strong-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
}
.title-link {
  padding: 0;
  height: auto;
  vertical-align: baseline;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.filters {
  display: flex;
  align-items: center;
  gap: 20px;
}
.actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.badge {
  margin-right: 0;
}
.unread {
  font-weight: 600;
}
.tag {
  margin-left: 6px;
}
.done {
  color: #c0c4cc;
}
.detail-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.detail-title {
  font-size: 15px;
  font-weight: 600;
}
.detail-meta {
  font-size: 12px;
  color: #909399;
  margin-bottom: 16px;
}
.detail-content {
  line-height: 1.8;
  white-space: pre-wrap;
}
.detail-action {
  margin-top: 20px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
