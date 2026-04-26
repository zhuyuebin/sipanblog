<template>
  <div class="role-list">
    <a-card :bordered="false">
      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="handleAdd">
          <plus-outlined />
          新增角色
        </a-button>
        <a-button style="margin-left: 8px" @click="handleRefresh">
          <reload-outlined />
          刷新
        </a-button>
      </div>

      <!-- 表格 -->
      <a-table
        :columns="columns"
        :data-source="dataSource"
        :loading="loading"
        :pagination="pagination"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-badge :status="record.status === 1 ? 'success' : 'error'" :text="record.status === 1 ? '启用' : '禁用'" />
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleEdit(record)">编辑</a>
              <a-divider type="vertical" />
              <a @click="handlePermission(record)">分配权限</a>
              <a-divider type="vertical" />
              <template v-if="record.deleted === 0">
                <a-popconfirm title="确定删除该角色吗？" @confirm="handleDelete(record.id)">
                  <a style="color: #ff4d4f">删除</a>
                </a-popconfirm>
              </template>
              <template v-else>
                <a-popconfirm title="确定恢复该角色吗？" @confirm="handleRestore(record.id)">
                  <a style="color: #52c41a">恢复</a>
                </a-popconfirm>
              </template>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 新增/编辑对话框 -->
    <a-modal
      v-model:open="modalVisible"
      :title="modalTitle"
      width="600px"
      @ok="handleSubmit"
      :confirm-loading="submitLoading"
    >
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 4 }">
        <a-form-item label="角色编码" name="roleCode">
          <a-input v-model:value="form.roleCode" placeholder="请输入角色编码（如：ADMIN, USER）" :disabled="isEdit" />
        </a-form-item>
        
        <a-form-item label="角色名" name="roleName">
          <a-input v-model:value="form.roleName" placeholder="请输入角色名" />
        </a-form-item>
        
        <a-form-item label="描述" name="description">
          <a-textarea v-model:value="form.description" placeholder="请输入描述" :rows="3" />
        </a-form-item>
        
        <a-form-item label="排序" name="sortOrder">
          <a-input-number v-model:value="form.sortOrder" :min="0" placeholder="数字越小越靠前" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 分配权限对话框 -->
    <a-modal
      v-model:open="permissionModalVisible"
      title="分配权限"
      width="600px"
      @ok="handlePermissionSubmit"
      :confirm-loading="permissionLoading"
    >
      <a-tree
        v-model:checkedKeys="checkedKeys"
        :tree-data="permissionTreeData"
        checkable
        :default-expand-all="true"
      />
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import {
  getRoleList,
  createRole,
  updateRole,
  deleteRole,
  assignPermission,
  getAllPermissions,
  getRolePermissions
} from '@/api/role'



const loading = ref(false)
const submitLoading = ref(false)
const permissionLoading = ref(false)
const modalVisible = ref(false)
const permissionModalVisible = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')
const checkedKeys = ref([])

const form = reactive({
  id: null,
  roleCode: '',
  roleName: '',
  description: '',
  sortOrder: 0,
  deleted: 0
})

const columns = [
  { title: '角色名', dataIndex: 'roleName', key: 'roleName', width: 150 },
  { title: '角色编码', dataIndex: 'roleCode', key: 'roleCode', width: 200 },
  { title: '描述', dataIndex: 'description', key: 'description', width: 250 },
  { 
    title: '状态', 
    dataIndex: 'deleted', 
    key: 'deleted', 
    width: 100,
    customRender: ({ text }) => {
      return text === 0 ? '启用' : '禁用'
    }
  },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 250, fixed: 'right' }
]

const dataSource = ref([])

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0
})

const permissionTreeData = ref([])
const currentRoleId = ref(null)

const rules = {
  roleCode: [{ required: true, message: '请输入角色编码', trigger: 'blur' }],
  roleName: [{ required: true, message: '请输入角色名', trigger: 'blur' }]
}

const formRef = ref()

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await getRoleList()
    if (res.code === 200) {
      // 只显示未删除的数据
      dataSource.value = (res.data || []).filter(item => item.deleted === 0)
    }
  } catch (error) {
    console.error('获取角色列表失败:', error)
    message.error('获取角色列表失败')
    dataSource.value = []
  } finally {
    loading.value = false
  }
}

