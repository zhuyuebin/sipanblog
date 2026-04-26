// user.js
import request from '@/utils/request'

// 获取当前用户信息
export function getCurrentUser() {
  return request({
    url: '/admin/user/current',
    method: 'get',
  })
}

// 更新用户资料
export function updateUserProfile(data) {
  return request({
    url: '/admin/user/profile',
    method: 'put',
    data,
  })
}

// 修改密码
export function changePassword(data) {
  return request({
    url: '/admin/user/change-password',
    method: 'post',
    data,
  })
}

// 上传头像
export function uploadAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/api/file/upload',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 获取用户文章列表
export function getUserPosts(userId, params) {
  return request({
    url: `/api/blog/post/${userId}/list`,
    method: 'get',
    params
  })
}