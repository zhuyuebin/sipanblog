
<template>
  <div class="spam-analysis-container">
    <a-page-header
      title="评论数据分析"
      sub-title="智能识别和监控垃圾评论"
    >
      <template #extra>
        <a-space>
          <a-range-picker
            v-model:value="dateRange"
            @change="handleDateChange"
            :presets="presetRanges"
          />
          <a-button type="primary" @click="refreshData">
            <reload-outlined />
            刷新数据
          </a-button>
        </a-space>
      </template>
    </a-page-header>

    <!-- KPI卡片区域 -->
    <a-row :gutter="16" class="kpi-row">
      <a-col :xs="24" :sm="12" :lg="6">
        <a-card :bordered="false" class="kpi-card today-comments">
          <div class="kpi-header">
            <div class="kpi-icon">
              <message-outlined />
            </div>
            <div class="kpi-title">今日评论总数</div>
          </div>
          <div class="kpi-value">{{ dashboard.todayCommentCount }}</div>
          <div class="kpi-trend">
            <span :class="getTrendClass(dashboard.todayCommentChangeRate)">
              <caret-up-outlined v-if="dashboard.todayCommentChangeRate > 0" />
              <caret-down-outlined v-else-if="dashboard.todayCommentChangeRate < 0" />
              {{ Math.abs(dashboard.todayCommentChangeRate || 0) }}%
            </span>
            <span class="trend-label">较昨日</span>
          </div>
        </a-card>
      </a-col>
      
      <a-col :xs="24" :sm="12" :lg="6">
        <a-card :bordered="false" class="kpi-card spam-detection">
          <div class="kpi-header">
            <div class="kpi-icon">
              <warning-outlined />
            </div>
            <div class="kpi-title">垃圾评论识别</div>
          </div>
          <div class="kpi-value">{{ dashboard.todaySpamCount }}</div>
          <div class="kpi-sub-value">占比: {{ dashboard.todaySpamRate?.toFixed(1) }}%</div>
          <div class="kpi-trend">
            <span :class="getTrendClass(dashboard.spamRateChange, true)">
              <caret-up-outlined v-if="dashboard.spamRateChange > 0" />
              <caret-down-outlined v-else-if="dashboard.spamRateChange < 0" />
              {{ Math.abs(dashboard.spamRateChange || 0).toFixed(1) }}
            </span>
            <span class="trend-label">较昨日</span>
          </div>
        </a-card>
      </a-col>
      
      <a-col :xs="24" :sm="12" :lg="6">
        <a-card :bordered="false" class="kpi-card pending-review">
          <div class="kpi-header">
            <div class="kpi-icon">
              <clock-circle-outlined />
            </div>
            <div class="kpi-title">待审核评论</div>
          </div>
          <div class="kpi-value">{{ dashboard.pendingReviewCount }}</div>
          <div class="kpi-trend">
            <span :class="getTrendClass(dashboard.pendingReviewChange, true)">
              <caret-up-outlined v-if="dashboard.pendingReviewChange > 0" />
              <caret-down-outlined v-else-if="dashboard.pendingReviewChange < 0" />
              {{ Math.abs(dashboard.pendingReviewChange || 0) }}
            </span>
            <span class="trend-label">较昨日</span>
          </div>
        </a-card>
      </a-col>
      
      <a-col :xs="24" :sm="12" :lg="6">
        <a-card :bordered="false" class="kpi-card accuracy-rate">
          <div class="kpi-header">
            <div class="kpi-icon">
              <check-circle-outlined />
            </div>
            <div class="kpi-title">识别准确率</div>
          </div>
          <div class="kpi-value">{{ dashboard.accuracyRate?.toFixed(1) }}%</div>
          <div class="kpi-trend">
            <span :class="getTrendClass(dashboard.accuracyChange)">
              <caret-up-outlined v-if="dashboard.accuracyChange > 0" />
              <caret-down-outlined v-else-if="dashboard.accuracyChange < 0" />
              {{ Math.abs(dashboard.accuracyChange || 0) }}%
            </span>
            <span class="trend-label">较昨日</span>
          </div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 趋势图区域 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :span="24">
        <a-card title="近7天评论质量趋势" :bordered="false">
          <div ref="trendChartRef" style="height: 350px"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 饼图和柱状图 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :xs="24" :lg="12">
        <a-card title="垃圾评论类型分布" :bordered="false">
          <div ref="typePieChartRef" style="height: 300px"></div>
        </a-card>
      </a-col>
      
      <a-col :xs="24" :lg="12">
        <a-card title="高风险用户TOP10" :bordered="false">
          <div ref="highRiskUsersChartRef" style="height: 300px"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 热力图和敏感词云 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :xs="24" :lg="16">
        <a-card title="24小时×7天垃圾评论密度热力图" :bordered="false">
          <div ref="heatmapChartRef" style="height: 350px"></div>
        </a-card>
      </a-col>
      
      <a-col :xs="24" :lg="8">
        <a-card title="高频敏感词TOP50" :bordered="false">
          <div ref="wordCloudChartRef" style="height: 350px"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 实时评论列表 -->
    <a-row :gutter="16" class="table-row">
      <a-col :span="24">
        <a-card title="实时评论风险监控" :bordered="false">
          <template #extra>
            <a-space>
              <a-select
                v-model:value="riskFilter"
                style="width: 120px"
                placeholder="风险等级"
                @change="loadRealtimeComments"
              >
                <a-select-option value="">全部</a-select-option>
                <a-select-option value="HIGH">高风险</a-select-option>
                <a-select-option value="MEDIUM">中风险</a-select-option>
                <a-select-option value="LOW">低风险</a-select-option>
              </a-select>
            </a-space>
          </template>
          
          <a-table
            :columns="commentColumns"
            :data-source="realtimeComments"
            :loading="tableLoading"
            :pagination="pagination"
            @change="handleTableChange"
            row-key="id"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'content'">
                <a-tooltip :title="record.content">
                  <div class="content-cell">{{ record.content }}</div>
                </a-tooltip>
              </template>
              
              <template v-if="column.key === 'riskScore'">
                <a-progress
                  :percent="record.riskScore"
                  :stroke-color="getRiskColor(record.riskScore)"
                  size="small"
                  :format="() => record.riskScore"
                />
              </template>
              
              <template v-if="column.key === 'riskLevel'">
                <a-tag :color="getRiskLevelColor(record.riskLevel)">
                  {{ record.riskLevel }}
                </a-tag>
              </template>
              
              <template v-if="column.key === 'suggestedAction'">
                <a-tag :color="getActionColor(record.suggestedAction)">
                  {{ getActionText(record.suggestedAction) }}
                </a-tag>
              </template>
              
              <template v-if="column.key === 'action'">
                <a-space>
                  <a-button type="link" size="small" @click="viewCommentDetail(record)">
                    详情
                  </a-button>
                  <router-link :to="'/blog/comment'">
                    <a-button type="link" size="small">
                      去操作
                    </a-button>
                  </router-link>
                </a-space>
              </template>
            </template>
          </a-table>
        </a-card>
      </a-col>
    </a-row>

    <!-- 评论详情弹窗 -->
    <a-modal
      v-model:open="detailModalVisible"
      title="评论风险分析详情"
      width="800px"
      :footer="null"
    >
      <a-descriptions bordered :column="2" v-if="currentComment">
        <a-descriptions-item label="评论内容" :span="2">
          {{ currentComment.content }}
        </a-descriptions-item>
        <a-descriptions-item label="评论者">
          {{ currentComment.username }}
        </a-descriptions-item>
        <a-descriptions-item label="发布时间">
          {{ currentComment.createTime }}
        </a-descriptions-item>
        <a-descriptions-item label="综合风险评分" :span="2">
          <a-progress
            :percent="currentComment.totalRiskScore"
            :stroke-color="getRiskColor(currentComment.totalRiskScore)"
            size="default"
          />
        </a-descriptions-item>
        <a-descriptions-item label="文本风险">
          <a-tag :color="getRiskLevelColor(currentComment.textRisk?.level)">
            {{ currentComment.textRisk?.score }} ({{ currentComment.textRisk?.level }})
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="行为风险">
          <a-tag :color="getRiskLevelColor(currentComment.behaviorRisk?.level)">
            {{ currentComment.behaviorRisk?.score }} ({{ currentComment.behaviorRisk?.level }})
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="时间风险">
          <a-tag :color="getRiskLevelColor(currentComment.timeRisk?.level)">
            {{ currentComment.timeRisk?.score }} ({{ currentComment.timeRisk?.level }})
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="社交风险">
          <a-tag :color="getRiskLevelColor(currentComment.socialRisk?.level)">
            {{ currentComment.socialRisk?.score }} ({{ currentComment.socialRisk?.level }})
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="建议操作" :span="2">
          <a-tag :color="getActionColor(currentComment.suggestedAction)">
            {{ getActionText(currentComment.suggestedAction) }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="风险因素" :span="2">
          <a-space wrap>
            <a-tag v-for="(factor, index) in currentComment.riskFactors" :key="index">
              {{ factor }}
            </a-tag>
          </a-space>
        </a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import * as echarts from 'echarts'
import 'echarts-wordcloud'
import {
  ReloadOutlined,
  MessageOutlined,
  WarningOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
  CaretUpOutlined,
  CaretDownOutlined
} from '@ant-design/icons-vue'
import {
  getSpamDashboard,
  getSpamTrend,
  getHighRiskUsers,
  getSensitiveWords,
  getCommentAnalysis,
  getSpamTypeDistribution,
  getSpamHeatmap,
  getRealtimeComments
} from '@/api/analysis'
import dayjs from 'dayjs'

// 日期范围
const dateRange = ref([dayjs().subtract(7, 'day'), dayjs()])
const presetRanges = [
  {
    label: '最近7天',
    value: [dayjs().subtract(7, 'day'), dayjs()]
  },
  {
    label: '最近30天',
    value: [dayjs().subtract(30, 'day'), dayjs()]
  },
  {
    label: '本月',
    value: [dayjs().startOf('month'), dayjs().endOf('month')]
  }
]

// Dashboard数据
const dashboard = reactive({
  todayCommentCount: 0,
  todayCommentChangeRate: 0,
  todaySpamCount: 0,
  todaySpamRate: 0,
  spamRateChange: 0,
  pendingReviewCount: 0,
  pendingReviewChange: 0,
  accuracyRate: 0,
  accuracyChange: 0
})

// 图表引用
const trendChartRef = ref(null)
const typePieChartRef = ref(null)
const highRiskUsersChartRef = ref(null)
const heatmapChartRef = ref(null)
const wordCloudChartRef = ref(null)

// 实时评论列表
const realtimeComments = ref([])
const tableLoading = ref(false)
const riskFilter = ref('')
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0
})

