import request from './request'

// 登录，返回 { token, userId, username, role, realName }
export function login(username, password) {
  return request.post('/user/auth/login', { username, password })
}
