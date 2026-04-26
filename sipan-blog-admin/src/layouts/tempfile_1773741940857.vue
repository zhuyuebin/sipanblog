NEW_FILE_CODE
<template>
  <div class="like-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="点赞类型">
          <a-select v-model:value="searchForm.targetType" placeholder="请选择类型" style="width: 150px" allow-clear>
            <a-select-option :value="1">文章</a-select-option>
            <a-select-option :value="2">评论</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="searchForm.username" placeholder="请输入用户名" style="width: 150px" />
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
        <a-button type="primary" style="margin-left: 8px" @click="handleExport">
          <download-outlined />
          导出数据
        </a-button>
      </div>

      <!-- 表格 -->
      <a-table
        :columns="columns"
        :data-source="dataSource"
        :loading="loading"
        :pagination="pagination"
        @change="handleTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'targetType'">
            <a-tag :color="record.targetType === 1 ? 'blue' : 'green'">
              {{ record.targetTypeDesc || (record.targetType === 1 ? '文章' : '评论') }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'postTitle'">
            <template v-if="record.targetType === 1">
              <a>{{ record.postTitle || '未知文章' }}</a>
            </template>
            <template v-else>
              <span style="color: #999">{{ record.postTitle || '-' }}</span>
            </template>
          </template>
          
          <template v-if="column.key === 'commentContent'">
            <template v-if="record.targetType === 2">
              <a-typography-paragraph
                :content="record.commentContent || '未知评论'"
                :ellipsis="{ rows: 2, tooltip: true }"
                style="margin-bottom: 0; max-width: 300px;"
              />
            </template>
            <template v-else>
              <span style="color: #999">-</span>
            </template>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { ReloadOutlined, DownloadOutlined } from '@ant-design/icons-vue'
import { getLikeList } from '@/api/blog'

const loading = ref(false)

const searchForm = reactive({
  targetType: null,
  username: ''
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80 },
  { title: '用户 ID', dataIndex: 'userId', key: 'userId', width: 100 },
  { title: '用户名', dataIndex: 'username', key: 'username', width: 120 },
  { title: '点赞类型', dataIndex: 'targetType', key: 'targetType', width: 100 },
  { title: '博文标题', dataIndex: 'postTitle', key: 'postTitle', width: 300 },
  { title: '评论内容', dataIndex: 'commentContent', key: 'commentContent', width: 250 },
  { title: '点赞时间', dataIndex: 'createTime', key: 'createTime', width: 180 }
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

const formRef = ref()

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await getLikeList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      targetType: searchForm.targetType,
      username: searchForm.username || null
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
  searchForm.targetType = null
  searchForm.username = ''
  handleSearch()
}

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleExport = () => {
  // TODO: 实现导出功能
  message.info('导出功能开发中...')
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
}

onMounted(() => {
  loadData()
})
</script>

<style lang="less" scoped>
.like-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
