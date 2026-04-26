<template>
  <div class="realname-list">
    <a-card :bordered="false">
      <!-- 搜索栏 -->
      <a-form layout="inline" class="mb-4">
        <a-form-item label="姓名">
          <a-input 
            v-model:value="searchForm.realname" 
            placeholder="请输入姓名" 
            style="width: 150px" 
          />
        </a-form-item>
        <a-form-item label="身份证号">
          <a-input 
            v-model:value="searchForm.idCard" 
            placeholder="请输入身份证号" 
            style="width: 200px" 
          />
        </a-form-item>
        <a-form-item label="手机号">
          <a-input 
            v-model:value="searchForm.phone" 
            placeholder="请输入手机号" 
            style="width: 150px" 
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
        <a-button type="link" @click="showInfoTip" style="margin-left: 8px;">
          <info-circle-outlined /> 查看说明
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
        <!-- 添加空数据时的提示 -->
        <template #emptyText v-if="!loading && dataSource.length === 0">
          <div style="text-align: center; padding: 20px;">
            <a-empty description="暂无实名认证数据" />
            <div v-if="searchForm.realname || searchForm.idCard || searchForm.phone" style="margin-top: 16px;">
              <a-button type="link" @click="handleReset">清除搜索条件</a-button>
            </div>
          </div>
        </template>
        
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'certificationStatus'">
            <a-badge 
              :status="record.certificationStatus === 1 ? 'success' : record.certificationStatus === 0 ? 'processing' : 'error'"
              :text="record.certificationStatusText || getStatusText(record.certificationStatus)"
            />
          </template>
          
          <template v-if="column.key === 'idCard' || column.key === 'phone'">
            <span>{{ record[column.key] }}</span>
            <a 
              @click="() => handleViewFullInfo(record, column.key)" 
              style="margin-left: 8px; font-size: 12px;"
            >
              <eye-outlined /> 查看完整
            </a>
          </template>
          
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleViewDetail(record)">查看详情</a>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 详情对话框 -->
    <a-modal
      v-model:open="detailModalVisible"
      title="实名认证详细信息"
      width="600px"
      :footer="null"
    >
      <a-descriptions bordered :column="1">
        <a-descriptions-item label="姓名">{{ currentRecord.realName }}</a-descriptions-item>
        <a-descriptions-item label="身份证号">{{ currentRecord.idCard }}</a-descriptions-item>
        <a-descriptions-item label="手机号">{{ currentRecord.phone }}</a-descriptions-item>
        <a-descriptions-item label="提交时间">{{ currentRecord.createTime }}</a-descriptions-item>
        <a-descriptions-item label="审核时间" v-if="currentRecord.certificationTime">
          {{ currentRecord.certificationTime }}
        </a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-badge 
            :status="currentRecord.certificationStatus === 1 ? 'success' : currentRecord.certificationStatus === 0 ? 'warning' : 'default'"
            :text="currentRecord.certificationStatus === 1 ? '已通过' : currentRecord.certificationStatus === 0 ? '待审核' : '已拒绝'"
          />
        </a-descriptions-item>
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

    <!-- 显示完整信息对话框 -->
    <a-modal
      v-model:open="showFullInfoModalVisible"
      title="完整信息"
      width="500px"
      :footer="null"
    >
      <a-descriptions bordered :column="1">
        <a-descriptions-item label="姓名">{{ fullInfo.realName }}</a-descriptions-item>
        <a-descriptions-item label="身份证号">{{ fullInfo.idCard }}</a-descriptions-item>
        <a-descriptions-item label="手机号">{{ fullInfo.phone }}</a-descriptions-item>
      </a-descriptions>
      <template #footer>
        <a-button @click="showFullInfoModalVisible = false">关闭</a-button>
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
        message="已登录用户可访问 - 查看所有已通过的实名认证信息（敏感信息默认脱敏显示）" 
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
import { getAllRealnameList, getFullRealnameInfo } from '@/api/system'

const loading = ref(false)
const viewFullLoading = ref(false)
const detailModalVisible = ref(false)
const viewFullModalVisible = ref(false)
const showFullInfoModalVisible = ref(false)
const infoTipModalVisible = ref(false)

const searchForm = reactive({
  realname: '',
  idCard: '',
  phone: ''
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

const fullInfo = reactive({
  idCard: '',
  phone: '',
  realName: ''
})

const columns = [
  { title: '姓名', dataIndex: 'realName', key: 'realName', width: 120 },
  { title: '身份证号', dataIndex: 'idCard', key: 'idCard', width: 220 },
  { title: '手机号', dataIndex: 'phone', key: 'phone', width: 150 },
  { title: '状态', dataIndex: 'certificationStatus', key: 'certificationStatus', width: 120 },
  { title: '提交时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '审核时间', dataIndex: 'certificationTime', key: 'certificationTime', width: 180 },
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

// 当前要查看完整信息的字段
const currentViewFullField = ref(null)

// 密码验证表单
const viewFullFormRef = ref()
const viewFullForm = reactive({
  password: ''
})

const viewFullRules = {
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ]
}

// 获取状态文本
const getStatusText = (status) => {
  const statusMap = {
    0: '待审核',
    1: '已通过',
    2: '已拒绝'
  }
  return statusMap[status] || '未知'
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
    if (searchForm.phone) params.phone = searchForm.phone
    
    console.log('请求参数:', params)
    const response = await getAllRealnameList(params)
    console.log('响应数据:', response)
    
    dataSource.value = response.data.records || []
    pagination.total = response.data.total || 0
    
    console.log('数据加载成功:', dataSource.value.length, '条记录')
  } catch (error) {
    console.error('加载数据失败:', error)
    console.error('错误详情:', error.response?.data)
    message.error('加载数据失败：' + (error.response?.data?.message || error.message))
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
  searchForm.phone = ''
  handleSearch()
}

// 查看详情
const handleViewDetail = (record) => {
  Object.assign(currentRecord, { ...record })
  detailModalVisible.value = true
}

// 查看完整信息 - 弹出密码验证对话框
const handleViewFullInfo = (record, field) => {
  currentViewFullField.value = field
  Object.assign(currentRecord, { ...record })
  // 重置表单
  viewFullForm.password = ''
  if (viewFullFormRef.value) {
    viewFullFormRef.value.clearValidate()
  }
  viewFullModalVisible.value = true
}

// 提交密码验证并查看完整信息
const handleViewFullSubmit = async () => {
  try {
    await viewFullFormRef.value?.validate()
    viewFullLoading.value = true
    
    const response = await getFullRealnameInfo(currentRecord.id, {
      password: viewFullForm.password
    })
    
    Object.assign(fullInfo, {
      idCard: response.data.idCard,
      phone: response.data.phone,
      realName: response.data.realName || currentRecord.realName
    })
    
    viewFullLoading.value = false
    viewFullModalVisible.value = false
    message.success('验证成功')
    
    // 显示完整信息对话框
    setTimeout(() => {
      showFullInfoModalVisible.value = true
    }, 200)
  } catch (error) {
    viewFullLoading.value = false
    console.error('密码验证失败:', error)
    if (error.response?.data?.message) {
      message.error(error.response.data.message)
    } else {
      message.error('密码验证失败')
    }
  }
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadData()
}

// 显示信息提示
const showInfoTip = () => {
  infoTipModalVisible.value = true
}

onMounted(() => {
  console.log('组件已挂载')
  console.log('当前用户信息:', JSON.parse(localStorage.getItem('userInfo') || '{}'))
  console.log('当前 Token:', localStorage.getItem('token') ? '存在' : '不存在')
  loadData()
})
</script>

<style lang="less" scoped>
.realname-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
