import request from '@/utils/request'

// 获取博文列表
export function getBlogPosts(params) {
  return request({
    url: '/blog/posts',
    method: 'get',
    params,
  })
}

// 获取博文详情
export function getBlogPost(postId) {
  return request({
    url: `/blog/post/${postId}`,
    method: 'get',
  })
}

// 发布博文
export function createBlogPost(data) {
  return request({
    url: '/blog/post',
    method: 'post',
    data,
  })
}

// 更新博文
export function updateBlogPost(postId, data) {
  return request({
    url: `/blog/post/${postId}`,
    method: 'put',
    data,
  })
}

// 删除博文
export function deleteBlogPost(postId) {
  return request({
    url: `/blog/post/${postId}`,
    method: 'delete',
  })
}

// 获取用户的博文列表
export function getUserPosts(userId, params) {
  return request({
    url: `/blog/user/${userId}/posts`,
    method: 'get',
    params,
  })
}

// 获取所有标签列表
export function getAllTags() {
  return request({
    url: '/blog/tag/all',
    method: 'get',
  })
}

// 搜索标签（模糊查询）
export function searchTags(keyword) {
  return request({
    url: '/blog/tag/search',
    method: 'get',
    params: { keyword },
  })
}

// 创建标签
export function createTag(data) {
  return request({
    url: '/blog/tag',
    method: 'post',
    data,
  })
}

// 切换点赞状态（点赞/取消点赞）
export function toggleLike(targetType, targetId) {
  return request({
    url: '/blog/like/toggle',
    method: 'post',
    params: {
      targetType,
      targetId,
    },
  })
}

// 获取点赞数量
export function getLikeCount(targetType, targetId) {
  return request({
    url: '/blog/like/count',
    method: 'get',
    params: {
      targetType,
      targetId,
    },
  })
}

// 检查是否已点赞
export function checkIsLiked(targetType, targetId) {
  return request({
    url: '/blog/like/is-liked',
    method: 'get',
    params: {
      targetType,
      targetId,
    },
  })
}

// 上传博文图片
export function uploadPostImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  console.log('📤 [API] 开始上传图片:', file.name, '大小:', (file.size / 1024).toFixed(2) + 'KB')
  return request({
    url: '/file/upload/post',  // 🔥 修复：去掉 /api 前缀，因为 request 的 baseURL 已经是 /api
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  }).then(response => {
    console.log('📥 [API] 图片上传响应:', response)
    return response
  }).catch(error => {
    console.error('❌ [API] 图片上传失败:', error)
    throw error
  })
}

// 获取个性化推荐文章列表
export function getRecommendations(limit = 10) {
  return request({
    url: '/blog/recommend',
    method: 'get',
    params: { limit },
  })
}
