<template>
  <div class="file-list">
    <a-card :bordered="false">
      <!-- 统计卡片 -->
      <a-row :gutter="16" class="mb-4">
        <a-col :span="6">
          <a-card :bordered="false" class="stat-card">
            <a-statistic title="文件总数" :value="statistics.totalFiles || 0">
              <template #prefix>
                <file-outlined />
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
            <a-statistic title="博文附件" :value="getBizTypeCount(4) || 0">
              <template #prefix>
                <file-pdf-outlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card :bordered="false" class="stat-card">
            <a-statistic title="其他文件" :value="getOtherFilesCount() || 0">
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
            <a-select-option :value="3">用户头像</a-select-option>
            <a-select-option :value="4">博文附件</a-select-option>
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
          <template v-if="column.key === 'fileIcon'">
            <a-avatar :size="48" :style="{ backgroundColor: getFileTypeColor(record.fileType) }">
              <component :is="getFileTypeIcon(record.fileType)" />
            </a-avatar>
          </template>
          
          <template v-if="column.key === 'fileName'">
            <div>
              <div>{{ record.fileName }}</div>
              <div style="color: #999; font-size: 12px;">{{ record.fileUrl }}</div>
            </div>
          </template>
          
          <template v-if="column.key === 'fileType'">
            <a-tag :color="getFileTypeTagColor(record.fileType)">
              {{ getFileTypeName(record.fileType) }}
            </a-tag>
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
              <a @click="handlePreview(record)" v-if="canPreview(record.fileType, record.fileName)">预览</a>
              <a @click="handleDownload(record)" v-if="record.fileUrl">下载</a>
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
                title="确定删除该文件吗？删除后无法恢复！" 
                @confirm="handleDelete(record.id)"
              >
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 查看文件详情对话框 -->
    <a-modal
      v-model:open="viewModalVisible"
      :title="currentFile?.fileName || '文件详情'"
      width="800px"
      :footer="null"
    >
      <div v-if="currentFile" style="line-height: 1.8;">
        <div style="margin-bottom: 16px; text-align: center;">
          <a-avatar :size="120" :style="{ backgroundColor: getFileTypeColor(currentFile.fileType), fontSize: '48px' }">
            <component :is="getFileTypeIcon(currentFile.fileType)" />
          </a-avatar>
        </div>
        <a-divider />
        <a-descriptions :column="2" bordered>
          <a-descriptions-item label="文件名">
            {{ currentFile.fileName }}
          </a-descriptions-item>
          <a-descriptions-item label="文件类型">
            {{ currentFile.fileType }}
          </a-descriptions-item>
          <a-descriptions-item label="文件大小">
            {{ formatFileSize(currentFile.fileSize) }}
          </a-descriptions-item>
          <a-descriptions-item label="用户名">
            {{ currentFile.userId || '-' }}
          </a-descriptions-item>
          <a-descriptions-item label="业务类型">
            <a-tag :color="getBizTypeColor(currentFile.bizType)">
              {{ getBizTypeName(currentFile.bizType) }}
            </a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="审核状态">
            <a-tag :color="getAuditStatusColor(currentFile.auditStatus)">
              {{ getAuditStatusName(currentFile.auditStatus) }}
            </a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="上传时间" :span="2">
            {{ formatDate(currentFile.createTime) }}
          </a-descriptions-item>
          <a-descriptions-item label="文件路径" :span="2">
            {{ currentFile.fileUrl }}
          </a-descriptions-item>
          <a-descriptions-item label="审核备注" :span="2" v-if="currentFile.auditRemark">
            {{ currentFile.auditRemark }}
          </a-descriptions-item>
        </a-descriptions>
        <div style="margin-top: 16px; text-align: right;">
          <a-button type="primary" @click="handleDownload(currentFile)" v-if="currentFile.fileUrl">
            <download-outlined />
            下载文件
          </a-button>
        </div>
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
        description="此操作将永久删除选中的文件资源，且无法恢复。请谨慎操作！"
        type="warning"
        show-icon
        style="margin-bottom: 16px;"
      />
      <p>已选择 <strong>{{ selectedRowKeys.length }}</strong> 个文件资源</p>
    </a-modal>

    <!-- 文件预览对话框 -->
    <a-modal
      v-model:open="previewModalVisible"
      :title="previewInfo?.fileName || '文件预览'"
      width="90%"
      :footer="null"
      :body-style="{ padding: 0, height: '75vh', overflow: 'auto' }"
    >
      <div v-if="previewInfo" class="preview-container">
        <!-- PDF 预览 -->
        <div v-if="previewInfo.previewType === 'pdf'" class="pdf-preview-wrapper">
          <!-- 错误提示 -->
          <a-alert
            v-if="pdfLoadError"
            type="error"
            message="PDF 加载失败"
            :description="pdfLoadError"
            show-icon
            style="margin: 16px"
          />
          
          <!-- PDF iframe - 直接使用浏览器原生 PDF 阅读器 -->
          <iframe 
            v-show="!pdfLoadError"
            :src="getFullFileUrl(previewInfo.fileUrl)" 
            style="width: 100%; height: 75vh; border: none;"
            @error="handlePdfError"
          />
        </div>
        
        <!-- 文本文件预览 -->
        <div v-else-if="previewInfo.previewType === 'text'" class="text-preview">
          <a-spin :spinning="textLoading">
            <pre v-if="textContent" class="text-content">{{ textContent }}</pre>
            <a-empty v-else description="暂无内容" />
          </a-spin>
        </div>
        
        <!-- Office 文件预览（Word、Excel、PPT） -->
        <div v-else-if="previewInfo.previewType === 'office'" class="unsupported-preview">
          <a-result
            status="info"
            title="暂时无法预览，请下载查看"
            sub-title="Office 文档暂不支持在线预览，请下载后使用本地软件打开"
          >
            <template #extra>
              <a-space>
                <a-button type="primary" @click="handleDownload(previewInfo)">
                  <download-outlined />
                  下载文件
                </a-button>
                <a-button @click="previewModalVisible = false">
                  关闭
                </a-button>
              </a-space>
            </template>
          </a-result>
        </div>
        
        <!-- 不支持预览的文件类型 -->
        <div v-else class="unsupported-preview">
          <a-result
            status="warning"
            title="该文件类型暂不支持在线预览"
            sub-title="请下载后在本地查看"
          >
            <template #extra>
              <a-button type="primary" @click="handleDownload(previewInfo)">
                <download-outlined />
                下载文件
              </a-button>
            </template>
          </a-result>
        </div>
      </div>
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
  FileOutlined, 
  DatabaseOutlined, 
  FilePdfOutlined, 
  FolderOutlined,
  SearchOutlined,
  DeleteOutlined,
  ReloadOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  DownloadOutlined,
  FileExcelOutlined,
  FileWordOutlined,
  FileZipOutlined,
  FileTextOutlined
} from '@ant-design/icons-vue'
import { getFileList, deleteFile, batchDeleteFiles, getFileStatistics, auditResource, batchAuditResources, getFilePreviewInfo, convertOfficeToHtml } from '@/api/media'