// 评论表格列定义
const commentColumns = [
  {
    title: '评论内容',
    dataIndex: 'content',
    key: 'content',
    ellipsis: true,
    width: 300
  },
  {
    title: '评论者',
    dataIndex: 'username',
    key: 'username',
    width: 120
  },
  {
    title: '风险评分',
    dataIndex: 'riskScore',
    key: 'riskScore',
    width: 150
  },
  {
    title: '风险等级',
    dataIndex: 'riskLevel',
    key: 'riskLevel',
    width: 100
  },
  {
    title: '建议操作',
    dataIndex: 'suggestedAction',
    key: 'suggestedAction',
    width: 120
  },
  {
    title: '发布时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 180
  },
  {
    title: '操作',
    key: 'action',
    width: 150,
    fixed: 'right'
  }
]

// 详情弹窗
const detailModalVisible = ref(false)
const currentComment = ref(null)

// 加载Dashboard数据
const loadDashboard = async () => {
  try {
    const res = await getSpamDashboard()
    if (res.code === 200 && res.data) {
      Object.assign(dashboard, res.data)
    }
  } catch (error) {
    console.error('加载Dashboard数据失败:', error)
  }
}

// 加载趋势图数据
const loadTrendChart = async () => {
  try {
    const startDate = dateRange.value[0].format('YYYY-MM-DD')
    const endDate = dateRange.value[1].format('YYYY-MM-DD')
    const res = await getSpamTrend(startDate, endDate, 'day')
    
    if (res.code === 200 && res.data) {
      renderTrendChart(res.data)
    }
  } catch (error) {
    console.error('加载趋势数据失败:', error)
  }
}

