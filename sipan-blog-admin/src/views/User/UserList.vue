<template>
  <div class="user-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="用户名">
          <a-input v-model:value="searchForm.username" placeholder="请输入用户名" style="width: 200px" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="searchForm.status" placeholder="请选择状态" style="width: 150px" allow-clear>
            <a-select-option value="1">正常</a-select-option>
            <a-select-option value="0">禁用</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="handleAdd">
          <plus-outlined />
          新增用户
        </a-button>
        <a-button danger style="margin-left: 8px" @click="handleBatchDelete" :disabled="selectedRowKeys.length === 0">
          <delete-outlined />
          批量删除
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
        :row-selection="{ selectedRowKeys, onChange: onSelectChange }"
        :pagination="pagination"
        @change="handleTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'username'">
            <a>{{ record.username }}</a>
          </template>
          
          <template v-if="column.key === 'status'">
            <a-badge :status="record.status === 1 ? 'success' : 'error'" :text="record.status === 1 ? '正常' : '禁用'" />
          </template>
          
          <template v-if="column.key === 'userType'">
            <a-space>
              <span>{{ getUserTypeText(record.userType) }}</span>
              <a-badge 
                v-if="record.realnameStatus === 1" 
                status="success" 
                text="已认证" 
                title="已通过实名认证"
              />
              <a-badge 
                v-else-if="record.realnameStatus === 0" 
                status="processing" 
                text="审核中" 
                title="实名认证待审核"
              />
            </a-space>
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleEdit(record)">编辑</a>
              <a-divider type="vertical" />
              <a @click="handleResetPassword(record)">重置密码</a>
              <a-divider type="vertical" />
              <a-popconfirm title="确定删除该用户吗？" @confirm="handleDelete(record.id)">
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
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
        <a-form-item label="用户名" name="username">
          <a-input v-model:value="form.username" placeholder="请输入用户名" :disabled="isEdit" />
        </a-form-item>
        
        <a-form-item label="昵称" name="nickname">
          <a-input v-model:value="form.nickname" placeholder="请输入昵称" />
        </a-form-item>
        
        <a-form-item label="邮箱" name="email">
          <a-input v-model:value="form.email" placeholder="请输入邮箱" />
        </a-form-item>
        
        <a-form-item label="手机号" name="phone">
          <a-input v-model:value="form.phone" placeholder="请输入手机号" />
        </a-form-item>
        
        <a-form-item label="用户类型" name="userType">
          <a-radio-group v-model:value="form.userType">
            <a-radio :value="1">注册用户</a-radio>
            <a-radio :value="2">实名用户</a-radio>
            <a-radio :value="3">管理员</a-radio>
          </a-radio-group>
        </a-form-item>
        
        <a-form-item label="角色" name="roleId">
          <a-select v-model:value="form.roleId" placeholder="请选择角色" allow-clear>
            <a-select-option v-for="role in roleList" :key="role.id" :value="role.id">
              {{ role.roleName }}
            </a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="状态" name="status">
          <a-radio-group v-model:value="form.status">
            <a-radio :value="1">正常</a-radio>
            <a-radio :value="0">禁用</a-radio>
          </a-radio-group>
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 重置密码对话框 -->
    <a-modal
      v-model:open="passwordModalVisible"
      title="重置密码"
      width="400px"
      @ok="handleResetPasswordSubmit"
      :confirm-loading="passwordLoading"
    >
      <a-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" :label-col="{ span: 6 }">
        <a-form-item label="新密码" name="newPassword">
          <a-input-password v-model:value="passwordForm.newPassword" placeholder="请输入新密码" />
        </a-form-item>
        
        <a-form-item label="确认密码" name="confirmPassword">
          <a-input-password v-model:value="passwordForm.confirmPassword" placeholder="请再次输入密码" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, DeleteOutlined, ReloadOutlined, SyncOutlined } from '@ant-design/icons-vue'
import { getUserList, createUser, updateUser, deleteUser, resetPassword, getRoleList } from '@/api/user'

const loading = ref(false)
const submitLoading = ref(false)
const passwordLoading = ref(false)
const modalVisible = ref(false)
const passwordModalVisible = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')
const selectedRowKeys = ref([])
const roleList = ref([])

const searchForm = reactive({
  username: '',
  status: null
})

const form = reactive({
  id: null,
  username: '',
  nickname: '',
  email: '',
  phone: '',
  roleId: null,
  userType: 2,
  status: 1
})

const passwordForm = reactive({
  userId: null,
  newPassword: '',
  confirmPassword: ''
})

const columns = [
  { 
    title: '用户名', 
    dataIndex: 'username', 
    key: 'username', 
    width: 150,
    customRender: ({ text, record }) => {
      // 优先显示 username，如果为空则显示 nickname
      if (text && text.trim() !== '') {
        return text;
      } else if (record.nickname) {
        return record.nickname + ' (昵称)';
      } else {
        return '未知用户';
      }
    }
  },
  { 
    title: '昵称/姓名', 
    dataIndex: 'nickname', 
    key: 'nickname', 
    width: 120,
    customRender: ({ text }) => {
      // 🔥 关键修复：如果昵称为空或null，显示 '-'，但实际数据保持为 null
      return text || '-';
    }
  },
  { title: '邮箱', dataIndex: 'email', key: 'email', width: 200 },
  { title: '手机号', dataIndex: 'phone', key: 'phone', width: 150 },
  { 
    title: '用户类型', 
    dataIndex: 'userType', 
    key: 'userType', 
    width: 150,
    customRender: ({ text, record }) => {
      // 根据后端 UserTypeEnum 枚举：1=注册用户，2=实名用户，3=管理员
      const typeMap = { 1: '注册用户', 2: '实名用户', 3: '管理员' }
      return typeMap[text] || '未知'
    }
  },
  { 
    title: '状态', 
    dataIndex: 'status', 
    key: 'status', 
    width: 100,
    customRender: ({ text }) => {
      return text === 1 ? '正常' : '禁用'
    }
  },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 200, fixed: 'right' }
]

