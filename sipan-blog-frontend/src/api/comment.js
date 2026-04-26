import request from '@/utils/request'

// 获取评论列表
export function getComments(params = {}) {
  return request({
    url: '/blog/comment/list',
    method: 'get',
    params,
  })
}

// 发表评论
export function createComment(data) {
  return request({
    url: '/blog/comment',
    method: 'post',
    params: data,  // 使用 params 而不是 data，因为后端使用@RequestParam
  })
}

// 回复评论
export function replyComment(parentId, content) {
  return request({
    url: '/blog/comment/reply',
    method: 'post',
    params: { parentId, content },
  })
}

// 举报评论
export function reportComment(commentId, reason) {
  return request({
    url: `/blog/comment/report/${commentId}`,
    method: 'post',
    data: { reason },
  })
}

// 删除评论
export function deleteComment(commentId) {
  return request({
    url: `/blog/comment/delete/${commentId}`,
    method: 'delete',
  })
}

// 管理员审核评论
export function adminAuditComment(commentId, auditStatus, reason) {
  return request({
    url: `/blog/comment/admin-audit/${commentId}`,
    method: 'post',
    data: { auditStatus, reason },
  })
}

// 切换评论点赞状态
export function toggleCommentLike(commentId) {
  return request({
    url: '/blog/like/toggle',
    method: 'post',
    params: {
      targetType: 2, // 2-评论
      targetId: commentId,
    },
  })
}

// 检查评论是否已点赞
export function checkIsCommentLiked(commentId) {
  return request({
    url: '/blog/like/is-liked',
    method: 'get',
    params: {
      targetType: 2, // 2-评论
      targetId: commentId,
    },
  })
}