// 渲染趋势图
const renderTrendChart = (data) => {
  const chart = echarts.init(trendChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' }
    },
    legend: {
      data: ['总评论数', '垃圾评论占比']
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: data.dates
    },
    yAxis: [
      {
        type: 'value',
        name: '评论数量',
        position: 'left'
      },
      {
        type: 'value',
        name: '垃圾率%',
        position: 'right',
        axisLabel: { formatter: '{value}%' }
      }
    ],
    series: [
      {
        name: '总评论数',
        type: 'line',
        smooth: true,
        data: data.totalComments,
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(24, 144, 255, 0.3)' },
            { offset: 1, color: 'rgba(24, 144, 255, 0.05)' }
          ])
        }
      },
      {
        name: '垃圾评论占比',
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        data: data.spamRates,
        lineStyle: { color: '#f5222d' },
        itemStyle: { color: '#f5222d' }
      }
    ]
  }
  chart.setOption(option)
  
  window.addEventListener('resize', () => {
    chart.resize()
  })
}

// 加载类型分布数据
const loadTypeDistribution = async () => {
  try {
    const startDate = dateRange.value[0].format('YYYY-MM-DD')
    const endDate = dateRange.value[1].format('YYYY-MM-DD')
    const res = await getSpamTypeDistribution(startDate, endDate)
    
    if (res.code === 200 && res.data) {
      renderTypePieChart(res.data)
    }
  } catch (error) {
    console.error('加载类型分布失败:', error)
  }
}

