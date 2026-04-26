<template>
  <div class="notification-list">
    <a-card :bordered="false">
      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="handleAdd">
          <plus-outlined />
          发送通知
        </a-button>
        <a-button danger style="margin-left: 8px" @click="handleBatchDelete" :disabled="selectedRowKeys.length === 0">
          <delete-outlined />
          批量删除
        </a-button>
        <a-button style="margin-left: 8px" @click="handleBatchRead" :disabled="selectedRowKeys.length === 0">
          <eye-outlined />
          批量已读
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
          <template v-if="column.key === 'type'">
            <a-tag :color="getTypeColor(record.type)">
              {{ getTypeText(String(record.type)) }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'status'">
            <a-badge :status="record.isRead === 1 ? 'success' : 'default'" :text="record.isRead === 1 ? '已读' : '未读'" />
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleView(record)">查看</a>
              <a-divider type="vertical" />
              <a-popconfirm title="确定删除该通知吗？" @confirm="handleDelete(record.id)">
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
        <a-form-item label="通知标题" name="title">
          <a-input v-model:value="form.title" placeholder="请输入通知标题" />
        </a-form-item>
        
        <a-form-item label="通知类型" name="type">
          <a-select v-model:value="form.type" placeholder="请选择类型">
            <a-select-option value="1">系统通知</a-select-option>
            <a-select-option value="2">审核通知</a-select-option>
            <a-select-option value="3">活动通知</a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="接收用户" name="userId">
          <a-select v-model:value="form.userId" placeholder="请选择接收用户（留空表示发送给所有人）" allow-clear show-search>
            <a-select-option 
              v-for="user in userList" 
              :key="user.id" 
              :value="user.id"
            >
              {{ user.username }}
            </a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="通知内容" name="content">
          <a-textarea v-model:value="form.content" placeholder="请输入通知内容" :rows="6" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 查看详情对话框 -->
    <a-modal
      v-model:open="detailModalVisible"
      title="通知详情"
      width="600px"
      :footer="null"
    >
      <a-descriptions bordered :column="1">
        <a-descriptions-item label="标题">{{ currentRecord.title }}</a-descriptions-item>
        <a-descriptions-item label="类型">
          <a-tag :color="getTypeColor(currentRecord.type)">
            {{ getTypeText(String(currentRecord.type)) }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="接收用户">{{ currentRecord.username || '所有人' }}</a-descriptions-item>
        <a-descriptions-item label="是否已读">
          <a-badge :status="currentRecord.isRead === 1 ? 'success' : 'default'" 
                   :text="currentRecord.isRead === 1 ? '✓ 已读' : '○ 未读'" />
        </a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-badge :status="currentRecord.isRead === 1 ? 'success' : 'default'" 
                   :text="currentRecord.isRead === 1 ? '已读' : '未读'" />
        </a-descriptions-item>
        <a-descriptions-item label="内容">{{ currentRecord.content }}</a-descriptions-item>
        <a-descriptions-item label="创建时间">{{ currentRecord.createTime }}</a-descriptions-item>
        <a-descriptions-item label="阅读时间" v-if="currentRecord.readTime">{{ currentRecord.readTime }}</a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, DeleteOutlined, ReloadOutlined, EyeOutlined } from '@ant-design/icons-vue'
import {
  getAllNotifications,
  sendNotification,
  adminDeleteNotification,
  adminBatchDeleteNotification,
  adminBatchMarkAsRead
} from '@/api/system'
import { getUserList } from '@/api/user'

const loading = ref(false)
const submitLoading = ref(false)
const modalVisible = ref(false)
const detailModalVisible = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')
const selectedRowKeys = ref([])

const form = reactive({
  id: null,
  title: '',
  type: '1',
  userId: null,
  content: ''
})

// 用户列表（用于选择接收者）
const userList = ref([])

const currentRecord = reactive({
  id: null,
  title: '',
  type: null,
  username: '',
  status: null,
  content: '',
  createTime: '',
  readTime: ''
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 100 },
  { title: '标题', dataIndex: 'title', key: 'title', width: 250 },
  { title: '类型', dataIndex: 'type', key: 'type', width: 120, customRender: ({ record }) => {
      return record.type ? getTypeText(String(record.type)) : '-'
    }},
  { title: '接收用户', dataIndex: 'username', key: 'username', width: 150 },
  { title: '是否已读', dataIndex: 'isRead', key: 'isRead', width: 120, customRender: ({ record }) => {
      return getReadStatusText(record.isRead)
    }},
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 150, fixed: 'right' }
]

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
  title: [{ required: true, message: '请输入通知标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择通知类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入通知内容', trigger: 'blur' }]
}