const loading = ref(false)
const viewModalVisible = ref(false)
const previewModalVisible = ref(false)
const showBatchDeleteModal = ref(false)
const rejectModalVisible = ref(false)
const batchDeleteLoading = ref(false)
const rejectLoading = ref(false)
const textLoading = ref(false)
const officeLoading = ref(false)
const pdfLoadError = ref('')
const selectedRowKeys = ref([])
const currentFile = ref(null)
const previewInfo = ref(null)
const textContent = ref('')
const officeHtmlContent = ref('')
const currentRejectFile = ref(null)
const rejectReason = ref('')
const isBatchReject = ref(false)

const statistics = ref({
  totalFiles: 0,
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
  { title: '图标', key: 'fileIcon', width: 100, fixed: 'left' },
  { title: '文件名', key: 'fileName', width: 300, fixed: 'left' },
  { title: '用户名', dataIndex: 'userId', key: 'userId', width: 150 },
  { title: '文件类型', key: 'fileType', width: 150 },
  { title: '文件大小', key: 'fileSize', width: 120 },
  { title: '业务类型', key: 'bizType', width: 120 },
  { title: '审核状态', key: 'auditStatus', width: 120 },
  { title: '上传时间', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 250, fixed: 'right' }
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
    const res = await getFileStatistics()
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
    const res = await getFileList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      fileName: searchForm.fileName || undefined,
      userId: searchForm.userId || undefined,
      bizType: searchForm.bizType || undefined,
      auditStatus: searchForm.auditStatus || undefined
    })
    
    if (res.code === 200) {
      dataSource.value = res.data.records || []
      pagination.total = res.data.total || 0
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
  currentFile.value = record
  viewModalVisible.value = true
}