// 渲染类型饼图
const renderTypePieChart = (data) => {
  const chart = echarts.init(typePieChartRef.value)
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left'
    },
    series: [
      {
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
          formatter: '{b}: {d}%'
        },
        data: data.types
      }
    ]
  }
  chart.setOption(option)
}

// 加载高风险用户
const loadHighRiskUsers = async () => {
  try {
    const res = await getHighRiskUsers(10)
    
    if (res.code === 200 && res.data) {
      renderHighRiskUsersChart(res.data)
    }
  } catch (error) {
    console.error('加载高风险用户失败:', error)
  }
}

// 渲染高风险用户柱状图
const renderHighRiskUsersChart = (users) => {
  const chart = echarts.init(highRiskUsersChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      max: 100
    },
    yAxis: {
      type: 'category',
      data: users.map(u => u.username).reverse(),
      axisLabel: {
        interval: 0,
        formatter: (value) => {
          return value.length > 8 ? value.substring(0, 8) + '...' : value
        }
      }
    },
    series: [
      {
        type: 'bar',
        data: users.map(u => u.riskScore).reverse(),
        itemStyle: {
          color: (params) => {
            if (params.value >= 80) return '#cf1322'
            if (params.value >= 60) return '#f5222d'
            if (params.value >= 40) return '#fa8c16'
            return '#faad14'
          }
        },
        label: {
          show: true,
          position: 'right',
          formatter: '{c}分'
        }
      }
    ]
  }
  chart.setOption(option)
}

// 加载热力图数据
const loadHeatmap = async () => {
  try {
    const startDate = dateRange.value[0].format('YYYY-MM-DD')
    const endDate = dateRange.value[1].format('YYYY-MM-DD')
    const res = await getSpamHeatmap(startDate, endDate)
    
    if (res.code === 200 && res.data) {
      renderHeatmap(res.data)
    }
  } catch (error) {
    console.error('加载热力图失败:', error)
  }
}

