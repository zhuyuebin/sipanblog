<template>
  <div class="image-list">
    <a-card :bordered="false">
      <!-- 统计卡片 -->
      <a-row :gutter="16" class="mb-4">
        <a-col :span="6">
          <a-card :bordered="false" class="stat-card">
            <a-statistic title="图片总数" :value="statistics.totalImages || 0">
              <template #prefix>
                <picture-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card :bordered="false" class="stat-card">
            <a-statistic title="总占用空间" :value="statistics.totalSizeMB || '0.00'" suffix="MB">
              <template #prefix>
                <database-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card :bordered="false" class="stat-card">
            <a-statistic title="博文图片" :value="getBizTypeCount(2) || 0">
              <template #prefix>
                <file-image-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card :bordered="false" class="stat-card">
            <a-statistic title="其他图片" :value="getOtherImagesCount() || 0">
              <template #prefix>
                <folder-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
      </a-row>

      <!-- 审核统计卡片 -->
      <a-row :gutter="16" class="mb-4">
        <a-col :span="8">
          <a-card :bordered="false" class="stat-card">
            <a-statistic 
              title="待审核" 
              :value="getAuditStatusCount(1) || 0"
              :value-style="{ color: '#faad14' }"
            >
              <template #prefix>
                <clock-circle-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="8">
          <a-card :bordered="false" class="stat-card">
            <a-statistic 
              title="已通过" 
              :value="getAuditStatusCount(2) || 0"
              :value-style="{ color: '#52c41a' }"
            >
              <template #prefix>
                <check-circle-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="8">
          <a-card :bordered="false" class="stat-card">
            <a-statistic 
              title="已拒绝" 
              :value="getAuditStatusCount(3) || 0"
              :value-style="{ color: '#ff4d4f' }"
            >
              <template #prefix>
                <close-circle-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
      </a-row>

      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="文件名">
          <a-input v-model:value="searchForm.fileName" placeholder="请输入文件名" style="width: 200px" />
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="searchForm.userId" placeholder="请输入用户名" style="width: 150px" />
        </a-form-item>
        <a-form-item label="业务类型">
          <a-select v-model:value="searchForm.bizType" placeholder="请选择业务类型" style="width: 150px" allow-clear>
            <a-select-option :value="1">默认</a-select-option>
            <a-select-option :value="2">博文图片</a-select-option>
            <a-select-option :value="3">用户头像</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="审核状态">
          <a-select v-model:value="searchForm.auditStatus" placeholder="请选择审核状态" style="width: 150px" allow-clear>
            <a-select-option :value="1">待审核</a-select-option>
            <a-select-option :value="2">已通过</a-select-option>
            <a-select-option :value="3">已拒绝</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">
            <search-outlined />
            查询
          </a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button 
          type="primary"
          @click="handleBatchApprove" 
          :disabled="selectedRowKeys.length === 0"
        >
          <check-circle-outlined />
          批量通过
        </a-button>
        <a-button 
          @click="handleBatchReject" 
          style="margin-left: 8px"
          :disabled="selectedRowKeys.length === 0"
        >
          <close-circle-outlined />
          批量拒绝
        </a-button>
        <a-button 
          danger 
          @click="showBatchDeleteModal = true" 
          style="margin-left: 8px"
          :disabled="selectedRowKeys.length === 0"
        >
          <delete-outlined />
          批量删除
        </a-button>
        <a-button style="margin-left: 8px" @click="handleRefresh">
          <reload-outlined />
          刷新
        </a-button>
        <span v-if="selectedRowKeys.length > 0" style="margin-left: 16px; color: #1890ff;">
          已选择 {{ selectedRowKeys.length }} 条
        </span>
      </div>

      <!-- 表格 -->
      <a-table
        :columns="columns"
        :data-source="dataSource"
        :loading="loading"
        :row-selection="{ selectedRowKeys, onChange: onSelectChange }"
        :pagination="pagination"
        @change="handleTableChange"
        row-key="id"
        :scroll="{ x: 1200 }"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'preview'">
            <a-image
              :src="getImageUrl(record.fileUrl)"
              :width="60"
              :height="60"
              style="object-fit: cover; border-radius: 4px;"
              :preview="{
                src: getImageUrl(record.fileUrl)
              }"
            />
          </template>
          
          <template v-if="column.key === 'fileName'">
            <div>
              <div>{{ record.fileName }}</div>
              <div style="color: #999; font-size: 12px;">{{ record.fileUrl }}</div>
            </div>
          </template>
          
          <template v-if="column.key === 'fileSize'">
            {{ formatFileSize(record.fileSize) }}
          </template>
          

          
          <template v-if="column.key === 'bizType'">
            <a-tag :color="getBizTypeColor(record.bizType)">
              {{ getBizTypeName(record.bizType) }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'auditStatus'">
            <a-tag :color="getAuditStatusColor(record.auditStatus)">
              {{ getAuditStatusName(record.auditStatus) }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'createTime'">
            {{ formatDate(record.createTime) }}
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleView(record)">查看</a>
              <template v-if="record.auditStatus === 1">
                <a-popconfirm 
                  title="确定通过该资源吗？" 
                  @confirm="handleApprove(record.id)"
                >
                  <a style="color: #52c41a">通过</a>
                </a-popconfirm>
                <a-popconfirm 
                  title="确定拒绝该资源吗？" 
                  @confirm="handleReject(record)"
                >
                  <a style="color: #ff4d4f">拒绝</a>
                </a-popconfirm>
              </template>
              <template v-else>
                <span style="color: #999">已审核</span>
              </template>
              <a-popconfirm 
                title="确定删除该图片吗？删除后无法恢复！" 
                @confirm="handleDelete(record.id)"
              >
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 查看图片详情对话框 -->
    <a-modal
      v-model:open="viewModalVisible"
      :title="currentImage?.fileName || '图片详情'"
      width="800px"
      :footer="null"
    >
      <div v-if="currentImage" style="line-height: 1.8;">
        <div style="margin-bottom: 16px;">
          <a-image
            :src="getImageUrl(currentImage.fileUrl)"
            style="max-width: 100%; max-height: 400px; object-fit: contain;"
          />
        </div>
        <a-divider />
        <a-descriptions :column="2" bordered>
          <a-descriptions-item label="文件名">
            {{ currentImage.fileName }}
          </a-descriptions-item>
          <a-descriptions-item label="文件类型">
            {{ currentImage.fileType }}
          </a-descriptions-item>
          <a-descriptions-item label="文件大小">
            {{ formatFileSize(currentImage.fileSize) }}
          </a-descriptions-item>
          <a-descriptions-item label="尺寸">
            {{ currentImage.width && currentImage.height ? `${currentImage.width} x ${currentImage.height}` : '-' }}
          </a-descriptions-item>
          <a-descriptions-item label="用户名">
            {{ currentImage.userId || '-' }}
          </a-descriptions-item>
          <a-descriptions-item label="业务类型">
            <a-tag :color="getBizTypeColor(currentImage.bizType)">
              {{ getBizTypeName(currentImage.bizType) }}
            </a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="上传时间" :span="2">
            {{ formatDate(currentImage.createTime) }}
          </a-descriptions-item>
          <a-descriptions-item label="文件路径" :span="2">
            {{ currentImage.fileUrl }}
          </a-descriptions-item>
        </a-descriptions>
      </div>
    </a-modal>

    <!-- 批量删除确认对话框 -->
    <a-modal
      v-model:open="showBatchDeleteModal"
      title="批量删除确认"
      width="400px"
      @ok="handleBatchDeleteConfirm"
      :confirm-loading="batchDeleteLoading"
    >
      <a-alert
        message="警告"
        description="此操作将永久删除选中的图片资源，且无法恢复。请谨慎操作！"
        type="warning"
        show-icon
        style="margin-bottom: 16px;"
      />
      <p>已选择 <strong>{{ selectedRowKeys.length }}</strong> 个图片资源</p>
    </a-modal>

    <!-- 拒绝原因对话框 -->
    <a-modal
      v-model:open="rejectModalVisible"
      title="拒绝原因"
      width="500px"
      @ok="handleRejectConfirm"
      :confirm-loading="rejectLoading"
    >
      <a-form :label-col="{ span: 4 }">
        <a-form-item label="拒绝原因" required>
          <a-textarea 
            v-model:value="rejectReason" 
            placeholder="请输入拒绝原因，将通知上传用户" 
            :rows="4"
            :maxlength="500"
            show-count
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { 
  PictureOutlined, 
  DatabaseOutlined, 
  FileImageOutlined, 
  FolderOutlined,
  SearchOutlined,
  DeleteOutlined,
  ReloadOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined
} from '@ant-design/icons-vue'
import { getImageList, deleteImage, batchDeleteImages, getMediaStatistics, auditResource, batchAuditResources } from '@/api/media'

const loading = ref(false)
const viewModalVisible = ref(false)
const showBatchDeleteModal = ref(false)
const rejectModalVisible = ref(false)
const batchDeleteLoading = ref(false)
const rejectLoading = ref(false)
const selectedRowKeys = ref([])
const currentImage = ref(null)
const currentRejectImage = ref(null)
const rejectReason = ref('')
const isBatchReject = ref(false)

const statistics = ref({
  totalImages: 0,
  totalSizeMB: '0.00',
  bizTypeStats: {}
})

const searchForm = reactive({
  fileName: '',
  userId: '',
  bizType: null,
  auditStatus: null
})

const columns = [
  { title: '预览', key: 'preview', width: 100, fixed: 'left' },
  { title: '文件名', key: 'fileName', width: 300, fixed: 'left' },
  { title: '用户名', dataIndex: 'userId', key: 'userId', width: 150 },
  { title: '文件大小', key: 'fileSize', width: 120 },
  { title: '业务类型', key: 'bizType', width: 120 },
  { title: '审核状态', key: 'auditStatus', width: 120 },
  { title: '上传时间', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 200, fixed: 'right' }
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

// 加载统计数据
const loadStatistics = async () => {
  try {
    const res = await getMediaStatistics()
    if (res.code === 200) {
      statistics.value = res.data
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await getImageList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      fileName: searchForm.fileName || undefined,
      userId: searchForm.userId || undefined,
      bizType: searchForm.bizType || undefined
    })
    
    if (res.code === 200) {
      dataSource.value = res.data.records || []
      pagination.total = res.data.total || 0
      
      // 🔍 调试日志：检查第一条数据的 bizType 类型
      if (dataSource.value.length > 0) {
        console.log('📊 [ImageList] 第一条数据的 bizType:', dataSource.value[0].bizType, '类型:', typeof dataSource.value[0].bizType)
      }
    } else {
      message.error(res.message || '获取数据失败')
    }
  } catch (error) {
    console.error('获取数据失败:', error)
    message.error('系统繁忙，请稍后重试')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadData()
}

const handleReset = () => {
  searchForm.fileName = ''
  searchForm.userId = ''
  searchForm.bizType = null
  searchForm.auditStatus = null
  handleSearch()
}

const handleRefresh = () => {
  loadData()
  loadStatistics()
  message.success('刷新成功')
}

const handleView = (record) => {
  currentImage.value = record
  viewModalVisible.value = true
}

const handleDelete = async (id) => {
  try {
    await deleteImage(id)
    message.success('删除成功')
    loadData()
    loadStatistics()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
}

const handleBatchDeleteConfirm = async () => {
  try {
    batchDeleteLoading.value = true
    await batchDeleteImages(selectedRowKeys.value)
    message.success(`已删除 ${selectedRowKeys.value.length} 个图片资源`)
    selectedRowKeys.value = []
    showBatchDeleteModal.value = false
    loadData()
    loadStatistics()
  } catch (error) {
    console.error('批量删除失败:', error)
    message.error('批量删除失败')
  } finally {
    batchDeleteLoading.value = false
  }
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
  // 翻页时清空选择
  selectedRowKeys.value = []
}

const onSelectChange = (keys) => {
  selectedRowKeys.value = keys
}

// 获取业务类型数量
const getBizTypeCount = (bizType) => {
  return statistics.value.bizTypeStats?.[bizType] || 0
}

// 获取其他图片数量（默认 + 用户头像）
const getOtherImagesCount = () => {
  const defaultCount = statistics.value.bizTypeStats?.[1] || 0
  const avatarCount = statistics.value.bizTypeStats?.[3] || 0
  return defaultCount + avatarCount
}

// 获取审核状态数量
const getAuditStatusCount = (auditStatus) => {
  return statistics.value.auditStatusStats?.[auditStatus] || 0
}

// 获取审核状态名称
const getAuditStatusName = (auditStatus) => {
  const type = Number(auditStatus)
  const statusMap = {
    1: '待审核',
    2: '已通过',
    3: '已拒绝'
  }
  return statusMap[type] || '未知'
}

// 获取审核状态颜色
const getAuditStatusColor = (auditStatus) => {
  const type = Number(auditStatus)
  const colorMap = {
    1: 'warning',
    2: 'success',
    3: 'error'
  }
  return colorMap[type] || 'default'
}

// 获取业务类型名称
const getBizTypeName = (bizType) => {
  // 确保 bizType 是数字类型
  const type = Number(bizType)
  const typeMap = {
    1: '默认',
    2: '博文图片',
    3: '用户头像'
  }
  return typeMap[type] || '未知'
}

// 获取业务类型颜色
const getBizTypeColor = (bizType) => {
  // 确保 bizType 是数字类型
  const type = Number(bizType)
  const colorMap = {
    1: 'default',
    2: 'blue',
    3: 'green'
  }
  return colorMap[type] || 'default'
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return (bytes / Math.pow(k, i)).toFixed(2) + ' ' + sizes[i]
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

// 获取图片完整URL
const getImageUrl = (url) => {
  if (!url) return ''
  
  // 如果已经是完整 URL（http/https），直接返回
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  
  // 如果是相对路径（以 /files/ 开头）
  if (url.startsWith('/files/')) {
    // 开发环境：直接使用相对路径，由 Vite 代理转发
    // 生产环境：需要拼接完整的域名
    const baseUrl = import.meta.env.VITE_API_BASE_URL || ''
    return baseUrl + url
  }
  
  // 其他情况，尝试拼接基础 URL
  const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
  return url.startsWith('/') ? baseUrl + url : baseUrl + '/' + url
}

// 通过审核
const handleApprove = async (id) => {
  try {
    await auditResource(id, { auditStatus: 2 })
    message.success('审核通过')
    loadData()
    loadStatistics()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

// 打开拒绝对话框
const handleReject = (record) => {
  currentRejectImage.value = record
  rejectReason.value = ''
  rejectModalVisible.value = true
}

// 确认拒绝
const handleRejectConfirm = async () => {
  if (!rejectReason.value || rejectReason.value.trim() === '') {
    message.warning('请输入拒绝原因')
    return
  }
  
  try {
    rejectLoading.value = true
    
    if (isBatchReject.value) {
      // 批量拒绝
      await handleBatchRejectSubmit()
    } else {
      // 单条拒绝
      await auditResource(currentRejectImage.value.id, {
        auditStatus: 3,
        remark: rejectReason.value
      })
      message.success('已拒绝该资源')
      rejectModalVisible.value = false
      currentRejectImage.value = null
      rejectReason.value = ''
      loadData()
      loadStatistics()
    }
  } catch (error) {
    console.error('拒绝失败:', error)
    message.error('拒绝失败')
  } finally {
    rejectLoading.value = false
  }
}

// 批量通过
const handleBatchApprove = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请至少选择一条记录')
    return
  }
  
  try {
    const response = await batchAuditResources({
      resourceIds: selectedRowKeys.value,
      auditStatus: 2,
      remark: '批量审核通过'
    })
    
    message.success(`批量通过成功：${response.data.success}条`)
    selectedRowKeys.value = []
    loadData()
    loadStatistics()
  } catch (error) {
    console.error('批量通过失败:', error)
    message.error(error.response?.data?.message || '批量审核失败')
  }
}

// 批量拒绝
const handleBatchReject = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请至少选择一条记录')
    return
  }
  
  // 打开拒绝原因对话框
  currentRejectImage.value = null
  rejectReason.value = ''
  rejectModalVisible.value = true
  isBatchReject.value = true
}

// 批量拒绝提交
const handleBatchRejectSubmit = async () => {
  try {
    const response = await batchAuditResources({
      resourceIds: selectedRowKeys.value,
      auditStatus: 3,
      remark: rejectReason.value
    })
    
    message.success(`批量拒绝成功：${response.data.success}条`)
    rejectModalVisible.value = false
    selectedRowKeys.value = []
    currentRejectImage.value = null
    rejectReason.value = ''
    isBatchReject.value = false
    loadData()
    loadStatistics()
  } catch (error) {
    console.error('批量拒绝失败:', error)
    message.error(error.response?.data?.message || '批量审核失败')
  }
}

onMounted(() => {
  loadData()
  loadStatistics()
})
</script>

<style lang="less" scoped>
.image-list {
  .mb-4 {
    margin-bottom: 16px;
  }
  
  .stat-card {
    :deep(.ant-card-body) {
      padding: 20px;
    }
  }
}
</style>
