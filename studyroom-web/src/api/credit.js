import request from './request'

// 查询信誉账户（分数、禁约状态、连续履约次数）
export function getCreditAccount(studentId) {
  return request.get(`/credit/account/${studentId}`)
}

// 我的申诉列表
export function listMyAppeals() {
  return request.get('/credit/appeal/my')
}

// 发起申诉（violationId 为违约记录 ID）
export function createAppeal(data) {
  return request.post('/credit/appeal', data)
}

// 审核申诉（approved：true 通过 / false 驳回）
export function auditAppeal(id, data) {
  return request.post(`/credit/appeal/${id}/audit`, data)
}
