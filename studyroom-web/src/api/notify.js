import request from './request'

// 站内信分页列表
export function pageMessages(params) {
  return request.get('/notify/messages', { params })
}

// 未读数量
export function unreadCount() {
  return request.get('/notify/messages/unread-count')
}

// 标记单条已读
export function readMessage(id) {
  return request.post(`/notify/messages/${id}/read`)
}

// 全部标记已读
export function readAll() {
  return request.post('/notify/messages/read-all')
}

// 登录强提示列表
export function strongRemind() {
  return request.get('/notify/strong-remind')
}

// 模板列表
export function listTemplates() {
  return request.get('/notify/template/list')
}

// 新增/修改模板（有 id 是修改，没 id 是新增）
export function saveTemplate(template) {
  return request.post('/notify/template/save', template)
}

// 启用/停用模板 status：1 启用，0 停用
export function updateTemplateStatus(id, status) {
  return request.post(`/notify/template/${id}/status`, null, { params: { status } })
}
