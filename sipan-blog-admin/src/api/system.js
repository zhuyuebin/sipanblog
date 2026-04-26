import request from '@/utils/request'

// 获取实名认证列表
export function getRealnameList(params) {
  return request({
    url: '/admin/realname/list',
    method: 'get',
    params
  })
}

// 查看完整信息（需要密码验证）
export function viewFullRealnameInfo(id, data) {
  return request({
    url: `/admin/realname/${id}/view-full`,
    method: 'post',
    data
  })
}

// 审核通过
export function approveRealname(id) {
  return request({
    url: `/admin/realname/${id}/audit`,
    method: 'post',
    data: { approved: true }
  })
}

// 审核拒绝
export function rejectRealname(id, data) {
  return request({
    url: `/admin/realname/${id}/audit`,
    method: 'post',
    data
  })
}

// 批量自动校验
export function batchAutoValidate() {
  return request({
    url: '/admin/realname/batch-auto-validate',
    method: 'post'
  })
}

// 批量审核
export function batchAuditRealname(data) {
  return request({
    url: '/admin/realname/batch-audit',
    method: 'post',
    data
  })
}

// 【超级管理员专用】获取所有实名认证列表
export function getAllRealnameList(params) {
  return request({
    url: '/admin/realname/all-list',
    method: 'get',
    params
  })
}

// 【超级管理员专用】查看完整信息（需要密码验证）
export function getFullRealnameInfo(id, params) {
  return request({
    url: `/admin/realname/${id}/full-info`,
    method: 'get',
    params
  })
}

// 获取操作日志列表
export function getOperLogList(params) {
  return request({
    url: '/admin/operlog/list',
    method: 'get',
    params
  })
}

// 获取操作日志详情
export function getOperLogDetail(id) {
  return request({
    url: `/admin/operlog/${id}`,
    method: 'get'
  })
}

// 删除操作日志
export function deleteOperLog(id) {
  return request({
    url: `/admin/operlog/delete/${id}`,
    method: 'delete'
  })
}

// 批量删除操作日志
export function batchDeleteOperLog(ids) {
  return request({
    url: '/admin/operlog/batch-delete',
    method: 'delete',
    data: ids
  })
}

// 导出操作日志
export function exportOperLog(params) {
  return request({
    url: '/admin/operlog/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

// 清空所有操作日志
export function clearAllOperLog() {
  return request({
    url: '/admin/operlog/clear',
    method: 'delete'
  })
}

// 获取通知列表（用户端）
export function getNotificationList(params) {
  return request({
    url: '/notifications/list',
    method: 'get',
    params
  })
}

// 【管理员专用】获取所有通知列表
export function getAllNotifications(params) {
  return request({
    url: '/notifications/admin/all-list',
    method: 'get',
    params
  })
}

// 【管理员专用】发送通知
export function sendNotification(data) {
  return request({
    url: '/notifications/admin/send',
    method: 'post',
    data
  })
}

// 【管理员专用】删除通知
export function adminDeleteNotification(id) {
  return request({
    url: `/notifications/admin/${id}`,
    method: 'delete'
  })
}

// 【管理员专用】批量删除通知
export function adminBatchDeleteNotification(ids) {
  return request({
    url: '/notifications/admin/batch-delete',
    method: 'delete',
    data: ids
  })
}

// 创建通知 (用户端)
export function createNotification(data) {
  return request({
    url: '/notification/create',
    method: 'post',
    data
  })
}

// 删除通知 (用户端)
export function deleteNotification(id) {
  return request({
    url: `/notification/delete/${id}`,
    method: 'delete'
  })
}

// 标记为已读
export function markAsRead(id) {
  return request({
    url: `/notifications/${id}/read`,
    method: 'post'
  })
}

// 批量标记为已读
export function batchMarkAsRead(ids) {
  return request({
    url: '/notifications/batch-read',
    method: 'post',
    data: { notificationIds: ids }
  })
}

// 【管理员专用】批量标记通知为已读
export function adminBatchMarkAsRead(ids) {
  return request({
    url: '/notifications/admin/batch-read',
    method: 'post',
    data: ids
  })
}

// 一键已读所有通知
export function readAllNotifications() {
  return request({
    url: '/notifications/read-all',
    method: 'post'
  })
}

// 获取未读通知列表（精简版）
export function getUnreadNotifications(params) {
  return request({
    url: '/notifications/list',
    method: 'get',
    params
  })
}
