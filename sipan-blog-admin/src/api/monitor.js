import request from '@/utils/request'

/**
 * 获取服务器监控信息
 */
export function getServerMonitor() {
  return request({
    url: '/admin/monitor/server',
    method: 'get'
  })
}
