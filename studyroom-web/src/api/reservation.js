import request from './request'

// 创建自习座位预约
export function createSeatReservation(data) {
  return request.post('/reservation/seat', data)
}

// 查询预约详情
export function getReservation(id) {
  return request.get(`/reservation/${id}`)
}

// 查询预约详情（批量刷新本机记录时用，失败不弹全局错误）
export function getReservationSilent(id) {
  return request.get(`/reservation/${id}`).catch(() => null)
}

// 取消预约
export function cancelReservation(id, reason) {
  return request.post(`/reservation/${id}/cancel`, reason ? { reason } : {})
}

// 位置签到
export function checkInReservation(id, data) {
  return request.post(`/reservation/${id}/check-in`, data)
}

// 结束使用（early=true 表示提前结束）
export function endReservation(id, early) {
  return request.post(`/reservation/${id}/end`, null, { params: { early } })
}
