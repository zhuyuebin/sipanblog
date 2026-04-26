<template>
  <div class="log-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="操作人">
          <a-input v-model:value="searchForm.operator" placeholder="请输入操作人" style="width: 150px" allow-clear />
        </a-form-item>
        <a-form-item label="操作模块">
          <a-input v-model:value="searchForm.module" placeholder="请输入模块" style="width: 150px" allow-clear />
        </a-form-item>
        <a-form-item label="操作类型">
          <a-select v-model:value="searchForm.type" placeholder="请选择类型" style="width: 150px" allow-clear>
            <a-select-option value="0">其它</a-select-option>
            <a-select-option value="1">新增</a-select-option>
            <a-select-option value="2">修改</a-select-option>
            <a-select-option value="3">删除</a-select-option>
            <a-select-option value="4">导出</a-select-option>
            <a-select-option value="5">导入</a-select-option>
            <a-select-option value="6">授权</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="searchForm.status" placeholder="请选择状态" style="width: 120px" allow-clear>
            <a-select-option value="1">成功</a-select-option>
            <a-select-option value="0">失败</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="时间范围">
          <a-range-picker v-model:value="dateRange" style="width: 240px" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button danger @click="handleBatchDelete" :disabled="selectedRowKeys.length === 0">
          <delete-outlined />
          批量删除
        </a-button>
        <a-button style="margin-left: 8px" @click="handleExport">
          <export-outlined />
          导出日志
        </a-button>
        <a-button style="margin-left: 8px" @click="handleRefresh">
          <reload-outlined />
          刷新
        </a-button>
        <a-button danger style="margin-left: 8px" @click="handleClearAll">
          <delete-outlined />
          清空所有日志
        </a-button>
      </div>

      <!-- 表格 -->
      <a-table
        :columns="columns"
        :data-source="dataSource"
        :loading="loading"
        :row-selection="{ selectedRowKeys, onChange: onSelectChange }"
        :pagination="pagination"
        :scroll="{ x: 1600 }"
        @change="handleTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-badge 
              :status="getOperStatusBadge(record.status)" 
              :text="getOperStatusText(record.status)" />
          </template>
          
          <template v-if="column.key === 'businessType'">
            <a-tag :color="getTypeColor(record.businessType)">
              {{ getTypeText(String(record.businessType)) }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleViewDetail(record)">查看详情</a>
              <a-divider type="vertical" />
              <a-popconfirm title="确定删除该条日志吗？" @confirm="handleDeleteSingle(record.id)">
                <a style="color: red;">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 详情对话框 -->
    <a-modal
      v-model:open="detailModalVisible"
      title="操作日志详情"
      width="700px"
      :footer="null"
    >
      <a-descriptions bordered :column="1">
        <a-descriptions-item label="操作人">{{ currentRecord.username }}</a-descriptions-item>
        <a-descriptions-item label="用户类型">
          {{ getUserTypeText(currentRecord.userType) }}
        </a-descriptions-item>
        <a-descriptions-item label="操作模块">{{ currentRecord.module }}</a-descriptions-item>
        <a-descriptions-item label="业务类型">
          <a-tag :color="getTypeColor(currentRecord.businessType)">
            {{ getTypeText(String(currentRecord.businessType)) }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="操作方法">{{ currentRecord.method }}</a-descriptions-item>
        <a-descriptions-item label="请求 URL">{{ currentRecord.operUrl || '-' }}</a-descriptions-item>
        <a-descriptions-item label="请求参数">{{ currentRecord.operParam || '-' }}</a-descriptions-item>
        <a-descriptions-item label="返回结果">{{ currentRecord.jsonResult || '-' }}</a-descriptions-item>
        <a-descriptions-item label="IP 地址">{{ currentRecord.operIp || '-' }}</a-descriptions-item>
        <a-descriptions-item label="位置">{{ currentRecord.operLocation || '-' }}</a-descriptions-item>
        <a-descriptions-item label="浏览器">{{ currentRecord.userAgent || '-' }}</a-descriptions-item>
        <a-descriptions-item label="耗时">{{ currentRecord.costTime ? currentRecord.costTime + 'ms' : '-' }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-badge 
            :status="getOperStatusBadge(currentRecord.status)" 
            :text="getOperStatusText(currentRecord.status)" />
        </a-descriptions-item>
        <a-descriptions-item label="错误信息" v-if="currentRecord.errorMsg">{{ currentRecord.errorMsg }}</a-descriptions-item>
        <a-descriptions-item label="操作时间">{{ currentRecord.operTime }}</a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message, Modal } from 'ant-design-vue'
import { DeleteOutlined, ExportOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import { getOperLogList, getOperLogDetail, deleteOperLog, batchDeleteOperLog, exportOperLog, clearAllOperLog } from '@/api/system'

const loading = ref(false)
const detailModalVisible = ref(false)
const selectedRowKeys = ref([])

const searchForm = reactive({
  operator: '',
  module: '',
  type: null,
  status: null
})

const dateRange = ref([])

const currentRecord = reactive({
  id: null,
  username: '',
  userType: null,
  module: '',
  businessType: null,
  method: '',
  operParam: '',
  jsonResult: '',
  operIp: '',
  operLocation: '',
  userAgent: '',
  costTime: 0,
  status: null,
  errorMsg: '',
  operTime: ''
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 360, fixed: 'left', ellipsis: true },
  { title: '操作用户', dataIndex: 'username', key: 'username', width: 150, fixed: 'left', ellipsis: true },
  { title: '功能模块', dataIndex: 'module', key: 'module', width: 120, ellipsis: true },
  { title: '业务类型', dataIndex: 'businessType', key: 'businessType', width: 100 },
  { title: 'IP 地址', dataIndex: 'operIp', key: 'operIp', width: 140, ellipsis: true },
  { title: '位置', dataIndex: 'operLocation', key: 'operLocation', width: 150, ellipsis: true },
  { title: '耗时 (ms)', dataIndex: 'costTime', key: 'costTime', width: 100 },
  { 
    title: '状态', 
    dataIndex: 'status', 
    key: 'status', 
    width: 80,
    customRender: ({ record }) => {
      return {
        status: getOperStatusBadge(record.status),
        text: getOperStatusText(record.status)
      }
    }
  },
  { title: '操作时间', dataIndex: 'operTime', key: 'operTime', width: 180 },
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

// 获取类型文本（业务类型）
const getTypeText = (type) => {
  const map = { 
    '1': '新增', 
    '2': '修改', 
    '3': '删除', 
    '4': '导出', 
    '5': '导入', 
    '6': '授权',
    '0': '其它'
  }
  return map[type] || type
}

// 获取用户类型文本
const getUserTypeText = (userType) => {
  if (userType === null || userType === undefined) return '-'
  const map = {
    '0': '未知',
    '1': '注册用户',
    '2': '实名用户',
    '3': '管理员'
  }
  return map[String(userType)] || '未知'
}

// 获取操作状态徽章颜色
const getOperStatusBadge = (status) => {
  const statusValue = getStatusValue(status)
  return statusValue === 1 ? 'success' : 'error'
}

// 获取操作状态文本
const getOperStatusText = (status) => {
  const statusValue = getStatusValue(status)
  return statusValue === 1 ? '成功' : '失败'
}

// 统一获取状态值（处理对象、字符串和原始值）
const getStatusValue = (status) => {
  if (status === null || status === undefined) return 0
  
  // 如果是 OperStatusEnum 对象（有 value 和 description 属性）
  if (typeof status === 'object') {
    if (status.value !== undefined) {
      return status.value
    }
    // 尝试其他可能的属性名
    if (status.getValue !== undefined && typeof status.getValue === 'function') {
      return status.getValue()
    }
  }
  
  // 如果是字符串类型
  if (typeof status === 'string') {
    // 处理枚举 name: "SUCCESS" -> 1, "FAILED" -> 0
    if (status === 'SUCCESS') return 1
    if (status === 'FAILED') return 0
    // 处理字符串数字: "1" -> 1, "0" -> 0
    const numValue = parseInt(status, 10)
    if (!isNaN(numValue)) {
      return numValue
    }
  }
  
  // 如果是原始数字
  return status
}

// 获取类型颜色（业务类型）
const getTypeColor = (type) => {
  const map = { 
    '1': 'blue', 
    '2': 'green', 
    '3': 'red', 
    '4': 'cyan',
    '5': 'purple',
    '6': 'orange',
    '0': 'default'
  }
  return map[type] || 'default'
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.current,
      size: pagination.pageSize,
      usernameKeyword: searchForm.operator || undefined,
      module: searchForm.module || undefined,
      businessType: searchForm.type || undefined,
      status: searchForm.status !== null && searchForm.status !== undefined ? searchForm.status : undefined,
      startTime: dateRange.value && dateRange.value[0] ? formatDate(dateRange.value[0]) : undefined,
      endTime: dateRange.value && dateRange.value[1] ? formatDate(dateRange.value[1]) : undefined
    }
    
    const res = await getOperLogList(params)
    if (res.code === 200 && res.data) {
      dataSource.value = res.data.records || []
      pagination.total = res.data.total || 0
      
      // 调试：打印第一条记录的状态字段
      if (dataSource.value.length > 0) {
        console.log('=== 操作日志数据调试 ===')
        console.log('第一条记录:', dataSource.value[0])
        console.log('status 原始值:', dataSource.value[0].status)
        console.log('status 类型:', typeof dataSource.value[0].status)
        console.log('getStatusValue 结果:', getStatusValue(dataSource.value[0].status))
        console.log('getOperStatusText 结果:', getOperStatusText(dataSource.value[0].status))
        console.log('getOperStatusBadge 结果:', getOperStatusBadge(dataSource.value[0].status))
        console.log('最终显示文本:', getOperStatusText(dataSource.value[0].status))
        console.log('========================')
      }
    } else {
      message.error(res.message || '加载失败')
      dataSource.value = []
      pagination.total = 0
    }
  } catch (error) {
    console.error('加载日志失败:', error)
    message.error('加载失败：' + (error.message || '未知错误'))
    dataSource.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  const year = date.$year || date.year()
  const month = String(date.$month + 1 || date.month() + 1).padStart(2, '0')
  const day = String(date.$date || date.date()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleSearch = () => {
  pagination.current = 1
  loadData()
}

const handleReset = () => {
  searchForm.operator = ''
  searchForm.module = ''
  searchForm.type = null
  searchForm.status = null
  dateRange.value = []
  handleSearch()
}

const handleViewDetail = async (record) => {
  try {
    const res = await getOperLogDetail(record.id)
    if (res.code === 200 && res.data) {
      Object.assign(currentRecord, res.data)
      
      // 调试：打印详情的状态字段
      console.log('=== 操作日志详情调试 ===')
      console.log('详情数据:', res.data)
      console.log('status 原始值:', res.data.status)
      console.log('status 类型:', typeof res.data.status)
      console.log('getStatusValue 结果:', getStatusValue(res.data.status))
      console.log('getOperStatusText 结果:', getOperStatusText(res.data.status))
      console.log('========================')
      
      detailModalVisible.value = true
    } else {
      message.error(res.message || '获取详情失败')
    }
  } catch (error) {
    console.error('获取详情失败:', error)
    message.error('获取详情失败：' + (error.message || '未知错误'))
  }
}

// 删除单条日志
const handleDeleteSingle = async (id) => {
  try {
    await deleteOperLog(id)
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
    await batchDeleteOperLog(selectedRowKeys.value)
    message.success(`已删除 ${selectedRowKeys.value.length} 条日志`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量删除失败:', error)
    message.error('批量删除失败：' + (error.message || '未知错误'))
  }
}

const handleExport = async () => {
  try {
    const params = {
      usernameKeyword: searchForm.operator || undefined,
      module: searchForm.module || undefined,
      businessType: searchForm.type || undefined,
      status: searchForm.status !== null && searchForm.status !== undefined ? searchForm.status : undefined,
      startTime: dateRange.value && dateRange.value[0] ? formatDate(dateRange.value[0]) : undefined,
      endTime: dateRange.value && dateRange.value[1] ? formatDate(dateRange.value[1]) : undefined
    }
    
    const response = await exportOperLog(params)
    
    // 创建下载链接
    const blob = new Blob([response], { type: 'text/csv;charset=UTF-8' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `operation_logs_${new Date().getTime()}.csv`
    link.click()
    window.URL.revokeObjectURL(url)
    
    message.success('导出成功')
  } catch (error) {
    console.error('导出失败:', error)
    message.error('导出失败：' + (error.message || '未知错误'))
  }
}

// 清空所有日志
const handleClearAll = async () => {
  Modal.confirm({
    title: '确认操作',
    content: '确定要清空所有操作日志吗？此操作不可恢复！',
    okText: '确认清空',
    cancelText: '取消',
    okType: 'danger',
    onOk: async () => {
      try {
        await clearAllOperLog()
        message.success('清空成功')
        loadData()
      } catch (error) {
        console.error('清空失败:', error)
        message.error('清空失败：' + (error.message || '未知错误'))
      }
    }
  })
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
  loadData()
})
</script>

<style lang="less" scoped>
.log-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}

// 表格样式优化
:deep(.ant-table) {
  // 固定列添加阴影效果
  .ant-table-cell-fix-left,
  .ant-table-cell-fix-right {
    box-shadow: 0 0 10px rgba(0, 0, 0, 0.05);
  }
  
  // ID 列字体调整
  .ant-table-cell[data-column-title="ID"] {
    font-family: 'Courier New', monospace;
    font-size: 12px;
    color: #666;
  }
  
  // 悬停时高亮整行
  .ant-table-tbody > tr:hover > td {
    background-color: #fafafa;
  }
}
</style>
