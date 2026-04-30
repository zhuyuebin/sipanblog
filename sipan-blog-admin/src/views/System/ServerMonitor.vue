<template>
  <div class="server-monitor">
    <a-row :gutter="[16, 16]">
      <!-- CPU 信息卡片 -->
      <a-col :xs="24" :sm="12" :lg="8">
        <a-card title="CPU 使用率" :bordered="false" class="monitor-card">
          <div class="chart-container">
            <div class="circular-progress">
              <svg width="150" height="150" viewBox="0 0 150 150">
                <circle
                  cx="75"
                  cy="75"
                  r="60"
                  fill="none"
                  stroke="#f0f0f0"
                  stroke-width="12"
                />
                <circle
                  cx="75"
                  cy="75"
                  r="60"
                  fill="none"
                  stroke="#1890ff"
                  stroke-width="12"
                  :stroke-dasharray="circumference"
                  :stroke-dashoffset="circumference - (serverData.cpu?.used || 0) / 100 * circumference"
                  transform="rotate(-90 75 75)"
                  style="transition: stroke-dashoffset 0.5s ease"
                />
              </svg>
              <div class="progress-text">
                <div class="percentage">{{ serverData.cpu?.used || 0 }}%</div>
                <div class="label">已使用</div>
              </div>
            </div>
          </div>
          <a-descriptions size="small" :column="1" class="info-descriptions">
            <a-descriptions-item label="CPU核心数">{{ serverData.cpu?.cpuNum || 0 }} 核</a-descriptions-item>
            <a-descriptions-item label="空闲率">{{ serverData.cpu?.free || 0 }}%</a-descriptions-item>
          </a-descriptions>
        </a-card>
      </a-col>

      <!-- 内存信息卡片 -->
      <a-col :xs="24" :sm="12" :lg="8">
        <a-card title="内存使用率" :bordered="false" class="monitor-card">
          <div class="chart-container">
            <div class="circular-progress">
              <svg width="150" height="150" viewBox="0 0 150 150">
                <circle
                  cx="75"
                  cy="75"
                  r="60"
                  fill="none"
                  stroke="#f0f0f0"
                  stroke-width="12"
                />
                <circle
                  cx="75"
                  cy="75"
                  r="60"
                  fill="none"
                  stroke="#52c41a"
                  stroke-width="12"
                  :stroke-dasharray="circumference"
                  :stroke-dashoffset="circumference - (serverData.memory?.usage || 0) / 100 * circumference"
                  transform="rotate(-90 75 75)"
                  style="transition: stroke-dashoffset 0.5s ease"
                />
              </svg>
              <div class="progress-text">
                <div class="percentage">{{ serverData.memory?.usage || 0 }}%</div>
                <div class="label">已使用</div>
              </div>
            </div>
          </div>
          <a-descriptions size="small" :column="1" class="info-descriptions">
            <a-descriptions-item label="总内存">{{ formatSize(serverData.memory?.total) }}</a-descriptions-item>
            <a-descriptions-item label="已用">{{ formatSize(serverData.memory?.used) }}</a-descriptions-item>
            <a-descriptions-item label="空闲">{{ formatSize(serverData.memory?.free) }}</a-descriptions-item>
          </a-descriptions>
        </a-card>
      </a-col>

      <!-- JVM 信息卡片 -->
      <a-col :xs="24" :sm="12" :lg="8">
        <a-card title="JVM 使用率" :bordered="false" class="monitor-card">
          <div class="chart-container">
            <div class="circular-progress">
              <svg width="150" height="150" viewBox="0 0 150 150">
                <circle
                  cx="75"
                  cy="75"
                  r="60"
                  fill="none"
                  stroke="#f0f0f0"
                  stroke-width="12"
                />
                <circle
                  cx="75"
                  cy="75"
                  r="60"
                  fill="none"
                  stroke="#faad14"
                  stroke-width="12"
                  :stroke-dasharray="circumference"
                  :stroke-dashoffset="circumference - (serverData.jvm?.usage || 0) / 100 * circumference"
                  transform="rotate(-90 75 75)"
                  style="transition: stroke-dashoffset 0.5s ease"
                />
              </svg>
              <div class="progress-text">
                <div class="percentage">{{ serverData.jvm?.usage || 0 }}%</div>
                <div class="label">已使用</div>
              </div>
            </div>
          </div>
          <a-descriptions size="small" :column="1" class="info-descriptions">
            <a-descriptions-item label="总内存">{{ formatSize(serverData.jvm?.total) }}</a-descriptions-item>
            <a-descriptions-item label="已用">{{ formatSize(serverData.jvm?.used) }}</a-descriptions-item>
            <a-descriptions-item label="运行时长">{{ serverData.jvm?.runTime || 0 }} 小时</a-descriptions-item>
          </a-descriptions>
        </a-card>
      </a-col>
    </a-row>

    <!-- 磁盘信息 -->
    <a-row :gutter="[16, 16]" style="margin-top: 16px;">
      <a-col :span="24">
        <a-card title="磁盘使用情况" :bordered="false">
          <a-table
            :columns="diskColumns"
            :data-source="serverData.disks || []"
            :pagination="false"
            size="small"
            row-key="dirName"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'total' || column.key === 'used' || column.key === 'free'">
                {{ formatSize(record[column.key], 'GB') }}
              </template>
              <template v-else-if="column.key === 'usage'">
                <a-progress
                  :percent="record.usage"
                  :status="getProgressStatus(record.usage)"
                  :stroke-color="getProgressColor(record.usage)"
                />
              </template>
            </template>
          </a-table>
        </a-card>
      </a-col>
    </a-row>

    <!-- 系统信息 -->
    <a-row :gutter="[16, 16]" style="margin-top: 16px;">
      <a-col :span="24">
        <a-card title="系统信息" :bordered="false">
          <a-descriptions :column="{ xs: 1, sm: 2, lg: 3 }" bordered>
            <a-descriptions-item label="服务器名称">
              {{ serverData.system?.computerName || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="服务器IP">
              {{ serverData.system?.computerIp || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="操作系统">
              {{ serverData.system?.osDistribution || serverData.system?.osName || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="系统架构">
              {{ serverData.system?.osArch || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="内核版本">
              {{ serverData.system?.osVersion || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="用户名称">
              {{ serverData.system?.userName || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="项目路径" :span="{ xs: 1, sm: 2, lg: 3 }">
              {{ serverData.system?.userDir || '-' }}
            </a-descriptions-item>
          </a-descriptions>
        </a-card>
      </a-col>
    </a-row>

    <!-- JVM 详细信息 -->
    <a-row :gutter="[16, 16]" style="margin-top: 16px;">
      <a-col :span="24">
        <a-card title="JVM 详细信息" :bordered="false">
          <a-descriptions :column="{ xs: 1, sm: 2, lg: 3 }" bordered>
            <a-descriptions-item label="JVM名称">
              {{ serverData.jvm?.name || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="JDK版本">
              {{ serverData.jvm?.version || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="启动时间">
              {{ serverData.jvm?.startTime || '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="运行时长">
              {{ serverData.jvm?.runTime || 0 }} 小时
            </a-descriptions-item>
            <a-descriptions-item label="总内存">
              {{ formatSize(serverData.jvm?.total) }}
            </a-descriptions-item>
            <a-descriptions-item label="已用内存">
              {{ formatSize(serverData.jvm?.used) }}
            </a-descriptions-item>
          </a-descriptions>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { getServerMonitor } from '@/api/monitor'

const serverData = ref({})
const refreshTimer = ref(null)

// 圆的周长
const circumference = computed(() => 2 * Math.PI * 60)

// 磁盘表格列定义
const diskColumns = [
  {
    title: '盘符',
    dataIndex: 'dirName',
    key: 'dirName',
    width: 100
  },
  {
    title: '文件系统',
    dataIndex: 'sysTypeName',
    key: 'sysTypeName',
    width: 150
  },
  {
    title: '总空间',
    dataIndex: 'total',
    key: 'total',
    width: 120
  },
  {
    title: '已用空间',
    dataIndex: 'used',
    key: 'used',
    width: 120
  },
  {
    title: '剩余空间',
    dataIndex: 'free',
    key: 'free',
    width: 120
  },
  {
    title: '使用率',
    dataIndex: 'usage',
    key: 'usage',
    width: 200
  }
]

// 获取进度条状态
const getProgressStatus = (usage) => {
  if (usage >= 90) return 'exception'
  if (usage >= 70) return 'normal'
  return 'success'
}

// 获取进度条颜色
const getProgressColor = (usage) => {
  if (usage >= 90) return '#ff4d4f'
  if (usage >= 70) return '#faad14'
  return '#52c41a'
}

// 格式化大小
const formatSize = (size, unit = 'MB') => {
  if (!size || size === 0) return '0 ' + unit
  return `${size.toFixed(2)} ${unit}`
}

// 加载服务器数据
const loadServerData = async () => {
  try {
    const res = await getServerMonitor()
    if (res.code === 200 && res.data) {
      serverData.value = res.data
    } else {
      message.error('获取服务器信息失败')
    }
  } catch (error) {
    console.error('获取服务器信息失败:', error)
    message.error('获取服务器信息失败')
  }
}

onMounted(() => {
  loadServerData()
  // 每 10 秒刷新一次
  refreshTimer.value = setInterval(loadServerData, 10000)
})

onUnmounted(() => {
  if (refreshTimer.value) {
    clearInterval(refreshTimer.value)
  }
})
</script>

<style lang="less" scoped>
.server-monitor {
  .monitor-card {
    height: 100%;
    
    :deep(.ant-card-body) {
      padding: 16px;
    }
  }

  .chart-container {
    display: flex;
    justify-content: center;
    align-items: center;
    margin-bottom: 16px;
    min-height: 180px;
  }

  .circular-progress {
    position: relative;
    display: inline-block;

    .progress-text {
      position: absolute;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      text-align: center;

      .percentage {
        font-size: 28px;
        font-weight: 600;
        color: rgba(0, 0, 0, 0.85);
        line-height: 1;
      }

      .label {
        font-size: 12px;
        color: rgba(0, 0, 0, 0.45);
        margin-top: 4px;
      }
    }
  }

  .info-descriptions {
    :deep(.ant-descriptions-item-label) {
      font-weight: 500;
      color: rgba(0, 0, 0, 0.65);
    }

    :deep(.ant-descriptions-item-content) {
      color: rgba(0, 0, 0, 0.85);
    }
  }
}
</style>
