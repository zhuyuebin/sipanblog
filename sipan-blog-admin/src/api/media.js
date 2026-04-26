import request from '@/utils/request'

/**
 * 获取图片资源列表
 */
export function getImageList(params) {
  return request({
    url: '/media/images',
    method: 'get',
    params
  })
}

/**
 * 获取图片资源详情
 */
export function getImageDetail(id) {
  return request({
    url: `/media/images/${id}`,
    method: 'get'
  })
}

/**
 * 删除图片资源
 */
export function deleteImage(id) {
  return request({
    url: `/media/images/${id}`,
    method: 'delete'
  })
}

/**
 * 批量删除图片资源
 */
export function batchDeleteImages(ids) {
  return request({
    url: '/media/images/batch-delete',
    method: 'post',
    data: ids
  })
}

/**
 * 获取图片资源统计信息
 */
export function getMediaStatistics() {
  return request({
    url: '/media/statistics',
    method: 'get'
  })
}

/**
 * 审核资源（通过/拒绝）
 */
export function auditResource(resourceId, data) {
  return request({
    url: `/media/audit/${resourceId}`,
    method: 'post',
    data
  })
}

/**
 * 批量审核资源
 */
export function batchAuditResources(data) {
  return request({
    url: '/media/audit/batch',
    method: 'post',
    data
  })
}

/**
 * 获取文件资源列表
 */
export function getFileList(params) {
  return request({
    url: '/media/files',
    method: 'get',
    params
  })
}

/**
 * 获取文件资源详情
 */
export function getFileDetail(id) {
  return request({
    url: `/media/files/${id}`,
    method: 'get'
  })
}

/**
 * 获取文件预览信息
 */
export function getFilePreviewInfo(id) {
  return request({
    url: `/media/files/${id}/preview`,
    method: 'get'
  })
}

/**
 * 将 Office 文件转换为 HTML（本地预览，无需联网）
 */
export function convertOfficeToHtml(id) {
  return request({
    url: `/media/files/${id}/convert-to-html`,
    method: 'get'
  })
}

/**
 * 删除文件资源
 */
export function deleteFile(id) {
  return request({
    url: `/media/files/${id}`,
    method: 'delete'
  })
}

/**
 * 批量删除文件资源
 */
export function batchDeleteFiles(ids) {
  return request({
    url: '/media/files/batch-delete',
    method: 'post',
    data: ids
  })
}

/**
 * 获取文件资源统计信息
 */
export function getFileStatistics() {
  return request({
    url: '/media/files/statistics',
    method: 'get'
  })
}