// 用户类型文本映射
const getUserTypeText = (type) => {
  const typeMap = { 1: '注册用户', 2: '实名用户', 3: '管理员' }
  return typeMap[type] || '未知'
}

const dataSource = ref([])

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showQuickJumper: true,
  showTotal: (total) => `共 ${total} 条`
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [{ type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }],
  userType: [{ required: true, message: '请选择用户类型', trigger: 'change' }]
}

const passwordRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: (rule, value) => {
        if (value && value !== passwordForm.newPassword) {
          return Promise.reject('两次输入的密码不一致')
        }
        return Promise.resolve()
      }, trigger: 'blur' }
  ]
}

const formRef = ref()
const passwordFormRef = ref()

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      keyword: searchForm.username || undefined,
      status: searchForm.status !== null ? searchForm.status : undefined
    }
    
    const res = await getUserList(params)
    if (res.code === 200) {
      dataSource.value = res.data.records.map(record => ({
        ...record,
        // 🔥 关键修复：如果 nickname 为空或null，保留为 null 而不是设置为 '-'
        // 这样编辑时就不会传递 '-' 给后端
        nickname: record.nickname || null,
        userType: record.userType || 2,
        realnameStatus: record.realnameStatus // 0-待审核，1-已通过，2-已拒绝
      }))
      pagination.total = res.data.total
    }
  } catch (error) {
    console.error('获取用户列表失败:', error)
    message.error('获取用户列表失败')
    dataSource.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

// 加载角色列表
const loadRoles = async () => {
  try {
    const res = await getRoleList()
    if (res.code === 200) {
      roleList.value = res.data
    }
  } catch (error) {
    console.error('获取角色列表失败:', error)
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadData()
}

const handleReset = () => {
  searchForm.username = ''
  searchForm.status = null
  handleSearch()
}

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleAdd = () => {
  isEdit.value = false
  modalTitle.value = '新增用户'
  Object.assign(form, { id: null, username: '', email: '', phone: '', roleId: null, userType: 3, status: 1 })
  modalVisible.value = true
}

const handleEdit = (record) => {
  isEdit.value = true
  modalTitle.value = '编辑用户'
  // 🔥 关键修复：如果 nickname 是 '-'，说明没有昵称，应该设为空字符串而不是 '-'
  const editData = { ...record }
  if (editData.nickname === '-') {
    editData.nickname = ''
  }
  Object.assign(form, editData)
  modalVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    
    // 检查用户类型是否发生变更
    const originalRecord = dataSource.value.find(item => item.id === form.id)
    if (originalRecord && originalRecord.userType !== form.userType) {
      // 用户类型发生了变更，显示确认提示
      const typeMap = { 1: '注册用户', 2: '实名用户', 3: '管理员' }
      const originalType = typeMap[originalRecord.userType] || '未知'
      const newType = typeMap[form.userType] || '未知'
      
      let confirmMessage = `确定要将用户类型从 "${originalType}" 改为 "${newType}" 吗？`
      
      // 如果是改为实名用户，需要特别提醒
      if (form.userType === 2) {
        confirmMessage += '\n\n注意：改为实名用户前，请确保该用户已通过实名认证审核。'
      }
      
      // 如果是从实名用户改为其他类型，需要警告
      if (originalRecord.userType === 2) {
        confirmMessage += '\n\n警告：将实名用户改为其他类型会导致用户失去实名认证相关权限！'
      }
      
      const confirmed = await window.confirm(confirmMessage)
      if (!confirmed) {
        return
      }
    }
    
    submitLoading.value = true
    
    const data = {
      username: form.username,
      nickname: form.nickname,
      email: form.email,
      phone: form.phone,
      userType: form.userType,
      roleId: form.roleId  // 单个角色 ID
    }
    
    if (isEdit.value) {
      await updateUser(form.id, data)
      message.success('更新成功')
    } else {
      await createUser(data)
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
    await deleteUser(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
}

const handleBatchDelete = async () => {
  try {
    const promises = selectedRowKeys.value.map(id => deleteUser(id))
    await Promise.all(promises)
    message.success(`已删除 ${selectedRowKeys.value.length} 条记录`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量删除失败:', error)
    message.error('批量删除失败')
  }
}

const handleResetPassword = (record) => {
  passwordForm.userId = record.id
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordModalVisible.value = true
}

const handleResetPasswordSubmit = async () => {
  try {
    await passwordFormRef.value.validate()
    passwordLoading.value = true
    await resetPassword(passwordForm.userId, {
      newPassword: passwordForm.newPassword
    })
    message.success('密码重置成功')
    passwordModalVisible.value = false
  } catch (error) {
    console.error('重置密码失败:', error)
    message.error('重置密码失败')
  } finally {
    passwordLoading.value = false
  }
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
}

const onSelectChange = (keys) => {
  selectedRowKeys.value = keys
}

onMounted(() => {
  loadRoles()
  loadData()
})
</script>

<style lang="less" scoped>
.user-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
