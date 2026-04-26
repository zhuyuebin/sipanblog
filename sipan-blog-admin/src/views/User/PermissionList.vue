<template>
  <div class="permission-list">
    <a-card :bordered="false">
      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-space>
          <a-button type="primary" @click="handleAdd">
            <plus-outlined />
            新增权限
          </a-button>
          
          <!-- 视图切换按钮 -->
          <a-radio-group v-model:value="viewMode" button-style="solid">
            <a-radio-button value="table">表格视图</a-radio-button>
            <a-radio-button value="tree">树状视图</a-radio-button>
          </a-radio-group>
          
          <a-button @click="handleRefresh">
            <reload-outlined />
            刷新
          </a-button>
        </a-space>
      </div>

      <!-- 表格视图 -->
      <a-table
        v-if="viewMode === 'table'"
        :columns="columns"
        :data-source="dataSource"
        :loading="loading"
        :pagination="false"
        :scroll="{ x: 1200 }"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'type'">
            <a-tag :color="getTypeColor(record.type)">
              {{ getTypeText(record.type) }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'visible'">
            <a-badge :status="record.visible === 1 ? 'success' : 'default'" :text="record.visible === 1 ? '可见' : '隐藏'" />
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleEdit(record)">编辑</a>
              <a-divider type="vertical" />
              <a-popconfirm title="确定删除该权限吗？" @confirm="handleDelete(record.id)">
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>

      <!-- 树状视图 -->
      <a-tree
        v-else
        :tree-data="permissionTreeData"
        :loading="loading"
        show-icon
        block-node
      >
        <template #title="{ id, permissionName, permissionCode, type, icon }">
          <div class="tree-node-content">
            <span class="tree-node-icon" v-if="icon">
              <component :is="getIconComponent(icon)" />
            </span>
            <span class="tree-node-name">{{ permissionName }}</span>
            <span class="tree-node-code">{{ permissionCode }}</span>
            <a-tag :color="getTypeColor(type)" size="small">
              {{ getTypeText(type) }}
            </a-tag>
            <a-space class="tree-node-actions">
              <a @click.stop="handleEdit({ id, permissionName, permissionCode, type, path, route, icon, sortOrder, visible, description })">编辑</a>
              <a-popconfirm title="确定删除该权限吗？" @confirm="handleDelete(id)">
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </div>
        </template>
      </a-tree>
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
        <a-form-item label="权限名称" name="permissionName">
          <a-input v-model:value="form.permissionName" placeholder="请输入权限名称" />
        </a-form-item>
        
        <a-form-item label="权限编码" name="permissionCode">
          <a-input v-model:value="form.permissionCode" placeholder="请输入权限编码（如：user:add）" :disabled="isEdit" />
        </a-form-item>
        
        <a-form-item label="父级权限" name="parentId">
          <a-tree-select
            v-model:value="form.parentId"
            :tree-data="parentTreeData"
            placeholder="请选择父级权限"
            allow-clear
            tree-default-expand-all
          />
        </a-form-item>
        
        <a-form-item label="类型" name="type">
          <a-select v-model:value="form.type" placeholder="请选择类型">
            <a-select-option :value="1">菜单</a-select-option>
            <a-select-option :value="2">按钮</a-select-option>
            <a-select-option :value="3">接口</a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="路径" name="path" v-if="form.type === 1">
          <a-input v-model:value="form.path" placeholder="请输入路由路径" />
        </a-form-item>
        
        <a-form-item label="前端路由" name="route" v-if="form.type === 1">
          <a-input v-model:value="form.route" placeholder="请输入前端路由" />
        </a-form-item>
        
        <a-form-item label="图标" name="icon" v-if="form.type === 1">
          <a-input v-model:value="form.icon" placeholder="请输入图标名称，如：user" />
        </a-form-item>
        
        <a-form-item label="排序" name="sortOrder">
          <a-input-number v-model:value="form.sortOrder" :min="0" style="width: 100%" placeholder="数字越小越靠前" />
        </a-form-item>
        
        <a-form-item label="是否可见" name="visible">
          <a-radio-group v-model:value="form.visible">
            <a-radio :value="1">可见</a-radio>
            <a-radio :value="0">隐藏</a-radio>
          </a-radio-group>
        </a-form-item>
        
        <a-form-item label="描述" name="description">
          <a-textarea v-model:value="form.description" placeholder="请输入描述" :rows="3" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import * as Icons from '@ant-design/icons-vue'
import { getPermissionList, createPermission, updatePermission, deletePermission } from '@/api/permission'

const loading = ref(false)
const submitLoading = ref(false)
const modalVisible = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')
const viewMode = ref('table') // 'table' or 'tree'

const form = reactive({
  id: null,
  permissionName: '',
  permissionCode: '',
  parentId: null,
  type: 1,
  path: '',
  route: '',
  icon: '',
  sortOrder: 0,
  visible: 1,
  description: ''
})

const columns = [
  { title: '权限名称', dataIndex: 'permissionName', key: 'permissionName', width: 180 },
  { title: '权限编码', dataIndex: 'permissionCode', key: 'permissionCode', width: 200 },
  { title: '父级权限', dataIndex: 'parentName', key: 'parentName', width: 150 },
  { title: '类型', dataIndex: 'type', key: 'type', width: 100 },
  { title: '路径', dataIndex: 'path', key: 'path', width: 150 },
  { title: '前端路由', dataIndex: 'route', key: 'route', width: 150 },
  { title: '图标', dataIndex: 'icon', key: 'icon', width: 100 },
  { title: '排序', dataIndex: 'sortOrder', key: 'sortOrder', width: 80 },
  { title: '可见', dataIndex: 'visible', key: 'visible', width: 100 },
  { title: '操作', key: 'action', width: 150, fixed: 'right' }
]

const dataSource = ref([])
const rawData = ref([]) // 存储原始数据用于构建树

const rules = {
  permissionName: [{ required: true, message: '请输入权限名称', trigger: 'blur' }],
  permissionCode: [{ required: true, message: '请输入权限编码', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

const formRef = ref()

// 构建权限树
const permissionTreeData = computed(() => {
  return buildPermissionTree(rawData.value)
})

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

// 构建父级权限选择树（排除当前编辑的权限）
const parentTreeData = computed(() => {
  const tree = buildPermissionTree(rawData.value)
  // 添加顶级权限选项
  return [
    { key: null, title: '顶级权限', value: null, children: tree },
    ...tree
  ]
})

// 构建权限树的函数
const buildPermissionTree = (permissions) => {
  const tree = []
  const map = {}
  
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
      }
    } else {
      // 没有父节点，是根节点
      tree.push(node)
    }
  })
  
  return tree
}

