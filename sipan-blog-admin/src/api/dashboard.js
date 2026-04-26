import request from '@/utils/request'

/**
 * 获取仪表盘统计数据
 */
export function getDashboardStatistics() {
  return request({
    url: '/admin/dashboard/statistics',
    method: 'get'
  })
}

/**
 * 获取 PV 趋势
 */
export function getPvTrend() {
  return request({
    url: '/admin/dashboard/pv-trend',
    method: 'get'
  })
}

/**
 * 获取分类统计
 */
export function getCategoryStatistics() {
  return request({
    url: '/admin/dashboard/category-statistics',
    method: 'get'
  })
}

/**
 * 获取最新动态
 */
export function getRecentActivities() {
  return request({
    url: '/admin/dashboard/activities',
    method: 'get'
  })
}

/**
 * 获取图片资源按业务类型统计
 */
export function getImageBizTypeStats() {
  return request({
    url: '/media/dashboard/image-biztype-stats',
    method: 'get'
  })
}

/**
 * 获取文件资源按文件类型统计
 */
export function getFileTypeStats() {
  return request({
    url: '/media/dashboard/file-type-stats',
    method: 'get'
  })
}