// 渲染热力图
const renderHeatmap = (data) => {
  const chart = echarts.init(heatmapChartRef.value)
  
  const hours = Array.from({ length: 24 }, (_, i) => `${i}:00`)
  const days = ['周日', '周六', '周五', '周四', '周三', '周二', '周一']
  
  const option = {
    tooltip: {
      position: 'top',
      formatter: (params) => {
        return `${days[params.value[1]]} ${hours[params.value[0]]}<br/>风险密度: ${params.value[2]}`
      }
    },
    grid: {
      height: '70%',
      top: '10%'
    },
    xAxis: {
      type: 'category',
      data: hours,
      splitArea: { show: true }
    },
    yAxis: {
      type: 'category',
      data: days,
      splitArea: { show: true }
    },
    visualMap: {
      min: 0,
      max: 100,
      calculable: true,
      orient: 'horizontal',
      left: 'center',
      bottom: '0%',
      inRange: {
        color: ['#f0f0f0', '#ffccc7', '#ff7875', '#cf1322']
      }
    },
    series: [{
      type: 'heatmap',
      data: data.data,
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(0, 0, 0, 0.5)'
        }
      }
    }]
  }
  chart.setOption(option)
}

// 加载敏感词云
const loadWordCloud = async () => {
  try {
    const res = await getSensitiveWords(50)
    
    if (res.code === 200 && res.data) {
      renderWordCloud(res.data)
    }
  } catch (error) {
    console.error('加载敏感词失败:', error)
  }
}

// 渲染词云
const renderWordCloud = (words) => {
  const chart = echarts.init(wordCloudChartRef.value)
  const option = {
    tooltip: {
      show: true
    },
    series: [{
      type: 'wordCloud',
      gridSize: 8,
      sizeRange: [12, 50],
      rotationRange: [-45, 45],
      shape: 'circle',
      textStyle: {
        fontFamily: 'sans-serif',
        fontWeight: 'bold',
        color: () => {
          const colors = ['#1890ff', '#52c41a', '#faad14', '#f5222d', '#722ed1', '#13c2c2']
          return colors[Math.floor(Math.random() * colors.length)]
        }
      },
      emphasis: {
        textStyle: {
          shadowBlur: 10,
          shadowColor: '#333'
        }
      },
      data: words.map(w => ({
        name: w.word,
        value: w.count
      }))
    }]
  }
  chart.setOption(option)
}

// 加载实时评论列表
const loadRealtimeComments = async () => {
  tableLoading.value = true
  try {
    const res = await getRealtimeComments(
      pagination.current,
      pagination.pageSize,
      riskFilter.value || undefined
    )
    
    if (res.code === 200 && res.data) {
      realtimeComments.value = res.data.records || []
      pagination.total = res.data.total || 0
    }
  } catch (error) {
    console.error('加载实时评论失败:', error)
  } finally {
    tableLoading.value = false
  }
}

// 表格分页变化
const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadRealtimeComments()
}

// 查看评详情
const viewCommentDetail = async (comment) => {
  try {
    const res = await getCommentAnalysis(comment.id)
    if (res.code === 200 && res.data) {
      currentComment.value = res.data
      detailModalVisible.value = true
    }
  } catch (error) {
    console.error('获取评论详情失败:', error)
    message.error('获取评论详情失败')
  }
}

// 刷新数据
const refreshData = () => {
  loadAllData()
  message.success('数据已刷新')
}

// 日期范围变化
const handleDateChange = () => {
  loadAllData()
}

// 加载所有数据
const loadAllData = async () => {
  await Promise.all([
    loadDashboard(),
    loadTrendChart(),
    loadTypeDistribution(),
    loadHighRiskUsers(),
    loadHeatmap(),
    loadWordCloud(),
    loadRealtimeComments()
  ])
}

