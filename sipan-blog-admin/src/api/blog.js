import request from '@/utils/request'

// 获取文章列表
export function getPostList(params) {
  return request({
    url: '/blog/posts',
    method: 'get',
    params
  })
}

// 创建文章
export function createPost(data) {
  return request({
    url: '/blog/post',
    method: 'post',
    data
  })
}

// 更新文章
export function updatePost(id, data) {
  return request({
    url: `/blog/post/${id}`,
    method: 'put',
    data
  })
}

// 删除文章
export function deletePost(id) {
  return request({
    url: `/blog/post/${id}`,
    method: 'delete'
  })
}

// 获取标签列表
export function getTagList(params) {
  return request({
    url: '/blog/tag/list',
    method: 'get',
    params
  })
}

// 创建标签
export function createTag(data) {
  return request({
    url: '/blog/tag',
    method: 'post',
    data
  })
}

// 更新标签
export function updateTag(id, data) {
  return request({
    url: `/blog/tag/${id}`,
    method: 'put',
    data
  })
}

// 删除标签
export function deleteTag(id) {
  return request({
    url: `/blog/tag/${id}`,
    method: 'delete'
  })
}

// 获取评论列表（前端博客页面使用，树形结构）
export function getCommentList(params) {
  return request({
    url: '/blog/comment/list',
    method: 'get',
    params
  })
}

// 获取评论列表（后端管理页面使用，平铺结构）
export function getAdminCommentList(params) {
  return request({
    url: '/blog/comment/admin/list',
    method: 'get',
    params
  })
}

// 审核评论
export function approveComment(id, data) {
  return request({
    url: `/blog/comment/approve/${id}`,
    method: 'post',
    data
  })
}

// 删除评论
export function deleteComment(id) {
  return request({
    url: `/blog/comment/delete/${id}`,
    method: 'delete'
  })
}

// 审核文章（管理员）
export function auditPost(id, data) {
  return request({
    url: `/blog/post/audit/${id}`,
    method: 'post',
    data
  })
}

// 批量审核文章
export function batchAuditPosts(data) {
  return request({
    url: '/blog/post/batch-audit',
    method: 'post',
    data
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
export function reportComment(id, data) {
  return request({
    url: `/blog/comment/report/${id}`,
    method: 'post',
    data
  })
}

// 审核评论（管理员）
export function adminAuditComment(id, data) {
  return request({
    url: `/blog/comment/admin-audit/${id}`,
    method: 'post',
    data
  })
}

// 获取被举报的评论列表
export function getReportedComments(params) {
  return request({
    url: '/blog/comment/reported-list',
    method: 'get',
    params
  })
}

// 获取举报列表
export function getReportList(params) {
  return request({
    url: '/admin/comment-report/list',
    method: 'get',
    params
  })
}

// 获取待审核举报数量
export function getPendingReportCount() {
  return request({
    url: '/admin/comment-report/pending-count',
    method: 'get'
  })
}

// 审核举报
export function auditReport(id, data) {
  return request({
    url: `/admin/comment-report/audit/${id}`,
    method: 'post',
    data
  })
}

// 批量审核举报
export function batchAuditReports(data) {
  return request({
    url: '/admin/comment-report/batch-audit',
    method: 'post',
    data
  })
}

// 获取点赞记录列表（管理端）
export function getLikeRecordList(pageNum, pageSize, targetType, username) {
  const params = {
    pageNum,
    pageSize
  }
  if (targetType !== null && targetType !== undefined) {
    params.targetType = targetType
  }
  if (username) {
    params.username = username
  }
  return request({
    url: '/blog/like/admin/list',
    method: 'get',
    params
  })
}
