<template>
  <div class="comment-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="评论内容">
          <a-input v-model:value="searchForm.content" placeholder="请输入内容" style="width: 200px" />
        </a-form-item>
        <a-form-item label="审核状态">
          <a-select v-model:value="searchForm.status" placeholder="请选择状态" style="width: 150px" allow-clear>
            <a-select-option value="1">通过</a-select-option>
            <a-select-option value="0">待审核</a-select-option>
            <a-select-option value="2">已拒绝</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>

      <!-- 视图切换和操作按钮 -->
      <div class="mb-4">
        <a-button-group style="margin-right: 8px">
          <a-button :type="viewMode === 'table' ? 'primary' : 'default'" @click="switchView('table')">
            <appstore-outlined />
            表格视图
          </a-button>
          <a-button :type="viewMode === 'tree' ? 'primary' : 'default'" @click="switchView('tree')">
            <apartment-outlined />
            树状视图
          </a-button>
        </a-button-group>
        <a-button type="primary" @click="handleBatchAudit" :disabled="selectedRowKeys.length === 0">
          <check-circle-outlined />
          批量审核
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
        :data-source="displayDataSource"
        :loading="loading"
        :row-selection="{ selectedRowKeys, onChange: onSelectChange }"
        :pagination="viewMode === 'table' ? pagination : false"
        @change="handleTableChange"
        row-key="id"
        :indent-size="40"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'content'">
            <div>
              <span v-if="record.parentId" style="color: #1890ff; margin-right: 8px;">↪ 回复:</span>
              {{ record.content }}
            </div>
          </template>
          
          <template v-if="column.key === 'status'">
            <a-badge 
              v-if="record.status === 1" 
              status="success" 
              text="通过" 
            />
            <a-badge 
              v-else-if="record.status === 0" 
              status="processing" 
              text="待审核" 
            />
            <a-badge 
              v-else 
              status="error" 
              text="已拒绝" 
            />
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
                <a-divider type="vertical" />
                <a-popconfirm title="确定删除该评论吗？" @confirm="handleDelete(record.id)">
                  <a style="color: #ff4d4f">删除</a>
                </a-popconfirm>
              </template>
              
              <!-- 已拒绝状态：只显示删除按钮 -->
              <template v-else-if="record.status === 2">
                <a-popconfirm title="确定删除该评论吗？" @confirm="handleDelete(record.id)">
                  <a style="color: #ff4d4f">删除</a>
                </a-popconfirm>
              </template>
              
              <!-- 已通过状态：不显示任何操作按钮，保持简洁 -->
              <template v-else>
                <span style="color: #999">已审核通过</span>
              </template>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { DeleteOutlined, ReloadOutlined, CheckCircleOutlined, SyncOutlined, AppstoreOutlined, ApartmentOutlined, CloseCircleOutlined } from '@ant-design/icons-vue'
import { getAdminCommentList, adminAuditComment, deleteComment } from '@/api/blog'

const loading = ref(false)
const replyModalVisible = ref(false)
const selectedRowKeys = ref([])
const viewMode = ref('table') // 'table' 或 'tree'

const searchForm = reactive({
  content: '',
  status: null
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80 },
  { title: '评论内容', dataIndex: 'content', key: 'content', width: 300, scopedSlots: { customRender: 'content' } },
  { title: '评论人', dataIndex: 'username', key: 'username', width: 120 },
  { title: '文章标题', dataIndex: 'articleTitle', key: 'articleTitle', width: 200 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '评论时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 300, fixed: 'right' }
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

// 将平铺的评论数组转换为树形结构
const buildCommentTree = (comments) => {
  const commentMap = {}
  const tree = []
  
  // 第一步：为每个评论创建 children 数组，并建立映射
  comments.forEach(comment => {
    commentMap[comment.id] = {
      ...comment,
      children: []
    }
  })
  
  // 第二步：根据 parentId 构建父子关系
  comments.forEach(comment => {
    const node = commentMap[comment.id]
    if (comment.parentId && commentMap[comment.parentId]) {
      // 有父评论，添加到父评论的 children 中
      commentMap[comment.parentId].children.push(node)
    } else {
      // 没有父评论 (顶级评论),直接添加到根节点
      tree.push(node)
    }
  })
  
  return tree
}

// 视图模式切换
const switchView = (mode) => {
  viewMode.value = mode
  message.success(`已切换到${mode === 'table' ? '表格' : '树状'}视图`)
}

// 计算属性：根据视图模式返回不同的数据源
const displayDataSource = computed(() => {
  if (viewMode.value === 'tree') {
    // 树状视图：构建树形结构
    return buildCommentTree(dataSource.value)
  } else {
    // 表格视图：直接返回平铺数据
    return dataSource.value
  }
})

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    console.log('开始加载评论列表数据...')
    const res = await getAdminCommentList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      content: searchForm.content,
      status: searchForm.status,
      postId: '' // 不限制文章 ID，查询所有评论
    })
    console.log('获取到的数据:', res)
    if (res.code === 200) {
      // 将平铺的评论数据直接存储，由 displayDataSource 根据视图模式处理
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

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleSearch = () => {
  pagination.current = 1
  loadData()
}

const handleReset = () => {
  searchForm.content = ''
  searchForm.status = null
  handleSearch()
}

const handleApprove = async (record) => {
  try {
    await adminAuditComment(record.id, { auditStatus: 1, reason: '' })
    message.success('已通过')
    loadData()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

const handleReject = async (record) => {
  try {
    await adminAuditComment(record.id, { auditStatus: 2, reason: '内容不符合社区规范' })
    message.success('已拒绝')
    loadData()
  } catch (error) {
    console.error('审核失败:', error)
    message.error('审核失败')
  }
}

const handleBatchAudit = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请至少选择一条记录')
    return
  }
  
  try {
    // 批量审核评论，默认通过
    const promises = selectedRowKeys.value.map(id => 
      adminAuditComment(id, { auditStatus: 1, reason: '批量审核通过' })
    )
    await Promise.all(promises)
    message.success(`已审核 ${selectedRowKeys.value.length} 条评论`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量审核失败:', error)
    message.error('批量审核失败')
  }
}

const handleDelete = async (id) => {
  try {
    await deleteComment(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
}

const handleBatchDelete = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请至少选择一条记录')
    return
  }
  
  try {
    // 批量删除评论
    const promises = selectedRowKeys.value.map(id => deleteComment(id))
    await Promise.all(promises)
    message.success(`已删除 ${selectedRowKeys.value.length} 条评论`)
    selectedRowKeys.value = []
    loadData()
  } catch (error) {
    console.error('批量删除失败:', error)
    message.error('批量删除失败')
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
  loadData()
})
</script>

<style lang="less" scoped>
.comment-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