const formRef = ref()

// 获取类型文本
const getTypeText = (type) => {
  const map = { '1': '系统通知', '2': '审核通知', '3': '活动通知' }
  return map[type] || type
}

// 获取类型颜色
const getTypeColor = (type) => {
  const map = { '1': 'blue', '2': 'green', '3': 'orange' }
  return map[type] || 'default'
}

// 获取阅读状态文本
const getReadStatusText = (isRead) => {
  if (isRead === 1 || isRead === '1') {
    return '✓ 已读'
  } else if (isRead === 0 || isRead === '0') {
    return '○ 未读'
  }
  return '未知'
}

// 获取阅读状态颜色
const getReadStatusColor = (isRead) => {
  if (isRead === 1 || isRead === '1') {
    return 'success'
  } else if (isRead === 0 || isRead === '0') {
    return 'default'
  }
  return 'default'
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.current,
      size: pagination.pageSize
    }
    
    const res = await getAllNotifications(params)
    if (res.code === 200 && res.data) {
      dataSource.value = res.data.records || []
      pagination.total = res.data.total || 0
    } else {
      message.error(res.message || '加载失败')
      dataSource.value = []
      pagination.total = 0
    }
  } catch (error) {
    console.error('加载通知失败:', error)
    message.error('加载失败：' + (error.message || '未知错误'))
    dataSource.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

// 加载用户列表
const loadUserList = async () => {
  try {
    const res = await getUserList({ page: 1, size: 1000 })
    if (res.code === 200 && res.data) {
      userList.value = res.data.records || []
    }
  } catch (error) {
    console.error('加载用户列表失败:', error)
  }
}

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleAdd = () => {
  isEdit.value = false
  modalTitle.value = '发送通知'
  Object.assign(form, { id: null, title: '', type: '1', userId: null, content: '' })
  modalVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    
    const data = {
      title: form.title,
      content: form.content,
      type: parseInt(form.type),
      userId: form.userId || undefined
    }
    
    await sendNotification(data)
    message.success('发送成功')
    modalVisible.value = false
    loadData()
  } catch (error) {
    console.error('发送通知失败:', error)
    message.error('发送失败：' + (error.message || '未知错误'))
  } finally {
    submitLoading.value = false
  }
}

const handleView = async (record) => {
  Object.assign(currentRecord, { ...record })
  detailModalVisible.value = true
  
  // 如果是未读通知，标记为已读
  if (record.isRead === 0) {
    try {
      await adminBatchMarkAsRead([record.id])
      // 刷新列表
      loadData()
    } catch (error) {
      console.error('标记已读失败:', error)
    }
  }
}

const handleDelete = async (id) => {
  try {
    await adminDeleteNotification(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败：' + (error.message || '未知错误'))
  }
}

const handleBatchDelete = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请选择要删除的记录')
    return
  }
  
  try {
    await adminBatchDeleteNotification(selectedRowKeys.value)
    message.success(`已删除 ${selectedRowKeys.value.length} 条通知`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量删除失败:', error)
    message.error('批量删除失败：' + (error.message || '未知错误'))
  }
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
}

const handleBatchRead = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请选择要标记为已读的记录')
    return
  }
  
  try {
    await adminBatchMarkAsRead(selectedRowKeys.value)
    message.success(`已标记 ${selectedRowKeys.value.length} 条通知为已读`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量已读失败:', error)
    message.error('批量已读失败：' + (error.message || '未知错误'))
  }
}

const onSelectChange = (keys) => {
  selectedRowKeys.value = keys
}

onMounted(() => {
  loadData()
  loadUserList()
})
</script>

<style lang="less" scoped>
.notification-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
