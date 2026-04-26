<template>
  <div class="post-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="文章标题">
          <a-input v-model:value="searchForm.title" placeholder="请输入标题" style="width: 200px" />
        </a-form-item>
        <a-form-item label="作者">
          <a-input v-model:value="searchForm.author" placeholder="请输入作者" style="width: 150px" />
        </a-form-item>
        <a-form-item label="审核状态">
          <a-select v-model:value="searchForm.auditStatus" placeholder="请选择审核状态" style="width: 150px" allow-clear>
            <a-select-option value="0">待审核</a-select-option>
            <a-select-option value="1">已通过</a-select-option>
            <a-select-option value="2">已拒绝</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="showBatchAuditModal = true" :disabled="selectedRowKeys.length === 0">
          <check-circle-outlined />
          批量审核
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
        row-key="id"
        :row-selection="{ selectedRowKeys, onChange: onSelectChange }"
        :pagination="pagination"
        @change="handleTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'title'">
            <a>{{ record.title }}</a>
          </template>
          
          <template v-if="column.key === 'status'">
            <a-badge 
              :status="record.status === 2 ? 'success' : record.status === 1 ? 'warning' : record.status === 3 ? 'error' : 'default'"
              :text="record.status === 2 ? '已发布' : record.status === 1 ? '待审核' : record.status === 3 ? '已拒绝' : '草稿'"
            />
          </template>
          
          <template v-if="column.key === 'isTop'">
            <a-tag :color="record.isTop === 1 ? 'red' : 'default'">
              {{ record.isTop === 1 ? '置顶' : '-' }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleView(record)">查看</a>
              <a-divider type="vertical" />
              <template v-if="record.status === 1">
                <a @click="handleApprove(record)" style="color: #52c41a">通过</a>
                <a-divider type="vertical" />
                <a @click="handleReject(record)" style="color: #ff4d4f">拒绝</a>
                <a-divider type="vertical" />
              </template>
              <a-popconfirm title="确定删除该文章吗？" @confirm="handleDelete(record.id)">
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
      width="800px"
      @ok="handleSubmit"
      :confirm-loading="submitLoading"
    >
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 4 }">
        <a-form-item label="标题" name="title">
          <a-input v-model:value="form.title" placeholder="请输入文章标题" />
        </a-form-item>
        
        <a-form-item label="摘要" name="summary">
          <a-textarea v-model:value="form.summary" placeholder="请输入文章摘要" :rows="3" />
        </a-form-item>
        
        <a-form-item label="内容" name="content">
          <!-- TODO: 集成富文本编辑器 -->
          <a-textarea v-model:value="form.content" placeholder="请输入文章内容" :rows="10" />
        </a-form-item>
        
        <a-form-item label="标签" name="tagIds">
          <a-select v-model:value="form.tagIds" mode="multiple" placeholder="请选择标签">
            <a-select-option value="1">Vue</a-select-option>
            <a-select-option value="2">React</a-select-option>
            <a-select-option value="3">Node.js</a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="状态" name="status">
          <a-radio-group v-model:value="form.status">
            <a-radio :value="2">已发布</a-radio>
            <a-radio :value="0">草稿</a-radio>
          </a-radio-group>
        </a-form-item>
        
        <a-form-item label="置顶" name="isTop">
          <a-switch v-model:checked="form.isTop" :checked-value="1" :un-checked-value="0" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 查看文章对话框 -->
    <a-modal
      v-model:open="viewModalVisible"
      :title="viewArticle?.title || '文章详情'"
      width="900px"
      :footer="null"
    >
      <div v-if="viewArticle" style="line-height: 1.8;">
        <div style="margin-bottom: 16px; padding: 12px; background: #f5f5f5; border-radius: 4px;">
          <p><strong>作者：</strong>{{ viewArticle.authorName || '未知' }}</p>
          <p><strong>发布时间：</strong>{{ viewArticle.createTime || '' }}</p>
          <p><strong>状态：</strong>
            <a-badge 
              :status="viewArticle.status === 2 ? 'success' : viewArticle.status === 1 ? 'warning' : viewArticle.status === 3 ? 'error' : 'default'"
              :text="viewArticle.status === 2 ? '已发布' : viewArticle.status === 1 ? '待审核' : viewArticle.status === 3 ? '已拒绝' : '草稿'"
            />
          </p>
          <p><strong>浏览量：</strong>{{ viewArticle.viewCount || 0 }}</p>
          <p><strong>点赞数：</strong>{{ viewArticle.likeCount || 0 }}</p>
          <p><strong>评论数：</strong>{{ viewArticle.commentCount || 0 }}</p>
        </div>
        <a-divider />
        <div style="max-height: 500px; overflow-y: auto; padding: 16px; background: #fafafa;" class="article-content">
          <div v-html="renderedContent"></div>
        </div>
      </div>
    </a-modal>

    <!-- 批量审核对话框 -->
    <a-modal
      v-model:open="showBatchAuditModal"
      title="批量审核文章"
      width="600px"
      @ok="handleBatchAuditConfirm"
      @cancel="handleBatchAuditCancel"
      :confirm-loading="batchAuditLoading"
      ok-text="确认审核"
      cancel-text="取消"
    >
      <div style="margin-bottom: 16px;">
        <a-alert 
          :message="`已选择 ${selectedRowKeys.length} 篇文章进行批量审核`" 
          type="info" 
          show-icon 
        />
      </div>
      
      <a-form :label-col="{ span: 6 }" :wrapper-col="{ span: 18 }">
        <a-form-item label="审核结果" required>
          <a-radio-group v-model:value="batchAuditForm.auditStatus" button-style="solid">
            <a-radio-button :value="2">
              <check-circle-outlined style="color: #52c41a" /> 通过
            </a-radio-button>
            <a-radio-button :value="3">
              <close-circle-outlined style="color: #ff4d4f" /> 拒绝
            </a-radio-button>
          </a-radio-group>
        </a-form-item>
        
        <a-form-item 
          label="拒绝原因" 
          v-if="batchAuditForm.auditStatus === 3"
          required
        >
          <a-textarea 
            v-model:value="batchAuditForm.reason" 
            placeholder="请输入拒绝原因，将通知给作者"
            :rows="4"
            :maxlength="500"
            show-count
          />
          <div style="color: #999; font-size: 12px; margin-top: 4px;">
            拒绝原因将会通过站内消息通知给文章作者
          </div>
        </a-form-item>
        
        <a-form-item v-if="batchAuditForm.auditStatus === 2" label="温馨提示">
          <div style="color: #52c41a;">
            <info-circle-outlined /> 审核通过后，文章将立即发布并展示在前端页面
          </div>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, DeleteOutlined, ReloadOutlined, CheckCircleOutlined, CloseCircleOutlined, InfoCircleOutlined } from '@ant-design/icons-vue'
