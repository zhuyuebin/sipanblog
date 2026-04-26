<template>
  <a-modal
    v-model:open="visible"
    title="选择文章标签"
    width="800px"
    @ok="handleConfirm"
    @cancel="handleCancel"
    :confirm-loading="confirmLoading"
  >
    <div class="tag-selector-modal">
      <!-- 搜索框 -->
      <div class="search-box">
        <a-input
          v-model:value="searchText"
          placeholder="搜索标签..."
          size="large"
          allow-clear
          @input="handleSearch"
        >
          <template #prefix>
            <search-outlined />
          </template>
        </a-input>
      </div>

      <!-- 已选标签 -->
      <div class="selected-tags" v-if="selectedTagIds.length > 0">
        <h4>已选标签：</h4>
        <div class="tags-container">
          <a-tag
            v-for="tagId in selectedTagIds"
            :key="tagId"
            color="blue"
            closable
            @close="removeTag(tagId)"
          >
            {{ getTagName(tagId) }}
          </a-tag>
        </div>
      </div>

      <!-- 标签列表 -->
      <div class="tag-list">
        <h4>可选标签：</h4>
                
        <!-- 加载状态 -->
        <a-spin v-if="loadingTags" tip="加载中..." />
                
        <!-- 空状态 -->
        <a-empty v-else-if="filteredTags.length === 0" description="暂无标签" />
                
        <!-- 标签网格 -->
        <div v-else class="tags-grid">
          <a-checkbox-group v-model:value="selectedTagIds">
            <div
              v-for="tag in filteredTags"
              :key="tag.id"
              class="tag-item"
              :class="{ 'tag-selected': selectedTagIds.includes(tag.id) }"
            >
              <a-checkbox :value="tag.id">
                <span class="tag-name">{{ tag.tagName }}</span>
                <span class="tag-desc" v-if="tag.description && selectedTagIds.includes(tag.id)">
                  - {{ tag.description }}
                </span>
              </a-checkbox>
            </div>
          </a-checkbox-group>
        </div>
      </div>

      <!-- 快速创建标签 -->
      <div class="quick-create" v-if="showQuickCreate">
        <a-divider />
        <h4>✨ 创建新标签：</h4>
        <a-button type="primary" @click="openCreateModal">
          添加标签
        </a-button>
      </div>
    </div>

    <!-- 创建标签弹窗 -->
    <a-modal
      v-model:open="createModalVisible"
      title="添加新标签"
      width="600px"
      @ok="handleCreateConfirm"
      :confirm-loading="creating"
    >
      <a-form ref="createFormRef" :model="createForm" :rules="createRules" :label-col="{ span: 4 }">
        <a-form-item label="标签名" name="tagName">
          <a-input 
            v-model:value="createForm.tagName" 
            placeholder="请输入标签名称（如：Java、Vue.js）"
            size="large"
          />
        </a-form-item>
        
        <a-form-item label="标签编码" name="tagCode">
          <a-input 
            v-model:value="createForm.tagCode" 
            placeholder="系统自动生成，也可手动修改"
            size="large"
            :disabled="autoGenerateCode"
          />
          <div style="margin-top: 8px;">
            <a-checkbox v-model:checked="autoGenerateCode">自动生成编码</a-checkbox>
          </div>
        </a-form-item>
        
        <a-form-item label="描述" name="description">
          <a-textarea 
            v-model:value="createForm.description" 
            placeholder="请输入标签描述（可选）"
            :rows="3"
            size="large"
          />
        </a-form-item>
        
        <a-form-item label="排序" name="sortOrder">
          <a-input-number 
            v-model:value="createForm.sortOrder" 
            :min="0" 
            style="width: 100%"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </a-modal>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { message } from 'ant-design-vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { getAllTags, createTag } from '@/api/blog'

