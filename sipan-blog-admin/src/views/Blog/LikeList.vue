<template>
  <div class="like-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="点赞类型">
          <a-select 
            v-model:value="searchForm.targetType" 
            placeholder="请选择类型" 
            style="width: 150px" 
            allow-clear
          >
            <a-select-option :value="1">文章</a-select-option>
            <a-select-option :value="2">评论</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="用户名">
          <a-input 
            v-model:value="searchForm.username" 
            placeholder="请输入用户名或昵称" 
            style="width: 200px"
            @pressEnter="handleSearch"
          />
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
        <a-button style="margin-left: 8px" @click="showTotalModal = true">
          <star-filled />
          总点赞数：{{ totalLikeCount }}
        </a-button>
      </div>

      <!-- 表格 -->
      <a-table
        :columns="columns"
        :data-source="dataSource"
        :loading="loading"
        :pagination="pagination"
        @change="handleTableChange"
        row-key="id"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'targetType'">
            <a-tag :color="record.targetType === 1 ? 'blue' : 'green'">
              {{ record.targetTypeDesc }}
            </a-tag>
          </template>
          
          <template v-if="column.key === 'targetTitle'">
            <span v-if="record.targetType === 1">
              <a>{{ record.postTitle || '文章已删除' }}</a>
            </span>
            <span v-else-if="record.targetType === 2">
              <a-tooltip :title="record.commentContent">
                <span style="color: #666;">
                  {{ (record.commentContent || '评论已删除').substring(0, 30) }}
                  {{ (record.commentContent || '').length > 30 ? '...' : '' }}
                </span>
              </a-tooltip>
            </span>
          </template>
          
          <template v-if="column.key === 'user'">
            <div>
              <div><strong>{{ record.username || '-' }}</strong></div>
              <div v-if="record.nickname && record.nickname !== record.username" style="color: #999; font-size: 12px;">
                {{ record.nickname }}
              </div>
            </div>
          </template>
          
          <template v-if="column.key === 'createTime'">
            {{ formatDate(record.createTime) }}
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 总点赞数弹窗 -->
    <a-modal
      v-model:open="showTotalModal"
      title="点赞统计"
      :footer="null"
      width="400px"
    >
      <div style="text-align: center; padding: 20px;">
        <a-statistic
          title="总点赞数"
          :value="totalLikeCount"
          :value-style="{ color: '#cf1322', fontSize: '48px', fontWeight: 'bold' }"
        />
        <div style="margin-top: 20px; color: #666;">
          <p>当前页：{{ dataSource.length }} 条记录</p>
          <p v-if="searchForm.targetType !== null || searchForm.username !== ''" style="color: #faad14;">
            当前筛选条件：{{ total }} 条
            <span v-if="total === 0">（无匹配数据）</span>
          </p>
          <p v-if="total !== totalLikeCount && total > 0" style="color: #1890ff; margin-top: 8px;">
            系统实际总点赞数：{{ totalLikeCount }} 条
          </p>
          <p v-if="total === totalLikeCount" style="margin-top: 8px;">
            （全部点赞记录）
          </p>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { ReloadOutlined, DownloadOutlined, StarFilled } from '@ant-design/icons-vue'
import { getLikeRecordList } from '@/api/blog'
import dayjs from 'dayjs'

const loading = ref(false)
const selectedRowKeys = ref([])
const total = ref(0)
const totalLikeCount = ref(0)
const showTotalModal = ref(false)

const searchForm = reactive({
  targetType: null,
  username: ''
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 200, ellipsis: true },
  { 
    title: '用户', 
    key: 'user', 
    width: 180,
    scopedSlots: { customRender: 'user' }
  },
  { 
    title: '点赞类型', 
    dataIndex: 'targetType', 
    key: 'targetType', 
    width: 120,
    scopedSlots: { customRender: 'targetType' }
  },
  { 
    title: '目标内容', 
    key: 'targetTitle', 
    width: 300,
    scopedSlots: { customRender: 'targetTitle' }
  },
  { 
    title: '点赞时间', 
    dataIndex: 'createTime', 
    key: 'createTime', 
    width: 180,
    scopedSlots: { customRender: 'createTime' }
  }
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

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return dayjs(dateStr).format('YYYY-MM-DD HH:mm:ss')
}

// 加载数据
const loadData = async () => {
  try {
    loading.value = true
    const res = await getLikeRecordList(
      pagination.current,
      pagination.pageSize,
      searchForm.targetType,
      searchForm.username
    )
    
    if (res.code === 200) {
      dataSource.value = res.data.records || []
      total.value = res.data.total || 0
      pagination.total = res.data.total || 0
      // 更新系统总点赞数（不受搜索条件影响）
      if (res.data.totalLikeCount !== undefined) {
        totalLikeCount.value = res.data.totalLikeCount
      }
    } else {
      message.error(res.message || '加载失败')
    }
  } catch (error) {
    console.error('加载点赞记录失败:', error)
    message.error('加载失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.current = 1
  loadData()
}

// 重置
const handleReset = () => {
  searchForm.targetType = null
  searchForm.username = ''
  pagination.current = 1
  loadData()
}

// 刷新
const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

// 表格变化处理
const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
}

// 导出数据
const handleExport = () => {
  // TODO: 实现导出功能
  message.info('导出功能开发中...')
  
  // 导出逻辑示例：
  // 1. 获取所有数据（不分页）
  // 2. 转换为 CSV 或 Excel 格式
  // 3. 触发浏览器下载
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.like-list {
  padding: 24px;
}

.mb-4 {
  margin-bottom: 16px;
}

:deep(.ant-statistic-content-value) {
  font-size: 20px;
  font-weight: 600;
}
</style>
