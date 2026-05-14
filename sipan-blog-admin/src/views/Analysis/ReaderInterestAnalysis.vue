<template>
  <div class="reader-interest-container">
    <a-page-header
      title="读者阅读兴趣迁移分析"
      sub-title="分析用户阅读兴趣的变化趋势和迁移路径"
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

    <!-- 标签热度趋势图 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :span="24">
        <a-card title="标签热度趋势（Top 10）" :bordered="false">
          <div ref="tagHeatChartRef" style="height: 400px"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 兴趣多样性指数 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :span="24">
        <a-card title="用户兴趣多样性指数" :bordered="false">
          <template #extra>
            <a-tooltip title="多样性指数越高，表示用户阅读的标签种类越丰富，信息茧房风险越低">
              <info-circle-outlined style="color: #1890ff; cursor: pointer" />
            </a-tooltip>
          </template>
          <div ref="diversityChartRef" style="height: 350px"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 兴趣迁移桑基图 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :span="24">
        <a-card title="用户兴趣迁移路径（桑基图）" :bordered="false">
          <template #extra>
            <a-space>
              <span>对比时间段：</span>
              <a-range-picker
                v-model:value="migrationDateRange"
                @change="loadMigrationChart"
              />
            </a-space>
          </template>
          <div ref="migrationChartRef" style="height: 500px"></div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 标签相关性热力图 -->
    <a-row :gutter="16" class="chart-row">
      <a-col :span="24">
        <a-card title="标签关联性分析（热力图）" :bordered="false">
          <template #extra>
            <a-tooltip title="颜色越深表示两个标签的共现频率越高，用户同时阅读这两个标签的文章越多">
              <info-circle-outlined style="color: #1890ff; cursor: pointer" />
            </a-tooltip>
          </template>
          <div ref="correlationChartRef" style="height: 450px"></div>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import * as echarts from 'echarts'
import {
  ReloadOutlined,
  InfoCircleOutlined
} from '@ant-design/icons-vue'
import {
  getTagHeatTrend,
  getInterestMigration,
  getTagCorrelation,
  getInterestDiversity
} from '@/api/analysis'
import dayjs from 'dayjs'

// 日期范围
const dateRange = ref([dayjs().subtract(30, 'day'), dayjs()])
const migrationDateRange = ref([dayjs().subtract(14, 'day'), dayjs()])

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
    label: '最近90天',
    value: [dayjs().subtract(90, 'day'), dayjs()]
  }
]

// 图表引用
const tagHeatChartRef = ref(null)
const diversityChartRef = ref(null)
const migrationChartRef = ref(null)
const correlationChartRef = ref(null)

// 加载标签热度趋势图
const loadTagHeatChart = async () => {
  try {
    const startDate = dateRange.value[0].format('YYYY-MM-DD')
    const endDate = dateRange.value[1].format('YYYY-MM-DD')
    const res = await getTagHeatTrend(startDate, endDate, 10)
    
    if (res.code === 200 && res.data) {
      renderTagHeatChart(res.data)
    }
  } catch (error) {
    console.error('加载标签热度趋势失败:', error)
    message.error('加载标签热度趋势失败')
  }
}

// 渲染标签热度趋势图
const renderTagHeatChart = (data) => {
  const chart = echarts.init(tagHeatChartRef.value)
  
  // 获取所有日期
  const allDates = data.length > 0 ? data[0].dates : []
  
  const series = data.map((tag, index) => ({
    name: tag.tagName,
    type: 'line',
    smooth: true,
    data: tag.pvList,
    emphasis: { focus: 'series' }
  }))
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' }
    },
    legend: {
      data: data.map(t => t.tagName),
      top: 10,
      type: 'scroll'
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
      data: allDates
    },
    yAxis: {
      type: 'value',
      name: '访问量(PV)'
    },
    series: series
  }
  
  chart.setOption(option)
  
  window.addEventListener('resize', () => {
    chart.resize()
  })
}

// 加载兴趣多样性指数
const loadDiversityChart = async () => {
  try {
    const startDate = dateRange.value[0].format('YYYY-MM-DD')
    const endDate = dateRange.value[1].format('YYYY-MM-DD')
    const res = await getInterestDiversity(startDate, endDate)
    
    if (res.code === 200 && res.data) {
      renderDiversityChart(res.data)
    }
  } catch (error) {
    console.error('加载兴趣多样性指数失败:', error)
    message.error('加载兴趣多样性指数失败')
  }
}