// 获取类型文本
const getTypeText = (type) => {
  const map = { 1: '菜单', 2: '按钮', 3: '接口' }
  return map[type] || type
}

// 获取类型颜色
const getTypeColor = (type) => {
  const map = { 1: 'blue', 2: 'green', 3: 'orange' }
  return map[type] || 'default'
}

// 获取图标组件
const getIconComponent = (iconName) => {
  if (!iconName) return null
  // Ant Design Icons 的名称首字母大写
  const icon = Icons[iconName.charAt(0).toUpperCase() + iconName.slice(1)]
  return icon || null
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await getPermissionList()
    if (res.code === 200) {
      rawData.value = res.data || []
      // 构建一个映射表用于快速查找父级名称
      const permissionMap = new Map()
      rawData.value.forEach(item => {
        permissionMap.set(item.id, item.permissionName)
      })
      
      dataSource.value = res.data.map(item => ({
        ...item,
        parentName: item.parentId ? (permissionMap.get(item.parentId) || '-') : '-'
      }))
      console.log('权限列表数据:', dataSource.value)
    }
  } catch (error) {
    console.error('获取权限列表失败:', error)
    message.error('获取权限列表失败')
    rawData.value = []
    dataSource.value = []
  } finally {
    loading.value = false
  }
}



const handleAdd = () => {
  isEdit.value = false
  modalTitle.value = '新增权限'
  Object.assign(form, {
    id: null,
    permissionName: '',
    permissionCode: '',
    parentId: null,
    type: 1,
    path: '',
    route: '',
    icon: '',
    sortOrder: 0,
    visible: 1,
    description: ''
  })
  modalVisible.value = true
}

const handleEdit = (record) => {
  isEdit.value = true
  modalTitle.value = '编辑权限'
  Object.assign(form, { ...record })
  modalVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    
    const data = {
      permissionName: form.permissionName,
      permissionCode: form.permissionCode,
      parentId: form.parentId,
      type: form.type,
      path: form.path,
      route: form.route,
      icon: form.icon,
      sortOrder: form.sortOrder,
      visible: form.visible,
      description: form.description
    }
    
    if (isEdit.value) {
      await updatePermission(form.id, data)
      message.success('更新成功')
    } else {
      await createPermission(data)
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
    await deletePermission(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
}

onMounted(() => {
  loadData()
})
</script>

<style lang="less" scoped>
.permission-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}

.tree-node-content {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  
  .tree-node-icon {
    color: #1890ff;
  }
  
  .tree-node-name {
    font-weight: 500;
    min-width: 100px;
  }
  
  .tree-node-code {
    color: #999;
    font-size: 12px;
    font-family: monospace;
  }
  
  .tree-node-actions {
    margin-left: auto;
    opacity: 0;
    transition: opacity 0.25s ease;
  }
  
  &:hover .tree-node-actions {
    opacity: 1;
  }
}
</style>