// 辅助函数
const getTrendClass = (value, inverse = false) => {
  if (value === 0) return ''
  const positive = inverse ? value < 0 : value > 0
  return positive ? 'trend-up' : 'trend-down'
}

const getRiskColor = (score) => {
  if (score >= 80) return '#cf1322'
  if (score >= 60) return '#f5222d'
  if (score >= 40) return '#fa8c16'
  if (score >= 20) return '#faad14'
  return '#52c41a'
}

const getRiskLevelColor = (level) => {
  const colors = {
    'CRITICAL': '#cf1322',
    'HIGH': '#f5222d',
    'MEDIUM': '#fa8c16',
    'LOW': '#52c41a'
  }
  return colors[level] || '#d9d9d9'
}

const getActionColor = (action) => {
  const colors = {
    'REJECT': '#f5222d',   // 建议不通过 - 红色
    'REVIEW': '#fa8c16',   // 审核员酌情判断 - 橙色
    'PASS': '#52c41a'      // 建议通过 - 绿色
  }
  return colors[action] || '#d9d9d9'
}

const getActionText = (action) => {
  const texts = {
    'REJECT': '建议不通过',
    'REVIEW': '审核员酌情判断',
    'PASS': '建议通过'
  }
  return texts[action] || action
}

onMounted(async () => {
  await nextTick()
  loadAllData()
})
</script>

<style lang="less" scoped>
.spam-analysis-container {
  padding: 0;
  
  .kpi-row {
    margin-bottom: 24px;
    
    .kpi-card {
      border-radius: 8px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      transition: all 0.3s;
      height: 180px;
      display: flex;
      flex-direction: column;
      justify-content: flex-start;
      padding: 14px 18px 14px 14px;
      
      &:hover {
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
        transform: translateY(-2px);
      }
      
      .kpi-header {
        display: flex;
        align-items: center;
        margin-bottom: 8px;
        
        .kpi-icon {
          width: 40px;
          height: 40px;
          border-radius: 8px;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 20px;
          margin-right: 10px;
          flex-shrink: 0;
        }
        
        .kpi-title {
          font-size: 13px;
          color: #8c8c8c;
          font-weight: 500;
          line-height: 1.3;
        }
      }
      
      .kpi-value {
        font-size: 30px;
        font-weight: bold;
        color: #262626;
        line-height: 1;
        margin: 8px 0 6px 0;
      }
      
      .kpi-sub-value {
        font-size: 12px;
        color: #8c8c8c;
        margin-bottom: 4px;
        line-height: 1.3;
      }
      
      .kpi-trend {
        display: flex;
        align-items: center;
        font-size: 12px;
        line-height: 1.3;
        
        .trend-label {
          color: #8c8c8c;
          margin-left: 6px;
        }
      }
      
      // 今日评论卡片
      &.today-comments {
        .kpi-icon {
          background-color: #e6f7ff;
          color: #1890ff;
        }
      }
      
      // 垃圾评论卡片
      &.spam-detection {
        .kpi-icon {
          background-color: #fff1f0;
          color: #f5222d;
        }
        .kpi-value {
          color: #f5222d;
        }
      }
      
      // 待审核卡片
      &.pending-review {
        .kpi-icon {
          background-color: #fff7e6;
          color: #fa8c16;
        }
      }
      
      // 准确率卡片
      &.accuracy-rate {
        .kpi-icon {
          background-color: #f6ffed;
          color: #52c41a;
        }
        .kpi-value {
          color: #52c41a;
        }
      }
    }
  }
  
  .chart-row {
    margin-bottom: 16px;
  }
  
  .table-row {
    margin-bottom: 16px;
  }
  
  .trend-up {
    color: #f5222d;
    margin-left: 8px;
    font-size: 14px;
  }
  
  .trend-down {
    color: #52c41a;
    margin-left: 8px;
    font-size: 14px;
  }
  
  .content-cell {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    max-width: 300px;
  }
}
</style>
