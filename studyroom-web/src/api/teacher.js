import request from './request'

// 查看教师资料
export function getTeacherInfo(userId) {
  return request.get(`/user/teacher/info/${userId}`)
}

// 新增或修改教师资料
export function saveTeacherInfo(data) {
  return request.post('/user/teacher/info', data)
}