// 判断文件是否支持预览
const canPreview = (fileType, fileName) => {
  // 如果fileType为空，尝试从文件名中提取扩展名
  if (!fileType && fileName) {
    const ext = fileName.split('.').pop()?.toLowerCase()
    if (ext) {
      const previewableExts = ['pdf', 'txt', 'text', 'csv', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx']
      const canPreviewResult = previewableExts.includes(ext)
      console.log('🔍 [预览判断] 从文件名提取', { fileName, ext, canPreview: canPreviewResult })
      return canPreviewResult
    }
    return false
  }
  
  if (!fileType) {
    console.log('🔍 [预览判断] fileType为空')
    return false
  }
  
  const ext = getFileExtension(fileType, fileName)
  const previewableExts = ['pdf', 'txt', 'text', 'csv', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx']
  const canPreviewResult = previewableExts.includes(ext.toLowerCase())
  
  console.log('🔍 [预览判断]', {
    fileType,
    fileName,
    extractedExt: ext,
    canPreview: canPreviewResult,
    previewableExts
  })
  
  return canPreviewResult
}

// 获取文件扩展名
const getFileExtension = (fileType, fileName = '') => {
  if (!fileType && !fileName) return ''
  
  // 🔥 处理中文文件类型描述
  const chineseTypeMap = {
    'PDF文档': 'pdf',
    'Word文档': 'docx',
    'Excel表格': 'xlsx',
    'PPT演示': 'pptx',
    '文本文件': 'txt',
    'CSV文件': 'csv',
    '压缩文件': 'zip'
  }
  
  if (fileType && chineseTypeMap[fileType]) {
    return chineseTypeMap[fileType]
  }
  
  // 支持简短格式：file/docx
  if (fileType && fileType.startsWith('file/')) {
    return fileType.substring(5)
  }
  
  // MIME Type 格式：application/pdf
  if (fileType && fileType.includes('/')) {
    const parts = fileType.split('/')
    if (parts.length > 1) {
      let subType = parts[1]
      // 🔥 特殊处理 text/plain -> txt
      if (parts[0] === 'text' && subType === 'plain') return 'txt'
      if (parts[0] === 'text' && subType === 'csv') return 'csv'
      // 处理特殊情况
      if (subType.includes('wordprocessingml.document')) return 'docx'
      if (subType.includes('spreadsheetml.sheet')) return 'xlsx'
      if (subType.includes('presentationml.presentation')) return 'pptx'
      if (subType === 'msword') return 'doc'
      if (subType === 'vnd.ms-excel') return 'xls'
      if (subType === 'vnd.ms-powerpoint') return 'ppt'
      return subType
    }
  }
  
  // 🔥 备选方案：从文件名中提取扩展名
  if (fileName) {
    const lastDotIndex = fileName.lastIndexOf('.')
    if (lastDotIndex > 0 && lastDotIndex < fileName.length - 1) {
      return fileName.substring(lastDotIndex + 1).toLowerCase()
    }
  }
  
  // 最后返回原始 fileType
  return fileType || ''
}

// 打开文件预览
const handlePreview = async (record) => {
  try {
    const res = await getFilePreviewInfo(record.id)
    if (res.code === 200) {
      previewInfo.value = res.data
      previewModalVisible.value = true
      pdfLoadError.value = ''
      officeHtmlContent.value = ''
      
      // 🔥 调试信息：打印预览信息
      console.log('📄 [文件预览] 预览信息:', res.data)
      console.log('📄 [文件预览] fileUrl:', res.data.fileUrl)
      console.log('📄 [文件预览] 完整URL:', getFullFileUrl(res.data.fileUrl))
      console.log('📄 [文件预览] 当前环境:', import.meta.env.DEV ? '开发环境' : '生产环境')
      
      // 如果是文本文件，加载内容
      if (res.data.previewType === 'text') {
        await loadTextContent(record.fileUrl)
      }
      
      // Office 文件和压缩文件不再自动加载，直接显示下载提示
    } else {
      message.error(res.message || '获取预览信息失败')
    }
  } catch (error) {
    console.error('获取预览信息失败:', error)
    message.error('获取预览信息失败')
  }
}

// 加载 Office 文件的 HTML 内容（本地转换，无需联网）
const loadOfficeHtml = async (fileId) => {
  officeLoading.value = true
  officeHtmlContent.value = ''
  
  try {
    const res = await convertOfficeToHtml(fileId)
    if (res.code === 200 && res.data.htmlContent) {
      officeHtmlContent.value = res.data.htmlContent
      console.log('✅ [Office转换] 转换成功')
    } else {
      throw new Error(res.message || '转换失败')
    }
  } catch (error) {
    console.error('❌ [Office转换] 转换失败:', error)
    message.error('Office 文件转换失败: ' + (error.message || '未知错误'))
    officeHtmlContent.value = '<div style="padding: 40px; text-align: center; color: #999;">文件转换失败，请尝试下载后查看</div>'
  } finally {
    officeLoading.value = false
  }
}

// 加载文本文件内容
const loadTextContent = async (fileUrl) => {
  textLoading.value = true
  textContent.value = ''
  
  try {
    const fullUrl = getFullFileUrl(fileUrl)
    const response = await fetch(fullUrl)
    
    if (!response.ok) {
      throw new Error('文件读取失败')
    }
    
    const text = await response.text()
    // 限制显示长度，避免过大文件导致页面卡顿
    textContent.value = text.length > 50000 ? text.substring(0, 50000) + '\n\n...（文件过大，仅显示前50000字符）' : text
  } catch (error) {
    console.error('加载文本内容失败:', error)
    message.error('加载文本内容失败')
    textContent.value = '无法加载文件内容，请尝试下载后查看'
  } finally {
    textLoading.value = false
  }
}

// 获取完整的文件 URL
const getFullFileUrl = (url) => {
  if (!url) {
    console.warn('⚠️ [URL转换] URL为空')
    return ''
  }
  
  // 如果已经是完整 URL，直接返回
  if (url.startsWith('http://') || url.startsWith('https://')) {
    console.log('🔗 [URL转换] 已是完整URL，直接返回:', url)
    return url
  }
  
  // 开发环境：直接使用相对路径，由 Vite 代理处理
  if (import.meta.env.DEV) {
    const devUrl = url.startsWith('/') ? url : '/' + url
    console.log('🔗 [URL转换] 开发环境，使用代理URL:', devUrl)
    return devUrl
  }
  
  // 生产环境：拼接基础 URL
  const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
  const fullUrl = url.startsWith('/') ? baseUrl + url : baseUrl + '/' + url
  
  console.log('🔗 [URL转换] 生产环境，完整URL:', fullUrl)
  console.log('🔗 [URL转换] - 原始URL:', url)
  console.log('🔗 [URL转换] - 基础URL:', baseUrl)
  
  return fullUrl
}

// PDF 加载失败
const handlePdfError = () => {
  console.error('❌ [PDF] 加载失败，URL:', getFullFileUrl(previewInfo.value?.fileUrl))
  const fullUrl = getFullFileUrl(previewInfo.value?.fileUrl)
  pdfLoadError.value = `无法加载 PDF 文件，请检查：
1. 文件 URL: ${fullUrl}
2. 尝试直接访问该 URL 是否可用
3. 检查后端文件服务是否正常运行`
}

// 获取 Office 在线预览 URL（使用微软 Office Online Viewer）
const getOfficeViewerUrl = (fileUrl) => {
  const fullUrl = getFullFileUrl(fileUrl)
  
  // 🔥 开发环境提示：微软 Office Online Viewer 无法访问本地 localhost
  if (import.meta.env.DEV) {
    console.warn('⚠️ [Office预览] 开发环境下微软 Office Online Viewer 无法访问本地文件')
    console.warn('⚠️ [Office预览] 文件URL:', fullUrl)
    console.warn('⚠️ [Office预览] 建议：请下载文件后在本地使用 Office 软件打开')
    
    // 返回一个提示页面（而不是微软服务）
    return 'data:text/html;charset=utf-8,' + encodeURIComponent(`
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="UTF-8">
        <style>
          body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100vh;
            margin: 0;
            background: #f5f5f5;
            color: #333;
          }
          .container {
            text-align: center;
            padding: 40px;
            background: white;
            border-radius: 8px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.1);
            max-width: 500px;
          }
          .icon {
            font-size: 64px;
            margin-bottom: 20px;
          }
          h2 {
            margin: 0 0 10px 0;
            color: #1890ff;
          }
          p {
            color: #666;
            line-height: 1.6;
            margin: 10px 0;
          }
          .tip {
            background: #fff7e6;
            border: 1px solid #ffd591;
            padding: 12px;
            border-radius: 4px;
            margin: 20px 0;
            font-size: 14px;
          }
        </style>
      </head>
      <body>
        <div class="container">
          <div class="icon">📊</div>
          <h2>开发环境预览限制</h2>
          <p>微软 Office Online Viewer 无法访问本地开发服务器的文件</p>
          <div class="tip">
            💡 <strong>解决方案：</strong><br>
            1. 点击"下载文件"按钮下载后本地查看<br>
            2. 或部署到生产环境后使用在线预览功能
          </div>
          <p style="font-size: 12px; color: #999;">文件路径：${fullUrl}</p>
        </div>
      </body>
      </html>
    `)
  }
  
  // 生产环境：使用微软 Office Online Viewer
  return `https://view.officeapps.live.com/op/embed.aspx?src=${encodeURIComponent(fullUrl)}`
}

const handleDownload = (record) => {
  if (!record.fileUrl) {
    message.warning('文件链接不存在')
    return
  }
  
  // 创建隐藏的 a 标签进行下载
  const link = document.createElement('a')
  link.href = getFileUrl(record.fileUrl)
  link.download = record.fileName
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  message.success('开始下载')
}

const handleDelete = async (id) => {
  try {
    await deleteFile(id)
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
    await batchDeleteFiles(selectedRowKeys.value)
    message.success(`已删除 ${selectedRowKeys.value.length} 个文件资源`)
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

// 获取其他文件数量（默认 + 用户头像）
const getOtherFilesCount = () => {
  const defaultCount = statistics.value.bizTypeStats?.[1] || 0
  const avatarCount = statistics.value.bizTypeStats?.[3] || 0
  return defaultCount + avatarCount
}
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
  const type = Number(bizType)
  const typeMap = {
    1: '默认',
    3: '用户头像',
    4: '博文附件'
  }
  return typeMap[type] || '未知'
}

// 获取业务类型颜色
const getBizTypeColor = (bizType) => {
  const type = Number(bizType)
  const colorMap = {
    1: 'default',
    3: 'green',
    4: 'blue'
  }
  return colorMap[type] || 'default'
}

// 获取文件类型名称
const getFileTypeName = (fileType) => {
  if (!fileType) return '未知'
  
  // 🔥 支持简短格式（如：file/docx, file/pdf）
  if (fileType.startsWith('file/')) {
    const ext = fileType.split('/')[1]
    const shortTypeMap = {
      'pdf': 'PDF文档',
      'doc': 'Word文档',
      'docx': 'Word文档',
      'xls': 'Excel表格',
      'xlsx': 'Excel表格',
      'ppt': 'PPT演示',
      'pptx': 'PPT演示',
      'txt': '文本文件',
      'csv': 'CSV文件',
      'zip': '压缩文件',
      'rar': '压缩文件',
      '7z': '压缩文件',
      'gz': '压缩文件'
    }
    return shortTypeMap[ext] || ext.toUpperCase() + '文件'
  }
  
  // 兼容旧的 MIME Type 格式
  const typeMap = {
    'application/pdf': 'PDF文档',
    'application/msword': 'Word文档',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document': 'Word文档',
    'application/vnd.ms-excel': 'Excel表格',
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet': 'Excel表格',
    'application/zip': '压缩文件',
    'application/x-rar-compressed': '压缩文件',
    'text/plain': '文本文件'
  }
  
  return typeMap[fileType] || fileType.split('/')[1]?.toUpperCase() || '文件'
}

// 获取文件类型标签颜色
const getFileTypeTagColor = (fileType) => {
  if (!fileType) return 'default'
  
  // 🔥 支持简短格式
  if (fileType.startsWith('file/')) {
    const ext = fileType.split('/')[1]
    if (ext === 'pdf') return 'red'
    if (['doc', 'docx'].includes(ext)) return 'blue'
    if (['xls', 'xlsx'].includes(ext)) return 'green'
    if (['ppt', 'pptx'].includes(ext)) return 'orange'
    if (['zip', 'rar', '7z', 'gz'].includes(ext)) return 'orange'
    if (['txt', 'csv'].includes(ext)) return 'cyan'
    return 'default'
  }
  
  // 兼容旧的 MIME Type 格式
  if (fileType.includes('pdf')) return 'red'
  if (fileType.includes('word') || fileType.includes('document')) return 'blue'
  if (fileType.includes('excel') || fileType.includes('sheet')) return 'green'
  if (fileType.includes('zip') || fileType.includes('rar')) return 'orange'
  if (fileType.includes('text')) return 'cyan'
  
  return 'default'
}

// 获取文件类型图标
const getFileTypeIcon = (fileType) => {
  if (!fileType) return FileOutlined
  
  // 🔥 支持简短格式
  if (fileType.startsWith('file/')) {
    const ext = fileType.split('/')[1]
    if (ext === 'pdf') return FileOutlined
    if (['doc', 'docx'].includes(ext)) return FileWordOutlined
    if (['xls', 'xlsx'].includes(ext)) return FileExcelOutlined
    if (['ppt', 'pptx'].includes(ext)) return FileTextOutlined
    if (['zip', 'rar', '7z', 'gz'].includes(ext)) return FileZipOutlined
    if (['txt', 'csv'].includes(ext)) return FileTextOutlined
    return FileOutlined
  }
  
  // 兼容旧的 MIME Type 格式
  if (fileType.includes('pdf')) return FileOutlined
  if (fileType.includes('word') || fileType.includes('document')) return FileWordOutlined
  if (fileType.includes('excel') || fileType.includes('sheet')) return FileExcelOutlined
  if (fileType.includes('zip') || fileType.includes('rar')) return FileZipOutlined
  if (fileType.includes('text')) return FileTextOutlined
  
  return FileOutlined
}

// 获取文件类型背景色
const getFileTypeColor = (fileType) => {
  if (!fileType) return '#1890ff'
  
  // 🔥 支持简短格式
  if (fileType.startsWith('file/')) {
    const ext = fileType.split('/')[1]
    if (ext === 'pdf') return '#ff4d4f'
    if (['doc', 'docx'].includes(ext)) return '#1890ff'
    if (['xls', 'xlsx'].includes(ext)) return '#52c41a'
    if (['ppt', 'pptx'].includes(ext)) return '#fa8c16'
    if (['zip', 'rar', '7z', 'gz'].includes(ext)) return '#fa8c16'
    if (['txt', 'csv'].includes(ext)) return '#13c2c2'
    return '#1890ff'
  }
  
  // 兼容旧的 MIME Type 格式
  if (fileType.includes('pdf')) return '#ff4d4f'
  if (fileType.includes('word') || fileType.includes('document')) return '#1890ff'
  if (fileType.includes('excel') || fileType.includes('sheet')) return '#52c41a'
  if (fileType.includes('zip') || fileType.includes('rar')) return '#fa8c16'
  if (fileType.includes('text')) return '#13c2c2'
  
  return '#1890ff'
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

// 获取文件完整URL
const getFileUrl = (url) => {
  if (!url) return ''
  
  // 如果已经是完整 URL（http/https），直接返回
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  
  // 如果是相对路径（以 /files/ 开头）
  if (url.startsWith('/files/')) {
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
  currentRejectFile.value = record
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
      await auditResource(currentRejectFile.value.id, {
        auditStatus: 3,
        remark: rejectReason.value
      })
      message.success('已拒绝该资源')
      rejectModalVisible.value = false
      currentRejectFile.value = null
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
  currentRejectFile.value = null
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
    currentRejectFile.value = null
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
.file-list {
  .mb-4 {
    margin-bottom: 16px;
  }
  
  .stat-card {
    :deep(.ant-card-body) {
      padding: 20px;
    }
  }
}

.preview-container {
  width: 100%;
  height: 100%;
  
  .text-preview {
    padding: 16px;
    height: 75vh;
    overflow: auto;
    background-color: #f5f5f5;
    
    .text-content {
      white-space: pre-wrap;
      word-wrap: break-word;
      font-family: 'Courier New', monospace;
      font-size: 14px;
      line-height: 1.6;
      color: #333;
      background: white;
      padding: 16px;
      border-radius: 4px;
      max-height: calc(75vh - 32px);
      overflow: auto;
    }
  }
  
  .office-preview {
    padding: 0;
    height: 75vh;
    overflow: auto;
    background-color: #f5f5f5;
    
    .office-html-content {
      // LibreOffice 转换的 HTML 已经有完整的样式
      width: 100%;
      min-height: 100%;
      
      :deep(*) {
        box-sizing: border-box;
      }
      
      :deep(table) {
        width: 100%;
        border-collapse: collapse;
        margin: 15px 0;
        background: white;
        
        th, td {
          border: 1px solid #ddd;
          padding: 10px;
          text-align: left;
        }
        
        th {
          background-color: #f5f5f5;
          font-weight: bold;
        }
        
        tr:hover {
          background-color: #f9f9f9;
        }
      }
      
      :deep(p) {
        margin: 10px 0;
        line-height: 1.8;
      }
      
      :deep(h1), :deep(h2), :deep(h3), :deep(h4), :deep(h5), :deep(h6) {
        margin: 20px 0 10px 0;
        color: #2c3e50;
        font-weight: 600;
      }
      
      :deep(img) {
        max-width: 100%;
        height: auto;
        display: block;
        margin: 10px 0;
      }
      
      :deep(.document-container) {
        max-width: 1200px;
        margin: 0 auto;
        padding: 40px;
        background: white;
        box-shadow: 0 2px 8px rgba(0,0,0,0.1);
      }
    }
  }
  
  .unsupported-preview {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 75vh;
  }
}
</style>
