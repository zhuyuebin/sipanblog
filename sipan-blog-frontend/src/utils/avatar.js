/**
 * 头像处理工具函数
 */

// 默认头像（base64 编码的 SVG）
const DEFAULT_AVATAR = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIyMDAiIGhlaWdodD0iMjAwIiB2aWV3Qm94PSIwIDAgMjAwIDIwMCI+PGNpcmNsZSBjeD0iMTAwIiBjeT0iMTAwIiByPSIxMDAiIGZpbGw9IiNlMGUwZTAiLz48Y2lyY2xlIGN4PSIxMDAiIGN5PSI4MCIgcj0iNDAiIGZpbGw9IiNmZmZmZmYiLz48ZWxsaXBzZSBjeD0iMTAwIiBjeT0iMTUwIiByeD0iNjAiIHJ5PSI1MCIgZmlsbD0iI2ZmZmZmZiIvPjxjaXJjbGUgY3g9Ijg1IiBjeT0iNzUiIHI9IjUiIGZpbGw9IiMzMzMiLz48Y2lyY2xlIGN4PSIxMTUiIGN5PSI3NSIgcj0iNSIgZmlsbD0iIzMzMyIvPjxwYXRoIGQ9Ik0gODAgOTAgUSAxMDAgMTA1IDEyMCA5MCIgc3Ryb2tlPSIjMzMzIiBzdHJva2Utd2lkdGg9IjMiIGZpbGw9Im5vbmUiLz48L3N2Zz4='

/**
 * 获取完整的头像 URL
 * @param {string} avatar - 后端返回的头像路径
 * @returns {string} 完整的头像 URL 或默认头像
 */
export function getAvatarUrl(avatar) {
  console.log('🔍 [getAvatarUrl] 输入的 avatar:', avatar)
  
  // 如果没有头像，返回默认头像
  if (!avatar || avatar.trim() === '') {
    console.log('⚠️ [getAvatarUrl] 未提供头像，使用默认头像')
    return DEFAULT_AVATAR
  }
  
  // 如果已经是完整 URL（包含 http 或 https），直接返回
  if (avatar.startsWith('http://') || avatar.startsWith('https://')) {
    console.log('✅ [getAvatarUrl] 已是完整 URL:', avatar)
    return avatar
  }
  
  // 获取 API 基础 URL（生产环境可能需要完整域名）
  const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || ''
  
  // 后端返回的 avatar 应该已经包含 /files/ 前缀
  // 检查是否包含 /files/ 前缀
  if (!avatar.startsWith('/files/')) {
    console.warn('⚠️ [getAvatarUrl] avatar 不包含 /files/ 前缀，自动添加:', avatar)
    avatar = '/files/' + (avatar.startsWith('/') ? avatar.substring(1) : avatar)
  }
  
  // 如果配置了 API 基础 URL，拼接完整路径
  let finalUrl = avatar
  if (apiBaseUrl && !avatar.startsWith(apiBaseUrl)) {
    // 移除 apiBaseUrl 末尾的斜杠，避免双斜杠
    const baseUrl = apiBaseUrl.endsWith('/') ? apiBaseUrl.slice(0, -1) : apiBaseUrl
    finalUrl = baseUrl + avatar
    console.log('🔗 [getAvatarUrl] 拼接 API 基础 URL:', finalUrl)
  }
  
  console.log('✅ [getAvatarUrl] 使用头像路径:', finalUrl)
  return finalUrl
}

/**
 * 获取默认头像
 * @returns {string} 默认头像的 base64 URL
 */
export function getDefaultAvatar() {
  return DEFAULT_AVATAR
}
