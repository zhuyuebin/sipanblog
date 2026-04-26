<template>
  <div class="dashboard">
    <!-- 数据卡片 -->
    <a-row :gutter="16" class="mb-4">
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="用户总数"
            :value="statistics.userCount"
            :value-style="{ color: '#3f8600' }"
          >
            <template #prefix>
              <user-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">人</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="文章总数"
            :value="statistics.postCount"
            :value-style="{ color: '#cf1322' }"
          >
            <template #prefix>
              <file-text-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">篇</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="评论总数"
            :value="statistics.commentCount"
          >
            <template #prefix>
              <message-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">条</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="今日点赞"
            :value="statistics.todayLikeCount"
            :value-style="{ color: '#eb2f96' }"
          >
            <template #prefix>
              <heart-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">次</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="今日 PV"
            :value="statistics.todayPv"
          >
            <template #prefix>
              <eye-outlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="今日 UV"
            :value="statistics.todayUv"
          >
            <template #prefix>
              <user-outlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="图片总数"
            :value="statistics.imageCount"
            :value-style="{ color: '#722ed1' }"
          >
            <template #prefix>
              <picture-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">张</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="图片占用"
            :value="statistics.imageSizeMB"
            :precision="2"
            :value-style="{ color: '#fa8c16' }"
          >
            <template #prefix>
              <database-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">MB</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="附件总数"
            :value="statistics.attachmentCount"
            :value-style="{ color: '#13c2c2' }"
          >
            <template #prefix>
              <file-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">个</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :bordered="false" class="stat-card">
          <a-statistic
            title="附件占用"
            :value="statistics.attachmentSizeMB"
            :precision="2"
            :value-style="{ color: '#52c41a' }"
          >
            <template #prefix>
              <database-outlined />
            </template>
            <template #suffix>
              <span class="stat-suffix">MB</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
    </a-row>

    <!-- 图表区域 -->
    <a-row :gutter="16" class="mb-4">
      <a-col :span="12">
        <a-card title="最近七日访问趋势" :bordered="false">
          <div ref="pvChartRef" style="height: 300px;"></div>
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card :bordered="false">
          <template #title>
            <span>文章分类统计</span>
            <a-tooltip placement="topRight" trigger="click">
              <template #title>
                <div style="max-width: 400px; line-height: 1.8;">
                  <p style="margin-bottom: 8px;"><strong>📊 统计说明：</strong></p>
                  <p style="margin-bottom: 8px;">• 仅统计<strong style="color: #52c41a;">已发布</strong>且<strong style="color: #52c41a;">未删除</strong>的文章</p>
                  <p style="margin-bottom: 8px;">• 按文章标签（Tag）进行分类统计</p>
                  <p style="margin-bottom: 8px;">• 仅显示文章数量最多的前 5 个标签</p>
                  <a-divider style="margin: 8px 0;" />
                  <p style="margin-bottom: 8px;"><strong>❓ 为何与顶部"文章总数"不一致？</strong></p>
                  <p style="margin-bottom: 4px; color: #666;"><strong>原因一：统计范围不同</strong></p>
                  <ul style="margin: 4px 0; padding-left: 20px; color: #666;">
                    <li>顶部"文章总数"：包含所有状态的文章（草稿、待审核、已发布、已拒绝）</li>
                    <li>本图表：仅统计<strong style="color: #52c41a;">已发布</strong>的文章</li>
                  </ul>
                  <p style="margin-top: 8px; margin-bottom: 4px; color: #666;"><strong>原因二：一篇文章可能有多个标签</strong></p>
                  <ul style="margin: 4px 0; padding-left: 20px; color: #666;">
                    <li>如果一篇文章同时属于多个标签，会在每个标签下都被统计一次</li>
                    <li>例如：一篇文章同时有"Vue"和"前端"两个标签，会被统计 2 次</li>
                  </ul>
                  <p style="margin-top: 8px; color: #999; font-size: 12px;">因此：分类统计总数通常 ≥ 已发布文章数</p>
                </div>
              </template>
              <question-circle-outlined style="margin-left: 8px; color: #1890ff; cursor: pointer; font-size: 16px;" />
            </a-tooltip>
          </template>
          <div ref="categoryChartRef" style="height: 300px;"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 资源统计图表 -->
    <a-row :gutter="16">
      <a-col :span="12">
        <a-card title="图片资源按业务类型统计" :bordered="false">
          <div ref="imageBizTypeChartRef" style="height: 300px;"></div>
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card title="文件资源按文件类型统计" :bordered="false">
          <div ref="fileTypeChartRef" style="height: 300px;"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 快捷入口 -->
    <a-card title="快捷入口" :bordered="false" class="mt-4">
      <a-row :gutter="16">
        <a-col :span="6" v-for="item in shortcuts" :key="item.name">
          <div class="shortcut-item" @click="navigateTo(item.path)">
            <component :is="item.icon" class="shortcut-icon" />
            <div class="shortcut-title">{{ item.title }}</div>
          </div>
        </a-col>
      </a-row>
    </a-card>

    <!-- 最新动态 -->
    <a-card title="最新动态" :bordered="false" class="mt-4">
      <template #extra>
        <a-button type="link" @click="handleRefresh" :loading="loading">
          <template #icon>
            <reload-outlined :spin="loading" />
          </template>
          {{ loading ? '刷新中...' : '刷新' }}
        </a-button>
      </template>
      <a-timeline>
        <a-timeline-item
          v-for="(activity, index) in activities"
          :key="index"
          :color="getActivityColor(activity)"
        >
          <p>{{ activity.content }}</p>
          <span class="time-text">{{ activity.time }}</span>
        </a-timeline-item>
      </a-timeline>
      
      <!-- 分页器 -->
      <div class="pagination-container" v-if="totalActivities > pageSize">
        <a-pagination 
          v-model:current="currentPage" 
          v-model:page-size="pageSize"
          :total="totalActivities"
          show-less-items
          @change="handleActivityPageChange"
        />
      </div>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  UserOutlined,
  FileTextOutlined,
  MessageOutlined,
  EyeOutlined,
  SettingOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
  ReloadOutlined,
  PictureOutlined,
  DatabaseOutlined,
  FileOutlined,
  HeartOutlined,
  QuestionCircleOutlined
} from '@ant-design/icons-vue'
import * as echarts from 'echarts'
import { getDashboardStatistics, getPvTrend, getCategoryStatistics, getRecentActivities, getImageBizTypeStats, getFileTypeStats } from '@/api/dashboard'

