<template>
  <div class="sensitive-word-list">
    <a-card :bordered="false">
      <!-- 搜索表单 -->
      <a-form layout="inline" :model="searchForm" class="mb-4">
        <a-form-item label="敏感词">
          <a-input v-model:value="searchForm.word" placeholder="请输入敏感词" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item label="分类">
          <a-select v-model:value="searchForm.category" placeholder="请选择分类" allow-clear style="width: 150px">
            <a-select-option value="general">通用</a-select-option>
            <a-select-option value="ad">广告</a-select-option>
            <a-select-option value="spam">灌水</a-select-option>
            <a-select-option value="illegal">违规</a-select-option>
            <a-select-option value="abuse">人身攻击</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="searchForm.status" placeholder="请选择状态" allow-clear style="width: 120px">
            <a-select-option :value="1">启用</a-select-option>
            <a-select-option :value="0">禁用</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">
            <search-outlined />
            搜索
          </a-button>
          <a-button style="margin-left: 8px" @click="handleReset">
            <reload-outlined />
            重置
          </a-button>
        </a-form-item>
      </a-form>

      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="handleAdd">
          <plus-outlined />
          新增敏感词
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
        :pagination="pagination"
        @change="handleTableChange"
        row-key="id"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'category'">
            <a-tag :color="getCategoryColor(record.category)">
              {{ getCategoryText(record.category) }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'riskLevel'">
            <a-tag :color="getRiskLevelColor(record.riskLevel)">
              {{ getRiskLevelText(record.riskLevel) }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'status'">
            <a-badge :status="record.status === 1 ? 'success' : 'default'" 
                     :text="record.status === 1 ? '启用' : '禁用'" />
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a @click="handleEdit(record)">编辑</a>
              <a-divider type="vertical" />
              <a-popconfirm title="确定删除该敏感词吗？" @confirm="handleDelete(record.id)">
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
      width="700px"
      @ok="handleSubmit"
      :confirm-loading="submitLoading"
    >
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 6 }">
        <a-form-item label="敏感词内容" name="word">
          <a-input v-model:value="form.word" placeholder="请输入敏感词内容" :maxlength="100" />
        </a-form-item>
        
        <a-form-item label="分类" name="category">
          <a-select v-model:value="form.category" placeholder="请选择分类">
            <a-select-option value="general">通用</a-select-option>
            <a-select-option value="ad">广告</a-select-option>
            <a-select-option value="spam">灌水</a-select-option>
            <a-select-option value="illegal">违规</a-select-option>
            <a-select-option value="abuse">人身攻击</a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="风险等级" name="riskLevel">
          <a-select v-model:value="form.riskLevel" placeholder="请选择风险等级">
            <a-select-option :value="1">低</a-select-option>
            <a-select-option :value="2">中</a-select-option>
            <a-select-option :value="3">高</a-select-option>
            <a-select-option :value="4">严重</a-select-option>
          </a-select>
        </a-form-item>
        
        <a-form-item label="权重分值" name="weight">
          <a-input-number v-model:value="form.weight" :min="1" :max="100" style="width: 100%" 
                          placeholder="检测到该词增加的风险分" />
        </a-form-item>
        
        <a-form-item label="状态" name="status">
          <a-radio-group v-model:value="form.status">
            <a-radio :value="1">启用</a-radio>
            <a-radio :value="0">禁用</a-radio>
          </a-radio-group>
        </a-form-item>
        
        <a-form-item label="描述" name="description">
          <a-textarea v-model:value="form.description" placeholder="请输入描述/说明" :rows="3" :maxlength="255" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons-vue'
import { getSensitiveWordList, addSensitiveWord, updateSensitiveWord, deleteSensitiveWord } from '@/api/sensitiveWord'

const loading = ref(false)
const submitLoading = ref(false)
const modalVisible = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')

const searchForm = reactive({
  word: '',
  category: '',
  status: null
})

const form = reactive({
  id: null,
  word: '',
  category: 'general',
  riskLevel: 2,
  weight: 20,
  status: 1,
  description: ''
})

const columns = [
  { title: '敏感词', dataIndex: 'word', key: 'word', width: 150 },
  { title: '分类', key: 'category', width: 120 },
  { title: '风险等级', key: 'riskLevel', width: 100 },
  { title: '权重', dataIndex: 'weight', key: 'weight', width: 80 },
  { title: '描述', dataIndex: 'description', key: 'description', width: 250, ellipsis: true },
  { title: '状态', key: 'status', width: 80 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 180 },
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

const rules = {
  word: [{ required: true, message: '请输入敏感词内容', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  riskLevel: [{ required: true, message: '请选择风险等级', trigger: 'change' }],
  weight: [{ required: true, message: '请输入权重分值', trigger: 'blur' }]
}

const formRef = ref()

// 获取分类颜色
const getCategoryColor = (category) => {
  const colorMap = {
    general: 'blue',
    ad: 'orange',
    spam: 'purple',
    illegal: 'red',
    abuse: 'volcano'
  }
  return colorMap[category] || 'default'
}

// 获取分类文本
const getCategoryText = (category) => {
  const textMap = {
    general: '通用',
    ad: '广告',
    spam: '灌水',
    illegal: '违规',
    abuse: '人身攻击'
  }
  return textMap[category] || category
}

// 获取风险等级颜色
const getRiskLevelColor = (level) => {
  const colorMap = {
    1: 'green',
    2: 'blue',
    3: 'orange',
    4: 'red'
  }
  return colorMap[level] || 'default'
}

// 获取风险等级文本
const getRiskLevelText = (level) => {
  const textMap = {
    1: '低',
    2: '中',
    3: '高',
    4: '严重'
  }
  return textMap[level] || level
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await getSensitiveWordList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize,
      word: searchForm.word || undefined,
      category: searchForm.category || undefined,
      status: searchForm.status !== null && searchForm.status !== '' ? searchForm.status : undefined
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

// 搜索
const handleSearch = () => {
  pagination.current = 1
  loadData()
}

// 重置
const handleReset = () => {
  searchForm.word = ''
  searchForm.category = ''
  searchForm.status = null
  pagination.current = 1
  loadData()
}

// 刷新
const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  modalTitle.value = '新增敏感词'
  Object.assign(form, {
    id: null,
    word: '',
    category: 'general',
    riskLevel: 2,
    weight: 20,
    status: 1,
    description: ''
  })
  modalVisible.value = true
}

// 编辑
const handleEdit = (record) => {
  isEdit.value = true
  modalTitle.value = '编辑敏感词'
  Object.assign(form, { ...record })
  modalVisible.value = true
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    
    const data = {
      word: form.word,
      category: form.category,
      riskLevel: form.riskLevel,
      weight: form.weight,
      status: form.status,
      description: form.description
    }
    
    if (isEdit.value) {
      data.id = form.id
      await updateSensitiveWord(data)
      message.success('更新成功')
    } else {
      await addSensitiveWord(data)
      message.success('创建成功')
    }
    
    modalVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
    if (error.response?.data?.message) {
      message.error(error.response.data.message)
    } else {
      message.error(isEdit.value ? '更新失败' : '创建失败')
    }
  } finally {
    submitLoading.value = false
  }
}

// 删除
const handleDelete = async (id) => {
  try {
    await deleteSensitiveWord(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error(error.response?.data?.message || '删除失败')
  }
}

// 表格变化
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
.sensitive-word-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
