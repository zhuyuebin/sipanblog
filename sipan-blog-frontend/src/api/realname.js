import request from '@/utils/request'

// 获取实名认证状态
export function getRealnameStatus() {
  return request({
    url: '/realname/status',
    method: 'get',
  })
}

// 提交实名认证申请
export function submitRealnameApplication(data) {
  return request({
    url: '/realname/apply',
    method: 'post',
    data,
  })
}
