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

// 后端存的是英文 code，这里映射成中文显示
const typeMap = {
  CREDIT_BAN: '禁约通知',
  CREDIT_VIOLATION: '违约判定',
  TEACHER_AUDIT: '履约审核提醒',
  APPEAL_RESULT: '申诉结果',
  TEACHER_CANCEL: '教师取消预约',
  TEACHER_RESCHEDULE: '教师改期',
  WAITLIST_AVAILABLE: '候补成功',
  ACTIVITY_CLASSROOM_CANCEL: '活动取消通知',
  ACTIVITY_CLASSROOM: '活动教室通知',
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

onMounted(refresh)
</script>

<template>
  <div>
    <!-- 登录强提示：优先展示在最上面 -->
    <el-alert
      v-for="item in strongList"
      :key="item.id"
      :title="item.title"
      :description="item.content"
      type="error"
      show-icon
      :closable="false"
      class="strong-item"
    />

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
            <span :class="{ unread: row.isRead === 0 }">{{ row.title }}</span>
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
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.isRead === 0" link type="primary" @click="doRead(row)">
              标记已读
            </el-button>
            <span v-else class="done">—</span>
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
  </div>
</template>

<style scoped>
.strong-item {
  margin-bottom: 12px;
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
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
