import request from '@/utils/request'

/**
 * 获取当前用户的博文图片资源列表
 */
export function getMyPostImages() {
  return request({
    url: '/resource/list/post-images',
    method: 'get',
  })
}

/**
 * 获取当前用户的所有文件资源列表（包括图片和附件）
 */
export function getMyFiles() {
  return request({
    url: '/resource/list/my-files',
    method: 'get',
  })
}

/**
 * 删除图片资源
 */
export function deleteImageResource(id) {
  return request({
    url: `/resource/${id}`,
    method: 'delete',
  })
}

/**
 * 上传文章附件
 */
export function uploadPostFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  
  console.log('🔧 [API] 准备上传文件:', {
    name: file.name,
    size: file.size,
    type: file.type
  })
  
  return request({
    url: '/file/upload/file',
    method: 'post',
    data: formData,
    // 🔥 关键修复：不要手动设置 Content-Type，让浏览器自动添加 boundary
    headers: {}
  })
}

/**
 * 将 Office 文件转换为 HTML（本地预览，无需联网）- 通过 ID
 */
export function convertOfficeToHtml(id) {
  return request({
    url: `/media/files/${id}/convert-to-html`,
    method: 'get'
  })
}

/**
 * 将 Office 文件转换为 HTML（本地预览，无需联网）- 通过文件路径
 */
export function convertOfficeToHtmlByPath(data) {
  return request({
    url: '/media/files/convert-to-html-by-path',
    method: 'post',
    data
  })
}