import { getPostList, auditPost, batchAuditPosts, deletePost } from '@/api/blog'
import markdownIt from 'markdown-it'

const loading = ref(false)
const submitLoading = ref(false)
const modalVisible = ref(false)
const viewModalVisible = ref(false)
const showBatchAuditModal = ref(false)
const batchAuditLoading = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')
const selectedRowKeys = ref([])

const searchForm = reactive({
  title: '',
  author: '',
  auditStatus: null
})

const form = reactive({
  id: null,
  title: '',
  summary: '',
  content: '',
  tagIds: [],
  status: 2,
  isTop: 0
})

const viewArticle = ref(null)
const md = markdownIt()

const renderedContent = computed(() => {
  return md.render(viewArticle.value?.content || '')
})

const batchAuditForm = reactive({
  auditStatus: 2,
  reason: ''
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80 },
  { title: '标题', dataIndex: 'title', key: 'title', width: 300 },
  { title: '作者', dataIndex: 'authorName', key: 'authorName', width: 120 },
  { title: '浏览量', dataIndex: 'viewCount', key: 'viewCount', width: 100 },
  { title: '点赞数', dataIndex: 'likeCount', key: 'likeCount', width: 100 },
  { title: '评论数', dataIndex: 'commentCount', key: 'commentCount', width: 100 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '置顶', dataIndex: 'isTop', key: 'isTop', width: 80 },
  { title: '提交时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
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

const rules = {
  title: [{ required: true, message: '请输入文章标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入文章内容', trigger: 'blur' }]
}

const formRef = ref()

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    console.log('开始加载文章列表数据...')
    const res = await getPostList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      titleKeyword: searchForm.title,
      userId: null,
      status: null
    })
    console.log('获取到的数据:', res)
    if (res.code === 200) {
      dataSource.value = res.data.records || []
      pagination.total = res.data.total || 0
      console.log('数据加载成功，共', pagination.total, '条记录')
    } else {
      message.error(res.message || '获取数据失败')
      console.error('API 返回错误:', res)
    }
  } catch (error) {
    console.error('获取数据失败，详细错误:', error)
    console.error('错误响应:', error.response)
    console.error('请求 URL:', error.config?.url)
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
  searchForm.title = ''
  searchForm.author = ''
  searchForm.auditStatus = null
  handleSearch()
}

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleAdd = () => {
  message.info('跳转到博文审核页面')
}

