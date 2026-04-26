<template>
  <div class="audit-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="姓名">
          <a-input v-model:value="searchForm.realname" placeholder="请输入姓名" style="width: 150px" />
        </a-form-item>
        <a-form-item label="身份证号">
          <a-input v-model:value="searchForm.idCard" placeholder="请输入身份证号" style="width: 200px" />
        </a-form-item>
        <a-form-item label="审核状态">
          <a-select v-model:value="searchForm.status" placeholder="请选择状态" style="width: 150px" allow-clear>
            <a-select-option :value="0">待审核</a-select-option>
            <a-select-option :value="1">已通过</a-select-option>
            <a-select-option :value="2">已拒绝</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button @click="handleRefresh">
          <reload-outlined />
          刷新
        </a-button>
        <a-button type="primary" @click="handleBatchAutoValidate" style="margin-left: 8px">
          批量自动校验
        </a-button>
        <a-button 
          type="primary" 
          @click="handleBatchApprove" 
          style="margin-left: 8px"
          :disabled="selectedRowKeys.length === 0"
        >
          批量通过
        </a-button>
        <a-button 
          @click="handleBatchReject" 
          style="margin-left: 8px"
          :disabled="selectedRowKeys.length === 0"
        >
          批量拒绝
        </a-button>
        <a-button type="link" @click="showInfoTip" style="margin-left: 8px;">
          <info-circle-outlined /> 查看说明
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
        :pagination="pagination"
        :row-selection="{ selectedRowKeys, onChange: onSelectChange }"
        @change="handleTableChange"
        row-key="id"
      >
        <template #bodyCell="{ column, record }">
          <!-- 状态列展示 -->
          <template v-if="column.key === 'status'">
            <a-badge 
              :status="record.certificationStatus === 1 ? 'success' : record.certificationStatus === 0 ? 'processing' : 'error'"
              :text="formatStatus(record.certificationStatus)"
            />
          </template>
          
          <!-- 身份证号和手机号列展示 -->
          <template v-if="column.key === 'idCard' || column.key === 'phone'">
            <span>{{ record[column.key] }}</span>
            <a @click="() => handleViewFullInfo(record, column.key)" style="margin-left: 8px; font-size: 12px;">
              <eye-outlined /> 查看
            </a>
          </template>
          
          <!-- 操作列展示 -->
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleView(record)">查看详情</a>
              <template v-if="record.certificationStatus === 0">
                <a-divider type="vertical" />
                <a @click="handleApprove(record)" style="color: #52c41a">通过</a>
                <a-divider type="vertical" />
                <a @click="handleReject(record)" style="color: #ff4d4f">拒绝</a>
              </template>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 详情对话框 -->
    <a-modal
      v-model:open="detailModalVisible"
      title="实名认证详情"
      width="600px"
      :footer="null"
    >
      <a-descriptions bordered :column="1">
        <a-descriptions-item label="姓名">{{ currentRecord.realName }}</a-descriptions-item>
        <a-descriptions-item label="身份证号">{{ currentRecord.idCard }}</a-descriptions-item>
        <a-descriptions-item label="手机号">{{ currentRecord.phone }}</a-descriptions-item>
        <a-descriptions-item label="提交时间">{{ currentRecord.createTime }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-badge 
            :status="currentRecord.certificationStatus === 1 ? 'success' : currentRecord.certificationStatus === 0 ? 'processing' : 'error'"
            :text="formatStatus(currentRecord.certificationStatus)"
          />
        </a-descriptions-item>
        <a-descriptions-item label="审核时间" v-if="currentRecord.certificationTime">{{ currentRecord.certificationTime }}</a-descriptions-item>
      </a-descriptions>
    </a-modal>

    <!-- 查看完整信息密码验证对话框 -->
    <a-modal
      v-model:open="viewFullModalVisible"
      title="查看完整信息"
      width="400px"
      @ok="handleViewFullSubmit"
      :confirm-loading="viewFullLoading"
    >
      <a-alert 
        message="敏感信息查看需要验证管理员密码" 
        type="warning" 
        show-icon 
        style="margin-bottom: 16px" 
      />
      <a-form ref="viewFullFormRef" :model="viewFullForm" :rules="viewFullRules" :label-col="{ span: 6 }">
        <a-form-item label="管理员密码" name="password">
          <a-input-password v-model:value="viewFullForm.password" placeholder="请输入您的登录密码" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 拒绝原因对话框 -->
    <a-modal
      v-model:open="rejectModalVisible"
      title="填写拒绝原因"
      width="500px"
      @ok="handleRejectSubmit"
      :confirm-loading="rejectLoading"
    >
      <a-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" :label-col="{ span: 4 }">
        <a-form-item label="拒绝原因" name="reason">
          <a-textarea v-model:value="rejectForm.reason" placeholder="请填写拒绝原因" :rows="4" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 批量自动校验结果对话框 -->
    <a-modal
      v-model:open="autoValidateResultModalVisible"
      title="批量自动校验结果"
      width="700px"
      :footer="null"
    >
      <a-alert 
        message="以下为系统自动校验结果，请审核员根据实际情况手动确认是否通过" 
        type="info" 
        show-icon 
        style="margin-bottom: 16px" 
      />
      <a-descriptions bordered :column="2" style="margin-bottom: 16px">
        <a-descriptions-item label="总申请数">{{ autoValidateResult.total }}</a-descriptions-item>
        <a-descriptions-item label="校验通过数" :span="1">
          <span style="color: #52c41a;">{{ autoValidateResult.passed }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="校验失败数" :span="1">
          <span style="color: #ff4d4f;">{{ autoValidateResult.failed }}</span>
        </a-descriptions-item>
      </a-descriptions>
      
      <a-tabs v-if="validateDetailList.length > 0">
        <a-tab-pane key="passed" tab="建议通过 ({{ validateDetailList.filter(item => item.valid).length }})">
          <a-table 
            :columns="validateColumns" 
            :data-source="validateDetailList.filter(item => item.valid)" 
            :pagination="false" 
            size="small"
            :scroll="{ y: 200 }"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'action'">
                <a-space>
                  <a @click="handleQuickApprove(record.id)">通过</a>
                  <a @click="handleQuickReject(record.id)">拒绝</a>
                </a-space>
              </template>
            </template>
          </a-table>
        </a-tab-pane>
        <a-tab-pane key="failed" tab="建议拒绝 ({{ validateDetailList.filter(item => !item.valid).length }})">
          <a-table 
            :columns="validateColumns" 
            :data-source="validateDetailList.filter(item => !item.valid)" 
            :pagination="false" 
            size="small"
            :scroll="{ y: 200 }"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'errors'">
                <a-typography-text type="danger" v-for="(error, index) in record.errors" :key="index">
                  {{ error }}<br v-if="index < record.errors.length - 1" />
                </a-typography-text>
              </template>
              <template v-if="column.key === 'action'">
                <a-space>
                  <a @click="handleQuickApprove(record.id)">通过</a>
                  <a @click="handleQuickReject(record.id)">拒绝</a>
                </a-space>
              </template>
            </template>
          </a-table>
        </a-tab-pane>
      </a-tabs>
      
      <template #footer>
        <a-button @click="autoValidateResultModalVisible = false">关闭</a-button>
      </template>
    </a-modal>

    <!-- 信息提示对话框 -->
    <a-modal
      v-model:open="infoTipModalVisible"
      title="说明"
      width="500px"
      :footer="null"
    >
      <a-alert 
        message="自动校验仅检查数据格式，不直接修改状态，请审核员根据校验结果手动确认" 
        type="info" 
        show-icon 
      />
      <template #footer>
        <a-button @click="infoTipModalVisible = false">关闭</a-button>
      </template>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { ReloadOutlined, EyeOutlined, InfoCircleOutlined } from '@ant-design/icons-vue'
import request from '@/utils/request'
import { getRealnameList, viewFullRealnameInfo, approveRealname, rejectRealname, batchAutoValidate, batchAuditRealname } from '@/api/system'

const loading = ref(false)
const rejectLoading = ref(false)
const viewFullLoading = ref(false)
const detailModalVisible = ref(false)
const rejectModalVisible = ref(false)
const viewFullModalVisible = ref(false)
const autoValidateResultModalVisible = ref(false)
const infoTipModalVisible = ref(false)

const searchForm = reactive({
  realname: '',
  idCard: '',
  status: null
})

const currentRecord = reactive({
  id: null,
  realName: '',
  idCard: '',
  phone: '',
  certificationStatus: null,
  createTime: '',
  certificationTime: ''
})

const viewFullForm = reactive({
  password: ''
})

const rejectForm = reactive({
  reason: ''
})

const autoValidateResult = reactive({
  total: 0,
  passed: 0,
  failed: 0
})

const validateDetailList = ref([])

// 批量审核相关
const selectedRowKeys = ref([])
const selectedRows = ref([])

const columns = [
  { title: '姓名', dataIndex: 'realName', key: 'realName', width: 120 },
  { title: '身份证号', dataIndex: 'idCard', key: 'idCard', width: 200 },
  { title: '手机号', dataIndex: 'phone', key: 'phone', width: 150 },
  { title: '状态', key: 'status', width: 100 }, // 移除 dataIndex，使用自定义渲染
  { title: '提交时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 200, fixed: 'right' }
]

const validateColumns = [
  { title: '姓名', dataIndex: 'realName', key: 'realName', width: 100 },
  { title: '身份证号', dataIndex: 'idCard', key: 'idCard', width: 180 },
  { title: '手机号', dataIndex: 'phone', key: 'phone', width: 130 },
  { title: '校验结果', key: 'errors', width: 250 },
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

const viewFullRules = {
  password: [{ required: true, message: '请输入管理员密码', trigger: 'blur' }]
}

const rejectRules = {
  reason: [{ required: true, message: '请填写拒绝原因', trigger: 'blur' }]
}

const rejectFormRef = ref()
const viewFullFormRef = ref()

// 当前要查看完整信息的记录
const currentViewFullRecord = ref(null)
const currentViewFullField = ref(null)

// 格式化状态码为文字说明（完全在前端处理，不依赖后端）
const formatStatus = (status) => {
  const statusMap = {
    0: '待审核',
    1: '已通过',
    2: '已拒绝'
  };
  return statusMap[status] || '未知';
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.current,
      pageSize: pagination.pageSize
    }
    if (searchForm.realname) params.realname = searchForm.realname
    if (searchForm.idCard) params.idCard = searchForm.idCard
    if (searchForm.status !== null && searchForm.status !== undefined) params.status = searchForm.status
    
    const response = await getRealnameList(params)
    dataSource.value = response.data.records || []
    pagination.total = response.data.total || 0
  } catch (error) {
    console.error('加载数据失败:', error)
  } finally {
    loading.value = false
  }
}

const handleRefresh = () => {
  loadData()
}

const handleSearch = () => {
  pagination.current = 1
  loadData()
}

const handleReset = () => {
  searchForm.realname = ''
  searchForm.idCard = ''
  searchForm.status = null
  handleSearch()
}

const handleView = (record) => {
  Object.assign(currentRecord, { ...record })
  detailModalVisible.value = true
}

// 查看完整信息（需要密码验证）
const handleViewFullInfo = (record, field) => {
  currentViewFullRecord.value = record
  currentViewFullField.value = field
  viewFullForm.password = ''
  viewFullModalVisible.value = true
}

const handleViewFullSubmit = async () => {
  try {
    await viewFullFormRef.value.validate()
    viewFullLoading.value = true
    
    const response = await viewFullRealnameInfo(
      currentViewFullRecord.value.id,
      { password: viewFullForm.password }
    )
    
    const field = currentViewFullField.value
    if (field === 'idCard') {
      message.success(`完整身份证号：${response.data.idCard}`)
    } else if (field === 'phone') {
      message.success(`完整手机号：${response.data.phone}`)
    }
  } catch (error) {
    console.error('查看完整信息失败:', error)
  } finally {
    viewFullLoading.value = false
    viewFullModalVisible.value = false
  }
}

const handleApprove = async (record) => {
  try {
    await approveRealname(record.id)
    message.success('审核通过')
    loadData()
  } catch (error) {
    console.error('审核通过失败:', error)
    // 显示详细的错误信息
    const errorMessage = error.response?.data?.message || error.message || '审核失败'
    message.error(errorMessage)
  }
}

const handleReject = (record) => {
  currentRecord.id = record.id
  rejectForm.reason = ''
  rejectModalVisible.value = true
  isBatchReject.value = false
}

const handleRejectSubmit = async () => {
  try {
    await rejectFormRef.value.validate()
    rejectLoading.value = true
    
    if (isBatchReject.value) {
      // 批量拒绝
      await handleBatchRejectSubmit()
    } else {
      // 单条拒绝
      await rejectRealname(currentRecord.id, {
        approved: false,
        reason: rejectForm.reason
      })
      
      message.success('已拒绝')
      rejectModalVisible.value = false
      loadData()
    }
  } catch (error) {
    console.error('拒绝失败:', error)
  } finally {
    rejectLoading.value = false
  }
}

// 批量自动校验
const handleBatchAutoValidate = async () => {
  try {
    const response = await batchAutoValidate()
    
    // 更新统计信息
    autoValidateResult.total = response.data.total || 0
    autoValidateResult.passed = response.data.passed || 0
    autoValidateResult.failed = response.data.failed || 0
    
    // TODO: 这里需要根据实际情况获取详细的校验结果列表
    // 目前后端只返回了统计数据，如果需要展示详细列表，需要修改后端接口
    validateDetailList.value = []
    
    message.success(`批量校验完成：总计${response.data.total}，建议通过${response.data.passed}，建议拒绝${response.data.failed}`)
    autoValidateResultModalVisible.value = true
    loadData()
  } catch (error) {
    console.error('批量校验失败:', error)
    message.error('批量校验失败')
  }
}

// 快速通过
const handleQuickApprove = async (id) => {
  try {
    await approveRealname(id)
    message.success('审核通过')
    autoValidateResultModalVisible.value = false
    loadData()
  } catch (error) {
    console.error('审核通过失败:', error)
    message.error('审核失败')
  }
}

// 快速拒绝
const handleQuickReject = (id) => {
  const record = validateDetailList.value.find(item => item.id === id)
  if (record) {
    Object.assign(currentRecord, { ...record })
  }
  rejectForm.reason = ''
  rejectModalVisible.value = true
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
  // 翻页时清空选择
  selectedRowKeys.value = []
  selectedRows.value = []
}

// 处理行选择变化
const onSelectChange = (keys, rows) => {
  selectedRowKeys.value = keys
  selectedRows.value = rows
}

// 批量通过
const handleBatchApprove = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请至少选择一条记录')
    return
  }
  
  try {
    const response = await batchAuditRealname({
      realnameIds: selectedRowKeys.value,
      approved: true,
      reason: '批量审核通过'
    })
    
    message.success(`批量通过成功：${response.data.success || selectedRowKeys.value.length}条`)
    selectedRowKeys.value = []
    selectedRows.value = []
    loadData()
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
  currentRecord.id = null // 清空单条拒绝的 ID
  rejectForm.reason = ''
  rejectModalVisible.value = true
  isBatchReject.value = true
}

// 批量拒绝提交
const handleBatchRejectSubmit = async () => {
  try {
    await rejectFormRef.value.validate()
    rejectLoading.value = true
    
    const response = await batchAuditRealname({
      realnameIds: selectedRowKeys.value,
      approved: false,
      reason: rejectForm.reason
    })
    
    message.success(`批量拒绝成功：${response.data.success || selectedRowKeys.value.length}条`)
    rejectModalVisible.value = false
    selectedRowKeys.value = []
    selectedRows.value = []
    loadData()
  } catch (error) {
    console.error('批量拒绝失败:', error)
    message.error(error.response?.data?.message || '批量审核失败')
  } finally {
    rejectLoading.value = false
  }
}

// 显示信息提示
const showInfoTip = () => {
  infoTipModalVisible.value = true
}

// 是否为批量拒绝模式
const isBatchReject = ref(false)

onMounted(() => {
  loadData()
})
</script>

<style lang="less" scoped>
.audit-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