const router = useRouter()

const loading = ref(false)

const statistics = reactive({
  userCount: 0,
  postCount: 0,
  commentCount: 0,
  todayPv: 0,
  todayUv: 0,
  imageCount: 0,
  imageSizeMB: 0,
  attachmentCount: 0,
  attachmentSizeMB: 0,
  todayLikeCount: 0
})

const pvChartRef = ref(null)
const categoryChartRef = ref(null)
const imageBizTypeChartRef = ref(null)
const fileTypeChartRef = ref(null)

const shortcuts = [
  { name: 'user', title: '用户管理', icon: UserOutlined, path: '/user/list' },
  { name: 'post-audit', title: '博文审核', icon: CheckCircleOutlined, path: '/blog/post' },
  { name: 'comment-audit', title: '评论审核', icon: MessageOutlined, path: '/blog/comment' },
  { name: 'audit', title: '实名认证审核', icon: CheckCircleOutlined, path: '/system/audit' },
  { name: 'setting', title: '系统设置', icon: SettingOutlined, path: '/system/log' }
]

// 动态列表（带分页）
const allActivities = ref([])
const currentPage = ref(1)
const pageSize = ref(5)
const totalActivities = ref(0)

// 当前显示的动态
const activities = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return allActivities.value.slice(start, end)
})

const navigateTo = (path) => {
  router.push(path)
}

// 根据动态内容返回颜色
const getActivityColor = (activity) => {
  if (activity.content.includes('注册')) return 'green'
  if (activity.content.includes('发布')) return 'blue'
  if (activity.content.includes('通过')) return 'lime'
  if (activity.content.includes('拒绝')) return 'red'
  return 'gray'
}