// 渲染兴趣多样性指数
const renderDiversityChart = (data) => {
  const chart = echarts.init(diversityChartRef.value)
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' }
    },
    legend: {
      data: ['平均标签数', '多样性指数'],
      top: 10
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
        name: '平均标签数',
        position: 'left'
      },
      {
        type: 'value',
        name: '多样性指数',
        position: 'right',
        min: 0,
        max: 1
      }
    ],
    series: [
      {
        name: '平均标签数',
        type: 'line',
        smooth: true,
        data: data.avgTagCountList,
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(24, 144, 255, 0.3)' },
            { offset: 1, color: 'rgba(24, 144, 255, 0.05)' }
          ])
        }
      },
      {
        name: '多样性指数',
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        data: data.diversityIndexList,
        lineStyle: { color: '#52c41a' },
        itemStyle: { color: '#52c41a' },
        markLine: {
          data: [{ yAxis: 0.6, name: '健康阈值' }],
          lineStyle: { color: '#faad14', type: 'dashed' }
        }
      }
    ]
  }
  
  chart.setOption(option)
}

// 加载兴趣迁移桑基图
const loadMigrationChart = async () => {
  try {
    const period1Start = migrationDateRange.value[0].subtract(14, 'day').format('YYYY-MM-DD')
    const period1End = migrationDateRange.value[0].format('YYYY-MM-DD')
    const period2Start = migrationDateRange.value[1].subtract(14, 'day').format('YYYY-MM-DD')
    const period2End = migrationDateRange.value[1].format('YYYY-MM-DD')
    
    const res = await getInterestMigration(period1Start, period1End, period2Start, period2End, 5)
    
    if (res.code === 200 && res.data) {
      renderMigrationChart(res.data)
    }
  } catch (error) {
    console.error('加载兴趣迁移数据失败:', error)
    message.error('加载兴趣迁移数据失败')
  }
}

// 渲染兴趣迁移桑基图
const renderMigrationChart = (data) => {
  const chart = echarts.init(migrationChartRef.value)
  
  // 收集所有唯一的标签
  const tagSet = new Set()
  data.forEach(item => {
    tagSet.add(item.sourceTag)
    tagSet.add(item.targetTag)
  })
  
  // 构建节点
  const nodes = Array.from(tagSet).map(tag => ({
    name: tag
  }))
  
  // 构建连线
  const links = data.map(item => ({
    source: item.sourceTag,
    target: item.targetTag,
    value: item.userCount
  }))
  
  const option = {
    tooltip: {
      trigger: 'item',
      triggerOn: 'mousemove',
      formatter: '{b}: {c} 人'
    },
    series: {
      type: 'sankey',
      layout: 'none',
      emphasis: {
        focus: 'adjacency'
      },
      data: nodes,
      links: links,
      lineStyle: {
        color: 'source',
        curveness: 0.5
      },
      label: {
        position: 'right',
        formatter: '{b}'
      }
    }
  }
  
  chart.setOption(option)
}

// 加载标签相关性热力图
const loadCorrelationChart = async () => {
  try {
    const startDate = dateRange.value[0].format('YYYY-MM-DD')
    const endDate = dateRange.value[1].format('YYYY-MM-DD')
    const res = await getTagCorrelation(startDate, endDate, 15)
    
    if (res.code === 200 && res.data) {
      renderCorrelationChart(res.data)
    }
  } catch (error) {
    console.error('加载标签相关性失败:', error)
    message.error('加载标签相关性失败')
  }
}

// 渲染标签相关性热力图
const renderCorrelationChart = (data) => {
  const chart = echarts.init(correlationChartRef.value)
  
  // 收集所有唯一的标签
  const tagSet = new Set()
  data.forEach(item => {
    tagSet.add(item.tag1)
    tagSet.add(item.tag2)
  })
  
  const tags = Array.from(tagSet)
  const tagIndex = {}
  tags.forEach((tag, index) => {
    tagIndex[tag] = index
  })
  
  // 构建热力图数据
  const heatmapData = data.map(item => [
    tagIndex[item.tag1],
    tagIndex[item.tag2],
    item.correlationScore
  ])
  
  const option = {
    tooltip: {
      position: 'top',
      formatter: (params) => {
        return `${tags[params.value[0]]} & ${tags[params.value[1]]}<br/>相关系数: ${params.value[2]}`
      }
    },
    grid: {
      height: '70%',
      top: '10%'
    },
    xAxis: {
      type: 'category',
      data: tags,
      splitArea: { show: true },
      axisLabel: {
        rotate: 45,
        interval: 0
      }
    },
    yAxis: {
      type: 'category',
      data: tags,
      splitArea: { show: true }
    },
    visualMap: {
      min: 0,
      max: 1,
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
      data: heatmapData,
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
    loadTagHeatChart(),
    loadDiversityChart(),
    loadMigrationChart(),
    loadCorrelationChart()
  ])
}

onMounted(async () => {
  await nextTick()
  loadAllData()
})
</script>

<style lang="less" scoped>
.reader-interest-container {
  padding: 0;
  
  .chart-row {
    margin-bottom: 16px;
  }
}
</style>