const props = defineProps({
  modelValue: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['update:modelValue', 'ok'])

const visible = ref(false)
const confirmLoading = ref(false)
const loadingTags = ref(false)
const creating = ref(false)
const searchText = ref('')
const selectedTagIds = ref([])
const allTags = ref([])
const filteredTags = ref([])
const showQuickCreate = ref(true)

// 创建标签相关
const createModalVisible = ref(false)
const autoGenerateCode = ref(true)
const createFormRef = ref(null)
const createForm = reactive({
  tagName: '',
  tagCode: '',
  description: '',
  sortOrder: 0
})

const createRules = {
  tagName: [{ required: true, message: '请输入标签名称', trigger: 'blur' }],
  tagCode: [{ required: true, message: '请输入标签编码', trigger: 'blur' }]
}

// 初始化标签列表
const loadTags = async () => {
  try {
    loadingTags.value = true
    const res = await getAllTags()
    if (res.code === 200) {
      allTags.value = res.data || []
      filteredTags.value = allTags.value
    }
  } catch (error) {
    console.error('加载标签失败:', error)
    message.error('加载标签失败')
  } finally {
    loadingTags.value = false
  }
}

// 搜索过滤
const handleSearch = () => {
  if (!searchText.value.trim()) {
    filteredTags.value = allTags.value
  } else {
    filteredTags.value = allTags.value.filter(tag =>
      tag.tagName.toLowerCase().includes(searchText.value.toLowerCase()) ||
      tag.tagCode.toLowerCase().includes(searchText.value.toLowerCase())
    )
  }
}

// 获取标签名称
const getTagName = (tagId) => {
  const tag = allTags.value.find(t => t.id === tagId)
  return tag ? tag.tagName : tagId
}

// 移除标签
const removeTag = (tagId) => {
  selectedTagIds.value = selectedTagIds.value.filter(id => id !== tagId)
}

// 打开创建标签弹窗
const openCreateModal = () => {
  // 重置表单
  Object.assign(createForm, {
    tagName: '',
    tagCode: '',
    description: '',
    sortOrder: 0
  })
  autoGenerateCode.value = true
  createModalVisible.value = true
  
  // 等待弹窗打开后生成预览编码
  setTimeout(() => {
    if (autoGenerateCode.value) {
      generatePreviewCode()
    }
  }, 100)
}

// 生成预览编码（tag_name + 8 位无序数字）
const generatePreviewCode = () => {
  if (!createForm.tagName.trim()) {
    createForm.tagCode = ''
    return
  }
  
  // 移除特殊字符，保留字母、数字、中文、下划线
  const cleanName = createForm.tagName.replace(/[^a-zA-Z0-9\u4e00-\u9fa5_]/g, '')
  
  // 生成 8 位随机数字
  const randomNums = Math.floor(Math.random() * 100000000)
    .toString().padStart(8, '0')
  
  createForm.tagCode = `${cleanName}${randomNums}`
}

// 监听标签名输入，自动生成编码
watch(() => createForm.tagName, () => {
  if (autoGenerateCode.value) {
    generatePreviewCode()
  }
})

// 确认创建标签
const handleCreateConfirm = async () => {
  try {
    await createFormRef.value.validate()
    creating.value = true
    
    const res = await createTag({
      tagName: createForm.tagName.trim(),
      tagCode: createForm.tagCode.trim(),
      description: createForm.description.trim(),
      sortOrder: createForm.sortOrder || 0
    })
    
    if (res.code === 200) {
      const newTag = res.data
      allTags.value.push(newTag)
      filteredTags.value = allTags.value
      
      // 自动选中新创建的标签
      selectedTagIds.value.push(newTag.id)
      
      message.success('标签创建成功')
      createModalVisible.value = false
    }
  } catch (error) {
    console.error('创建标签失败:', error)
  } finally {
    creating.value = false
  }
}

// 快速创建标签（已废弃，使用弹窗方式）
const handleQuickCreate = async () => {
  openCreateModal()
}

// 确认选择
const handleConfirm = async () => {
  try {
    confirmLoading.value = true
    emit('update:modelValue', selectedTagIds.value)
    emit('ok', selectedTagIds.value)
    visible.value = false
    message.success('标签选择成功')
  } catch (error) {
    console.error('确认选择失败:', error)
  } finally {
    confirmLoading.value = false
  }
}

// 取消选择
const handleCancel = () => {
  visible.value = false
}

// 打开弹窗
const openModal = () => {
  selectedTagIds.value = [...props.modelValue]
  visible.value = true
  loadTags()
}

// 监听弹窗显示状态
watch(visible, (newVal) => {
  if (newVal) {
    loadTags()
  }
})

defineExpose({
  openModal
})
</script>

<style lang="less" scoped>
.tag-selector-modal {
  .search-box {
    margin-bottom: 24px;
  }

  .selected-tags {
    margin-bottom: 24px;
    padding: 16px;
    background: #f5f5f5;
    border-radius: 8px;

    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      color: #666;
    }

    .tags-container {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
  }

  .tag-list {
    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      color: #666;
    }

    .tags-grid {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      max-height: 400px;
      overflow-y: auto;
      overflow-x: hidden;
      padding: 4px 8px 16px 8px;

      .tag-item {
        border: 2px solid #e8e8e8;
        border-radius: 6px;
        padding: 8px 14px;
        transition: all 0.25s ease;
        background: #fff;
        cursor: pointer;
        flex-shrink: 0;

        &:hover {
          border-color: #667eea;
          box-shadow: 0 2px 8px rgba(102, 126, 234, 0.15);
        }

        &.tag-selected {
          border-color: #667eea;
          background: linear-gradient(135deg, #f5f7ff 0%, #ffffff 100%);
          box-shadow: 0 2px 8px rgba(102, 126, 234, 0.2);
        }

        :deep(.ant-checkbox-wrapper) {
          display: flex;
          align-items: center;
          white-space: nowrap;
          
          .ant-checkbox {
            margin-right: 0;
          }

          .ant-checkbox + span {
            display: inline-flex;
            align-items: center;
            gap: 4px;
          }
        }

        .tag-name {
          font-weight: 600;
          color: #333;
          font-size: 14px;
          line-height: 1.4;
        }

        .tag-desc {
          font-size: 12px;
          color: #888;
          line-height: 1.4;
        }
      }
    }
  }

  .quick-create {
    margin-top: 24px;
    padding-top: 16px;

    h4 {
      margin: 0 0 12px 0;
      font-size: 14px;
      color: #666;
    }

    .create-form {
      display: flex;
      align-items: center;
    }
  }
}
</style>
