<template>
  <div class="report-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="举报状态">
          <a-select v-model:value="searchForm.status" placeholder="请选择状态" style="width: 150px" allow-clear>
            <a-select-option value="0">待审核</a-select-option>
            <a-select-option value="1">已处理</a-select-option>
            <a-select-option value="2">已忽略</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="审核结果">
          <a-select v-model:value="searchForm.auditResult" placeholder="请选择结果" style="width: 150px" allow-clear>
            <a-select-option value="0">待处理</a-select-option>
            <a-select-option value="1">举报成立</a-select-option>
            <a-select-option value="2">举报不成立</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="handleBatchApprove" :disabled="selectedRowKeys.length === 0">
          <check-circle-outlined />
          批量通过
        </a-button>
        <a-button danger style="margin-left: 8px" @click="handleBatchReject" :disabled="selectedRowKeys.length === 0">
          <close-circle-outlined />
          批量拒绝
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
        row-key="id"
        :scroll="{ x: 'max-content' }"
        :indent-size="0"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-badge 
              v-if="record.status === 0" 
              status="processing" 
              text="待审核" 
            />
            <a-badge 
              v-else-if="record.status === 1" 
              status="success" 
              text="已处理" 
            />
            <a-badge 
              v-else 
              status="default" 
              text="已忽略" 
            />
          </template>
          
          <template v-if="column.key === 'auditResult'">
            <a-tag v-if="record.auditResult === 1" color="success">
              举报成立
            </a-tag>
            <a-tag v-else-if="record.auditResult === 2" color="default">
              举报不成立
            </a-tag>
            <a-tag v-else color="processing">
              待处理
            </a-tag>
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <!-- 待审核状态：显示通过/拒绝按钮 -->
              <template v-if="record.status === 0">
                <a @click="handleApprove(record)" style="color: #52c41a">
                  <check-circle-outlined /> 通过
                </a>
                <a-divider type="vertical" />
                <a @click="handleReject(record)" style="color: #ff4d4f">
                  <close-circle-outlined /> 拒绝
                </a>
              </template>
              
              <!-- 已处理状态：显示详情 -->
              <template v-else-if="record.status === 1">
                <a @click="showDetail(record)">查看详情</a>
              </template>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 详情弹窗 -->
    <a-modal
      v-model:open="detailModalVisible"
      title="举报详情"
      width="600px"
      :footer="null"
    >
      <a-descriptions bordered :column="1">
        <a-descriptions-item label="举报 ID">{{ currentReport.id }}</a-descriptions-item>
        <a-descriptions-item label="评论 ID">{{ currentReport.commentId }}</a-descriptions-item>
        <a-descriptions-item label="评论内容">{{ currentReport.commentContent }}</a-descriptions-item>
        <a-descriptions-item label="举报人">{{ currentReport.reporterUsername }}</a-descriptions-item>
        <a-descriptions-item label="被举报人">{{ currentReport.commentAuthorUsername }}</a-descriptions-item>
        <a-descriptions-item label="举报原因">{{ currentReport.reason }}</a-descriptions-item>
        <a-descriptions-item label="举报状态">
          <a-badge 
            v-if="currentReport.status === 0" 
            status="processing" 
            text="待审核" 
          />
          <a-badge 
            v-else-if="currentReport.status === 1" 
            status="success" 
            text="已处理" 
          />
          <a-badge 
            v-else 
            status="default" 
            text="已忽略" 
          />
        </a-descriptions-item>
        <a-descriptions-item label="审核结果">
          <a-tag v-if="currentReport.auditResult === 1" color="success">
            举报成立
          </a-tag>
          <a-tag v-else-if="currentReport.auditResult === 2" color="default">
            举报不成立
          </a-tag>
          <a-tag v-else color="processing">
            待处理
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="审核时间">{{ currentReport.auditTime }}</a-descriptions-item>
        <a-descriptions-item label="审核备注">{{ currentReport.auditRemark || '-' }}</a-descriptions-item>
        <a-descriptions-item label="创建时间">{{ currentReport.createTime }}</a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { DeleteOutlined, ReloadOutlined, CheckCircleOutlined, CloseCircleOutlined } from '@ant-design/icons-vue'
import { getReportList, auditReport, batchAuditReports } from '@/api/blog'

const loading = ref(false)
const selectedRowKeys = ref([])
const detailModalVisible = ref(false)
const currentReport = ref({})

const searchForm = reactive({
  status: null,
  auditResult: null
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80, fixed: 'left', ellipsis: false },
  { title: '评论 ID', dataIndex: 'commentId', key: 'commentId', width: 90, fixed: 'left', ellipsis: false },
  { title: '举报人', dataIndex: 'reporterUsername', key: 'reporterUsername', width: 120, fixed: 'left', ellipsis: false },
  { title: '被举报人', dataIndex: 'commentAuthorUsername', key: 'commentAuthorUsername', width: 120, fixed: 'left', ellipsis: false },
  { title: '举报原因', dataIndex: 'reason', key: 'reason', minWidth: 200, ellipsis: true, customRender: ({ text }) => text || '-' },
  { title: '评论内容', dataIndex: 'commentContent', key: 'commentContent', minWidth: 250, ellipsis: true, customRender: ({ text }) => text || '-' },
  { title: '举报状态', dataIndex: 'status', key: 'status', width: 100, ellipsis: false },
  { title: '审核结果', dataIndex: 'auditResult', key: 'auditResult', width: 100, ellipsis: false },
  { title: '举报时间', dataIndex: 'createTime', key: 'createTime', width: 180, ellipsis: false },
  { title: '操作', key: 'action', width: 200, fixed: 'right', ellipsis: false }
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

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await getReportList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      status: searchForm.status,
      auditResult: searchForm.auditResult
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

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleSearch = () => {
  pagination.current = 1
  loadData()
}

const handleReset = () => {
  searchForm.status = null
  searchForm.auditResult = null
  handleSearch()
}

const handleApprove = async (record) => {
  try {
    await auditReport(record.id, { auditResult: 1, remark: '举报成立' })
    message.success('已通过')
    loadData()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

const handleReject = async (record) => {
  try {
    await auditReport(record.id, { auditResult: 2, remark: '举报不成立' })
    message.success('已拒绝')
    loadData()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

const handleBatchApprove = async () => {
  try {
    await batchAuditReports({ ids: selectedRowKeys.value, auditResult: 1 })
    message.success(`已审核 ${selectedRowKeys.value.length} 条举报`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量审核失败:', error)
    message.error('批量审核失败')
  }
}

const handleBatchReject = async () => {
  try {
    await batchAuditReports({ ids: selectedRowKeys.value, auditResult: 2 })
    message.success(`已拒绝 ${selectedRowKeys.value.length} 条举报`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量拒绝失败:', error)
    message.error('批量拒绝失败')
  }
}

const showDetail = (record) => {
  currentReport.value = { ...record }
  detailModalVisible.value = true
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
.report-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
