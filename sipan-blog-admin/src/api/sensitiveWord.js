import request from '@/utils/request'

/**
 * 获取敏感词列表
 */
export function getSensitiveWordList(params) {
  return request({
    url: '/admin/sensitive-word/list',
    method: 'get',
    params
  })
}

/**
 * 新增敏感词
 */
export function addSensitiveWord(data) {
  return request({
    url: '/admin/sensitive-word',
    method: 'post',
    data
  })
}

/**
 * 更新敏感词
 */
export function updateSensitiveWord(data) {
  return request({
    url: '/admin/sensitive-word',
    method: 'put',
    data
  })
}

/**
 * 删除敏感词
 */
export function deleteSensitiveWord(id) {
  return request({
    url: `/admin/sensitive-word/${id}`,
    method: 'delete'
  })
}

/**
 * 获取敏感词详情
 */
export function getSensitiveWordDetail(id) {
  return request({
    url: `/admin/sensitive-word/${id}`,
    method: 'get'
  })
}