const handleEdit = (record) => {
  isEdit.value = true
  modalTitle.value = '编辑文章'
  Object.assign(form, { ...record })
  modalVisible.value = true
}

const handleView = (record) => {
  viewArticle.value = record
  viewModalVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    // TODO: 调用保存接口
    message.success(isEdit.value ? '更新成功' : '创建成功')
    modalVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (id) => {
  try {
    await deletePost(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
}

const handleApprove = async (record) => {
  try {
    await auditPost(record.id, { auditStatus: 2, reason: '' }) // 2=已发布
    message.success('审核通过')
    loadData()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

const handleReject = async (record) => {
  try {
    await auditPost(record.id, { auditStatus: 3, reason: '内容不符合要求' }) // 3=已拒绝
    message.success('已拒绝')
    loadData()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

const handleBatchAuditConfirm = async () => {
  // 验证拒绝原因
  if (batchAuditForm.auditStatus === 3 && (!batchAuditForm.reason || batchAuditForm.reason.trim() === '')) {
    message.warning('请输入拒绝原因')
    return
  }
  
  try {
    batchAuditLoading.value = true
    const res = await batchAuditPosts({
      ids: selectedRowKeys.value,
      auditStatus: batchAuditForm.auditStatus,
      reason: batchAuditForm.auditStatus === 3 ? batchAuditForm.reason : ''
    })
    
    if (res.code === 200) {
      const result = res.data
      const successCount = result.success || 0
      const failCount = result.failed || 0
      
      if (failCount === 0) {
        message.success(`批量审核成功！共审核 ${successCount} 篇文章`)
      } else {
        message.warning(`审核完成：成功 ${successCount} 篇，失败 ${failCount} 篇`)
        console.warn('审核失败的文章 ID:', result.failedIds)
      }
      
      selectedRowKeys.value = []
      showBatchAuditModal.value = false
      batchAuditForm.auditStatus = 2
      batchAuditForm.reason = ''
      loadData()
    } else {
      message.error(res.message || '批量审核失败')
    }
  } catch (error) {
    console.error('批量审核失败:', error)
    message.error(error.response?.data?.message || '批量审核失败，请稍后重试')
  } finally {
    batchAuditLoading.value = false
  }
}

const handleBatchAuditCancel = () => {
  selectedRowKeys.value = []
  showBatchAuditModal.value = false
  batchAuditForm.auditStatus = 2
  batchAuditForm.reason = ''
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
.post-list {
  .mb-4 {
    margin-bottom: 16px;
  }
  
  // 批量审核对话框样式优化
  :deep(.ant-modal-body) {
    padding: 24px;
  }
  
  :deep(.ant-radio-button-wrapper) {
    height: auto;
    padding: 8px 16px;
    line-height: 1.5;
    
    .anticon {
      margin-right: 4px;
    }
  }
}

// 🔥 文章查看模态框中的表格样式优化
.article-content {
  :deep(table) {
    width: 100%;
    border-collapse: collapse;
    margin: 20px 0;
    background: white;
    border-radius: 8px;
    overflow: hidden;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
    font-size: 14px;
    display: table;
    table-layout: auto;

    thead {
      background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
      
      tr {
        th {
          padding: 12px 16px;
          text-align: left;
          font-weight: 600;
          color: #333;
          border-bottom: 2px solid #dee2e6;
          white-space: nowrap;
        }
      }
    }

    tbody {
      tr {
        transition: all 0.2s ease;
        
        &:nth-child(even) {
          background-color: #fafbfc;
        }
        
        &:hover {
          background-color: #f0f7ff;
        }
        
        td {
          padding: 12px 16px;
          border-bottom: 1px solid #e9ecef;
          color: #495057;
          line-height: 1.6;
          vertical-align: top;
        }
        
        &:last-child td {
          border-bottom: none;
        }
      }
    }
  }
}
</style>

<style lang="less">
// 🔥 全局样式：限制文章详情弹窗中的图片大小（Modal 通过 Portal 挂载到 body，scoped 无法生效）
.article-content {
  img {
    max-width: 100% !important;
    max-height: 300px !important;
    width: auto !important;
    height: auto !important;
    object-fit: contain !important;
    display: block !important;
    margin: 16px auto !important;
    border-radius: 8px !important;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1) !important;
  }
}
</style>
