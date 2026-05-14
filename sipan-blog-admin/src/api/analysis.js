import request from '@/utils/request'

/**
 * 获取Dashboard概览数据
 */
export function getSpamDashboard(dateRange) {
  return request({
    url: '/admin/spam-analysis/dashboard',
    method: 'get',
    params: { dateRange }
  })
}

/**
 * 获取风险趋势数据
 */
export function getSpamTrend(startDate, endDate, granularity = 'day') {
  return request({
    url: '/admin/spam-analysis/trend',
    method: 'get',
    params: { startDate, endDate, granularity }
  })
}

/**
 * 获取高风险用户列表
 */
export function getHighRiskUsers(limit = 10) {
  return request({
    url: '/admin/spam-analysis/high-risk-users',
    method: 'get',
    params: { limit }
  })
}

/**
 * 获取敏感词统计
 */
export function getSensitiveWords(topN = 50) {
  return request({
    url: '/admin/spam-analysis/sensitive-words',
    method: 'get',
    params: { topN }
  })
}

/**
 * 获取单条评论详细风险分析
 */
export function getCommentAnalysis(commentId) {
  return request({
    url: `/admin/spam-analysis/comment/${commentId}/analysis`,
    method: 'get'
  })
}

/**
 * 获取热力图数据
 */
export function getSpamHeatmap(startDate, endDate) {
  return request({
    url: '/admin/spam-analysis/heatmap',
    method: 'get',
    params: { startDate, endDate }
  })
}

/**
 * 获取垃圾评论类型分布
 */
export function getSpamTypeDistribution(startDate, endDate) {
  return request({
    url: '/admin/spam-analysis/type-distribution',
    method: 'get',
    params: { startDate, endDate }
  })
}

/**
 * 获取实时评论分析列表
 */
export function getRealtimeComments(pageNum = 1, pageSize = 20, riskLevel) {
  return request({
    url: '/admin/spam-analysis/realtime-comments',
    method: 'get',
    params: { pageNum, pageSize, riskLevel }
  })
}

/**
 * 获取标签热度趋势
 */
export function getTagHeatTrend(startDate, endDate, topN = 10) {
  return request({
    url: '/admin/reader-interest/tag-heat-trend',
    method: 'get',
    params: { startDate, endDate, topN }
  })
}

/**
 * 获取用户兴趣迁移数据（桑基图）
 */
export function getInterestMigration(period1Start, period1End, period2Start, period2End, minUserCount = 5) {
  return request({
    url: '/admin/reader-interest/migration',
    method: 'get',
    params: { period1Start, period1End, period2Start, period2End, minUserCount }
  })
}

/**
 * 获取标签相关性矩阵（热力图）
 */
export function getTagCorrelation(startDate, endDate, topN = 15) {
  return request({
    url: '/admin/reader-interest/correlation',
    method: 'get',
    params: { startDate, endDate, topN }
  })
}

/**
 * 获取用户兴趣多样性指数
 */
export function getInterestDiversity(startDate, endDate) {
  return request({
    url: '/admin/reader-interest/diversity',
    method: 'get',
    params: { startDate, endDate }
  })
}
