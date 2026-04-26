<template>
  <div class="tag-list">
    <a-card :bordered="false">
      <!-- 操作按钮 -->
      <div class="mb-4">
        <a-button type="primary" @click="handleAdd">
          <plus-outlined />
          新增标签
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
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'action'">
            <a-space>
              <a @click="handleEdit(record)">编辑</a>
              <a-divider type="vertical" />
              <a-popconfirm title="确定删除该标签吗？" @confirm="handleDelete(record.id)">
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
      width="600px"
      @ok="handleSubmit"
      :confirm-loading="submitLoading"
    >
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 4 }">
        <a-form-item label="标签名" name="name">
          <a-input v-model:value="form.name" placeholder="请输入标签名" />
        </a-form-item>
        
        <a-form-item label="标签编码" name="code">
          <a-input v-model:value="form.code" placeholder="请输入标签编码" :disabled="isEdit" />
        </a-form-item>
        
        <a-form-item label="描述" name="description">
          <a-textarea v-model:value="form.description" placeholder="请输入描述" :rows="3" />
        </a-form-item>
        
        <a-form-item label="排序" name="sort">
          <a-input-number v-model:value="form.sort" :min="0" style="width: 100%" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import { getTagList, createTag, updateTag, deleteTag } from '@/api/blog'

const loading = ref(false)
const submitLoading = ref(false)
const modalVisible = ref(false)
const isEdit = ref(false)
const modalTitle = ref('')

const form = reactive({
  id: null,
  name: '',
  code: '',
  description: '',
  sort: 0
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80 },
  { title: '标签名', dataIndex: 'tagName', key: 'tagName', width: 200 },
  { title: '标签编码', dataIndex: 'tagCode', key: 'tagCode', width: 200 },
  { title: '描述', dataIndex: 'description', key: 'description', width: 300 },
  { title: '排序', dataIndex: 'sortOrder', key: 'sortOrder', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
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
  name: [{ required: true, message: '请输入标签名', trigger: 'blur' }],
  code: [{ required: true, message: '请输入标签编码', trigger: 'blur' }]
}

const formRef = ref()

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    console.log('开始加载标签列表数据...')
    const res = await getTagList({
      pageNum: pagination.current,
      pageSize: pagination.pageSize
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

const handleRefresh = () => {
  loadData()
  message.success('刷新成功')
}

const handleAdd = () => {
  isEdit.value = false
  modalTitle.value = '新增标签'
  Object.assign(form, { id: null, name: '', code: '', description: '', sort: 0 })
  modalVisible.value = true
}

const handleEdit = (record) => {
  isEdit.value = true
  modalTitle.value = '编辑标签'
  Object.assign(form, { 
    id: record.id,
    name: record.tagName,
    code: record.tagCode,
    description: record.description,
    sort: record.sortOrder
  })
  modalVisible.value = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    
    const data = {
      tagName: form.name,
      tagCode: form.code,
      description: form.description,
      sortOrder: form.sort
    }
    
    if (isEdit.value) {
      await updateTag(form.id, data)
      message.success('更新成功')
    } else {
      await createTag(data)
      message.success('创建成功')
    }
    
    modalVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
    message.error(isEdit.value ? '更新失败' : '创建失败')
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (id) => {
  try {
    await deleteTag(id)
    message.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
    message.error('删除失败')
  }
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
.tag-list {
  .mb-4 {
    margin-bottom: 16px;
  }
}
</style>