// 加载统计数据
const loadStatistics = async () => {
  try {
    const response = await getDashboardStatistics()
    Object.assign(statistics, {
      userCount: response.data.userCount || 0,
      postCount: response.data.postCount || 0,
      commentCount: response.data.commentCount || 0,
      todayPv: response.data.todayPv || 0,
      todayUv: response.data.todayUv || 0,
      imageCount: response.data.imageCount || 0,
      imageSizeMB: response.data.imageSizeMB || 0,
      attachmentCount: response.data.attachmentCount || 0,
      attachmentSizeMB: response.data.attachmentSizeMB || 0,
      todayLikeCount: response.data.todayLikeCount || 0
    })
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

// 加载 PV 趋势图
const loadPvTrend = async () => {
  try {
    const response = await getPvTrend()
    const trendData = response.data || []
    
    const pvChart = echarts.init(pvChartRef.value)
    pvChart.setOption({
      tooltip: {
        trigger: 'axis'
      },
      xAxis: {
        type: 'category',
        data: trendData.map(item => item.date)
      },
      yAxis: {
        type: 'value'
      },
      series: [{
        data: trendData.map(item => item.pvCount),
        type: 'line',
        smooth: true,
        itemStyle: {
          color: '#1890ff'
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(24,144,255,0.3)' },
            { offset: 1, color: 'rgba(24,144,255,0.01)' }
          ])
        }
      }]
    })
    
    return pvChart
  } catch (error) {
    console.error('加载 PV 趋势失败:', error)
  }
}

// 加载分类统计图
const loadCategoryStatistics = async () => {
  try {
    const response = await getCategoryStatistics()
    const categoryData = response.data || []
    
    const categoryChart = echarts.init(categoryChartRef.value)
    categoryChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c}篇 ({d}%)'
      },
      legend: {
        orient: 'vertical',
        left: 'left',
        data: categoryData.map(item => item.name)
      },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c}'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        data: categoryData.map((item, index) => ({
          value: item.value,
          name: item.name,
          itemStyle: {
            color: ['#1890ff', '#52c41a', '#faad14', '#f5222d', '#722ed1'][index % 5]
          }
        }))
      }]
    })
    
    return categoryChart
  } catch (error) {
    console.error('加载分类统计失败:', error)
  }
}

// 加载图片资源按业务类型统计图
const loadImageBizTypeChart = async () => {
  try {
    const response = await getImageBizTypeStats()
    const bizTypeData = response.data || []
    
    const imageBizTypeChart = echarts.init(imageBizTypeChartRef.value)
    imageBizTypeChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c}张 ({d}%)'
      },
      legend: {
        orient: 'vertical',
        left: 'left',
        data: bizTypeData.map(item => item.name)
      },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c}'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        data: bizTypeData.map((item, index) => ({
          value: item.value,
          name: item.name,
          itemStyle: {
            color: ['#722ed1', '#13c2c2', '#fa8c16', '#52c41a'][index % 4]
          }
        }))
      }]
    })
    
    return imageBizTypeChart
  } catch (error) {
    console.error('加载图片业务类型统计失败:', error)
  }
}

// 加载文件资源按文件类型统计图
const loadFileTypeChart = async () => {
  try {
    const response = await getFileTypeStats()
    const fileTypeData = response.data || []
    
    const fileTypeChart = echarts.init(fileTypeChartRef.value)
    fileTypeChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c}个 ({d}%)'
      },
      legend: {
        orient: 'vertical',
        left: 'left',
        type: 'scroll',
        data: fileTypeData.map(item => item.name)
      },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c}'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        data: fileTypeData.map((item, index) => ({
          value: item.value,
          name: item.name,
          itemStyle: {
            color: ['#1890ff', '#f5222d', '#faad14', '#13c2c2', '#722ed1', '#eb2f96', '#52c41a'][index % 7]
          }
        }))
      }]
    })
    
    return fileTypeChart
  } catch (error) {
    console.error('加载文件类型统计失败:', error)
  }
}

