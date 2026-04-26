import request from '@/utils/request'

// 获取角色列表
export function getRoleList() {
  return request({
    url: '/admin/role/list',
    method: 'get'
  })
}

// 创建角色
export function createRole(data) {
  return request({
    url: '/admin/role/add',
    method: 'post',
    data
  })
}

// 更新角色
export function updateRole(id, data) {
  return request({
    url: '/admin/role/update',
    method: 'put',
    data: { id, ...data }
  })
}

// 删除角色
export function deleteRole(id) {
  return request({
    url: `/admin/role/delete/${id}`,
    method: 'delete'
  })
}

// 获取所有权限列表
export function getAllPermissions() {
  return request({
    url: '/admin/role/permissions',
    method: 'get'
  })
}

// 获取角色的权限 ID 列表
export function getRolePermissions(roleId) {
  return request({
    url: `/admin/role/${roleId}/permissions`,
    method: 'get'
  })
}

// 分配权限
export function assignPermission(roleId, permissionIds) {
  return request({
    url: `/admin/role/${roleId}/permissions`,
    method: 'post',
    data: { permissionIds }
  })
}
