import request from '@/utils/request'

// 获取权限列表（表格数据）
export function getPermissionList() {
  return request({
    url: '/admin/permission/list',
    method: 'get'
  })
}

// 获取权限树（与列表相同，只是用途不同）
export function getPermissionTree() {
  return request({
    url: '/admin/permission/list',
    method: 'get'
  })
}

// 创建权限
export function createPermission(data) {
  return request({
    url: '/admin/permission/add',
    method: 'post',
    data
  })
}

// 更新权限
export function updatePermission(id, data) {
  return request({
    url: '/admin/permission/update',
    method: 'put',
    data: { id, ...data }
  })
}

// 删除权限
export function deletePermission(id) {
  return request({
    url: `/admin/permission/delete/${id}`,
    method: 'delete'
  })
}
