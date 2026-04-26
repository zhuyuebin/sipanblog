import request from '@/utils/request'

// 获取未读通知数量
export function getUnreadCount() {
  return request({
    url: '/notifications/unread-count',
    method: 'get',
  })
}

// 获取通知列表
export function getNotifications(params = {}) {
  return request({
    url: '/notifications/list',
    method: 'get',
    params,
  })
}

// 标记通知为已读
export function markAsRead(id) {
  return request({
    url: `/notifications/${id}/read`,
    method: 'post',
  })
}

// 批量标记为已读
export function batchMarkAsRead(notificationIds) {
  return request({
    url: '/notifications/batch-read',
    method: 'post',
    data: { notificationIds },
  })
}

// 一键已读所有通知
export function readAll() {
  return request({
    url: '/notifications/read-all',
    method: 'post',
  })
}

// 删除通知
export function deleteNotification(id) {
  return request({
    url: `/notifications/${id}`,
    method: 'delete',
  })
}