// 加载最新动态
const loadActivities = async () => {
  try {
    const response = await getRecentActivities()
    const activitiesData = response.data || []
    
    // 解析活动数据
    allActivities.value = activitiesData.map(item => {
      // 解析格式："内容 - 时间"
      const lastDashIndex = item.lastIndexOf(' - ')
      if (lastDashIndex > 0) {
        return {
          content: item.substring(0, lastDashIndex),
          time: item.substring(lastDashIndex + 3)
        }
      }
      return {
        content: item,
        time: ''
      }
    })
    
    totalActivities.value = allActivities.value.length
  } catch (error) {
    console.error('加载动态失败:', error)
  }
}

// 处理动态分页切换
const handleActivityPageChange = (page) => {
  currentPage.value = page
  // 滚动到卡片顶部
  const cardElement = document.querySelector('.mt-4')
  if (cardElement) {
    cardElement.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

// 刷新数据
const handleRefresh = async () => {
  if (loading.value) return // 防止重复点击
  
  loading.value = true
  try {
    console.log('开始刷新数据...')
    
    // 并行加载所有数据，提高速度
    await Promise.all([
      loadStatistics(),
      loadPvTrend(),
      loadCategoryStatistics(),
      loadImageBizTypeChart(),
      loadFileTypeChart(),
      loadActivities()
    ])
    
    message.success('刷新成功')
    console.log('数据刷新完成')
  } catch (error) {
    console.error('刷新失败:', error)
    
    // 提供更明确的错误提示
    if (error.response) {
      const status = error.response.status
      const errorMsg = error.response.data?.message || error.response.statusText
      
      switch (status) {
        case 401:
          message.error('登录已过期，请重新登录')
          break
        case 403:
          message.error('无权限访问，请联系管理员')
          break
        case 404:
          message.error('接口不存在：' + error.config?.url)
          break
        case 500:
          message.error('服务器错误：' + errorMsg)
          break
        default:
          message.error('刷新失败：' + errorMsg)
      }
    } else if (error.message) {
      message.error('网络错误：' + error.message)
    } else {
      message.error('刷新失败，请稍后重试')
    }
  } finally {
    loading.value = false
  }
}

// 初始化图表
const initCharts = async () => {
  // 加载统计数据
  await loadStatistics()
  
  // 加载 PV 趋势图
  const pvChart = await loadPvTrend()
  
  // 加载分类统计图
  const categoryChart = await loadCategoryStatistics()
  
  // 加载图片业务类型统计图
  const imageBizTypeChart = await loadImageBizTypeChart()
  
  // 加载文件类型统计图
  const fileTypeChart = await loadFileTypeChart()
  
  // 加载动态
  await loadActivities()
  
  // 响应式调整
  if (pvChart && categoryChart && imageBizTypeChart && fileTypeChart) {
    window.addEventListener('resize', () => {
      pvChart.resize()
      categoryChart.resize()
      imageBizTypeChart.resize()
      fileTypeChart.resize()
    })
  }
}

onMounted(() => {
  initCharts()
})
</script>

<style lang="less" scoped>
.dashboard {
  .mb-4 {
    margin-bottom: 16px;
  }

  .mt-4 {
    margin-top: 16px;
  }

  .stat-card {
    border-radius: 8px;
    box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.03);
    
    :deep(.ant-statistic-title) {
      font-size: 14px;
      color: rgba(0, 0, 0, 0.45);
    }
    
    :deep(.ant-statistic-content) {
      font-size: 24px;
      font-weight: 600;
    }
    
    .stat-suffix {
      font-size: 14px;
      margin-left: 4px;
    }
  }

  .shortcut-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 24px;
    cursor: pointer;
    transition: all 0.25s ease;
    border-radius: 8px;
    
    &:hover {
      background: #fafafa;
      transform: translateY(-1px);
    }
    
    .shortcut-icon {
      font-size: 32px;
      color: #1890ff;
      margin-bottom: 12px;
    }
    
    .shortcut-title {
      font-size: 14px;
      color: rgba(0, 0, 0, 0.85);
    }
  }

  .time-text {
    font-size: 12px;
    color: rgba(0, 0, 0, 0.45);
  }
  
  .pagination-container {
    margin-top: 16px;
    text-align: center;
  }
}
</style>