// 加载权限树
const loadPermissions = async () => {
  try {
    const res = await getAllPermissions()
    if (res.code === 200) {
      console.log('获取到的权限列表:', res.data)
      // 将权限列表转换为树形结构
      permissionTreeData.value = buildPermissionTree(res.data)
      console.log('构建后的权限树:', permissionTreeData.value)
    }
  } catch (error) {
    console.error('获取权限列表失败:', error)
    message.error('获取权限列表失败')
  }
}

// 构建权限树
const buildPermissionTree = (permissions) => {
  const tree = []
  const map = {}
  
  console.log('开始构建权限树，原始数据数量:', permissions?.length)
  
  // 先创建所有节点的映射
  permissions.forEach(perm => {
    map[perm.id] = { 
      key: perm.id,
      value: perm.id,
      title: perm.permissionName,
      id: perm.id,
      permissionName: perm.permissionName,
      permissionCode: perm.permissionCode,
      type: perm.type,
      path: perm.path,
      route: perm.route,
      icon: perm.icon,
      sortOrder: perm.sortOrder,
      visible: perm.visible,
      description: perm.description,
      parentId: perm.parentId,
      children: [] 
    }
  })
  
  // 构建树形结构
  permissions.forEach(perm => {
    const node = map[perm.id]
    if (perm.parentId) {
      // 有父节点，添加到父节点下
      if (map[perm.parentId]) {
        map[perm.parentId].children.push(node)
      } else {
        // 父节点不存在，作为根节点
        tree.push(node)
      }
    } else {
      // 没有父节点，是根节点
      tree.push(node)
    }
  })
  
  console.log('构建完成的权限树，根节点数量:', tree.length)
  return tree
}

const handleAdd = () => {
  isEdit.value = false
  modalTitle.value = '新增角色'
  Object.assign(form, { id: null, roleCode: '', roleName: '', description: '', sortOrder: 0, deleted: 0 })
  modalVisible.value = true
}

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleEdit = (record) => {
  isEdit.value = true
  modalTitle.value = '编辑角色'
  Object.assign(form, { ...record })
  modalVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    
    const data = {
      roleCode: form.roleCode,
      roleName: form.roleName,
      description: form.description,
      sortOrder: form.sortOrder,
      deleted: form.deleted || 0 // 默认为 0，表示未删除
    }
    
    if (isEdit.value) {
      await updateRole(form.id, data)
      message.success('更新成功')
    } else {
      await createRole(data)
      message.success('创建成功')
    }
    
    modalVisible.value = false
    loadData()
  } catch (error) {
    console.error('提交失败:', error)
    message.error(error.response?.data?.message || '操作失败')
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (id) => {
  try {
    await deleteRole(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
}

// 恢复已删除的角色
const handleRestore = async (id) => {
  try {
    // 复用 updateRole 接口，将 deleted 设为 0
    await updateRole(id, { deleted: 0 })
    message.success('恢复成功')
    loadData()
  } catch (error) {
    console.error('恢复失败:', error)
    message.error('恢复失败')
  }
}

const handlePermission = async (record) => {
  currentRoleId.value = record.id
  checkedKeys.value = []
  
  try {
    // 确保权限树已加载
    if (permissionTreeData.value.length === 0) {
      await loadPermissions()
    }
    
    // 获取该角色的权限列表
    const res = await getRolePermissions(record.id)
    if (res.code === 200) {
      checkedKeys.value = res.data || []
      console.log('角色 [{}] 的权限 ID 列表:', record.roleName, checkedKeys.value)
      console.log('权限树数据:', permissionTreeData.value)
    }
    permissionModalVisible.value = true
  } catch (error) {
    console.error('获取角色权限失败:', error)
    message.error('获取角色权限失败')
  }
}

const handlePermissionSubmit = async () => {
  try {
    permissionLoading.value = true
    await assignPermission(currentRoleId.value, checkedKeys.value)
    message.success('权限分配成功')
    permissionModalVisible.value = false
  } catch (error) {
    console.error('分配权限失败:', error)
    message.error('分配权限失败')
  } finally {
    permissionLoading.value = false
  }
}

onMounted(() => {
  loadPermissions()
  loadData()
})
</script>

<style lang="less" scoped>
.role-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
