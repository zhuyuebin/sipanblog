<template>
  <div class="editor-container">
    <!-- 顶部导航栏 -->
    <header class="editor-header">
      <div class="header-left">
        <a-button type="link" @click="goBack">
          <left-outlined /> 返回
        </a-button>
        <h2 class="page-title">{{ isEdit ? '编辑文章' : '创作新文章' }}</h2>
      </div>
      <div class="header-actions">
        <a-radio-group v-model:value="editorMode" size="large">
          <a-radio-button value="markdown">
            <code-outlined /> Markdown
          </a-radio-button>
          <a-radio-button value="rich">
            <font-colors-outlined /> 富文本
          </a-radio-button>
        </a-radio-group>
        <a-button type="default" size="large" @click="toggleImagePanel">
          <picture-outlined /> {{ showImagePanel ? '隐藏' : '我的资源' }}
        </a-button>
        <a-button type="primary" size="large" :loading="saving" @click="handleSave">
          {{ saving ? '保存中...' : '💾 保存发布' }}
        </a-button>
      </div>
    </header>

    <!-- 编辑区 -->
    <div class="editor-wrapper">
      <div class="editor-main">
        <!-- 标题输入 -->
        <a-input
          v-model:value="formState.title"
          class="title-input"
          placeholder="请输入文章标题..."
          size="large"
        />

        <!-- 标签选择 -->
        <div class="tag-selector">
          <div style="display: flex; gap: 12px; align-items: center; margin-bottom: 16px">
            <a-input
              v-model:value="tagDisplayText"
              placeholder="请选择或创建标签"
              size="large"
              readonly
              @click="openTagSelector"
              style="cursor: pointer; flex: 1;"
            >
              <template #prefix>
                <tag-outlined />
              </template>
              <template #suffix>
                <a-button type="link" @click.stop="openTagSelector">
                  选择标签
                </a-button>
              </template>
            </a-input>
          </div>
          
          <!-- 已选标签展示 -->
          <div class="selected-tags-display" v-if="formState.tags.length > 0">
            <a-tag
              v-for="tagId in formState.tags"
              :key="tagId"
              color="blue"
              closable
              @close="removeTag(tagId)"
            >
              {{ getTagNameById(tagId) }}
            </a-tag>
          </div>
        </div>

        <!-- 编辑器切换 -->
        <div v-if="editorMode === 'markdown'" class="markdown-editor-wrapper">
          <!-- 🔥 文件上传工具栏 -->
          <div class="upload-toolbar">
            <a-button type="primary" @click="triggerImageUpload">
              <picture-outlined /> 上传图片
            </a-button>
            <a-button @click="triggerAttachmentUpload">
              <file-outlined /> 上传附件
            </a-button>
            <a-button type="link" @click="toggleImagePanel">
              {{ showImagePanel ? '隐藏' : '显示' }}我的资源
            </a-button>
          </div>
          
          <!-- 隐藏的文件上传 input -->
          <input 
            ref="imageInputRef" 
            type="file" 
            accept="image/jpeg,image/jpg,image/png,image/gif,image/webp"
            style="display: none"
            @change="handleImageUpload"
          />
          <input 
            ref="attachmentInputRef" 
            type="file" 
            accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,.md,.zip,.rar,.7z"
            style="display: none"
            @change="handleAttachmentUpload"
          />
          
          <div ref="vditorContainer" class="vditor-container"></div>
        </div>

        <div v-else class="rich-editor-wrapper">
          <div ref="richEditorContainer" class="rich-editor-container"></div>
        </div>
      </div>

      <!-- 右侧预览区（仅 Markdown 模式） -->
      <div v-if="editorMode === 'markdown'" class="preview-panel">
        <div class="preview-header">
          <h3>📖 实时预览</h3>
        </div>
        <div ref="previewContainer" class="preview-content"></div>
      </div>

      <!-- 文件资源面板 -->
      <div v-if="showImagePanel" class="image-panel">
        <div class="panel-header">
          <h3>📁 我的资源</h3>
          <div style="display: flex; gap: 8px; align-items: center;">
            <a-radio-group v-model:value="activeTab" size="small" button-style="solid">
              <a-radio-button value="images">图片</a-radio-button>
              <a-radio-button value="files">附件</a-radio-button>
            </a-radio-group>
            <a-button type="link" size="small" @click="loadMyResources" :loading="loadingImages">
              🔄 刷新
            </a-button>
          </div>
        </div>
        
        <div class="panel-content">
          <a-empty v-if="!loadingImages && filteredFiles.length === 0" :description="activeTab === 'images' ? '暂无上传的图片' : '暂无上传的附件'" />
          
          <div v-else class="image-grid">
            <div 
              v-for="file in filteredFiles" 
              :key="file.id" 
              class="image-card"
            >
              <!-- 图片预览 -->
              <div v-if="isImage(file)" class="image-wrapper" @click="insertImageToEditor(file.fileUrl, file.fileName)">
                <img 
                  :src="file.fileUrl" 
                  :alt="file.fileName" 
                  title="点击插入到编辑器"
                />
              </div>
              <!-- 非图片文件显示图标 -->
              <div v-else class="file-icon-wrapper" @click="insertFileToEditor(file.fileUrl, file.fileName)">
                <file-outlined style="font-size: 40px; color: #667eea;" />
                <div>{{ getFileExtension(file.fileName) }}</div>
              </div>
              <div class="image-info">
                <div class="image-name" :title="file.fileName">{{ file.fileName }}</div>
                <div class="image-meta">
                  <span>{{ formatFileSize(file.fileSize) }}</span>
                  <span>{{ formatDate(file.createTime) }}</span>
                </div>
                <div class="image-actions">
                  <a-button 
                    type="link" 
                    size="small" 
                    @click="copyImageUrl(file.fileUrl)"
                    title="复制链接"
                  >
                    <copy-outlined />
                  </a-button>
                  <a-button 
                    type="link" 
                    size="small" 
                    danger
                    @click="handleDeleteImage(file.id, file.fileName)"
                    title="删除"
                  >
                    <delete-outlined />
                  </a-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 保存提示 -->
    <a-message v-if="lastSavedTime" duration="3">
      上次保存时间：{{ lastSavedTime }}
    </a-message>

    <!-- 标签选择弹窗 -->
    <TagSelectorModal
      ref="tagSelectorModalRef"
      v-model="formState.tags"
      @ok="handleTagSelected"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import { LeftOutlined, CodeOutlined, FontColorsOutlined, TagOutlined, PictureOutlined, DeleteOutlined, CopyOutlined, FileOutlined, UploadOutlined } from '@ant-design/icons-vue'
import { createBlogPost, updateBlogPost, getBlogPost, getAllTags, createTag, uploadPostImage } from '@/api/blog'
import { getMyPostImages, getMyFiles, deleteImageResource, uploadPostFile } from '@/api/resource'
import TagSelectorModal from '@/components/TagSelectorModal.vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import markdownIt from 'markdown-it'

const router = useRouter()
const route = useRoute()
const isEdit = ref(false)
const editorMode = ref('markdown')
const saving = ref(false)
const lastSavedTime = ref('')

const formState = reactive({
  title: '',
  content: '',
  summary: '',
  tags: [], // 存储标签 ID 列表
})

const tagDisplayText = computed(() => {
  if (formState.tags.length === 0) return ''
  return `已选择 ${formState.tags.length} 个标签`
})

const vditorContainer = ref(null)
const richEditorContainer = ref(null)
const previewContainer = ref(null)
let vditor = null
let md = null

// 标签相关
const allTags = ref([])
const tagOptions = ref([])
const loadingTags = ref(false)
const tagSelectorModalRef = ref(null)

// 图片资源相关
const showImagePanel = ref(false)
const myImages = ref([])
const myFiles = ref([])  // 所有文件资源（包括图片和附件）
const loadingImages = ref(false)
const activeTab = ref('images')  // 'images' 或 'files'
const imageInputRef = ref(null)  // 图片上传 input 引用
const attachmentInputRef = ref(null)  // 附件上传 input 引用

// 过滤后的文件列表（根据activeTab）
const filteredFiles = computed(() => {
  if (activeTab.value === 'images') {
    return myFiles.value.filter(file => isImage(file))
  } else {
    return myFiles.value.filter(file => !isImage(file))
  }
})

// 打开标签选择器
const openTagSelector = () => {
  tagSelectorModalRef.value?.openModal()
}

// 切换图片面板
const toggleImagePanel = async () => {
  showImagePanel.value = !showImagePanel.value
  if (showImagePanel.value) {
    await loadMyResources()
  }
}

// 🔥 触发图片上传
const triggerImageUpload = () => {
  imageInputRef.value?.click()
}

// 🔥 触发附件上传
const triggerAttachmentUpload = () => {
  attachmentInputRef.value?.click()
}

// 🔥 处理图片上传
const handleImageUpload = async (event) => {
  const file = event.target.files[0]
  if (!file) return
  
  console.log('📤 [Image Upload] 开始上传图片:', file.name)
  console.log('📤 [Image Upload] 文件大小:', file.size, 'bytes')
  console.log('📤 [Image Upload] 文件类型:', file.type)
  
  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    message.error('请选择图片文件')
    event.target.value = ''
    return
  }
  
  // 验证文件大小（5MB）
  if (file.size > 5 * 1024 * 1024) {
    message.error('图片大小不能超过 5MB')
    event.target.value = ''
    return
  }
  
  try {
    const response = await uploadPostImage(file)
    
    if (response.code === 200) {
      message.success('✅ 图片上传成功')
      // 自动插入到编辑器
      const imageUrl = response.data.url
      const imageMarkdown = `\n![${file.name}](${imageUrl})\n`
      if (vditor) {
        vditor.insertValue(imageMarkdown)
      }
      // 重新加载资源列表
      await loadMyResources()
    } else {
      message.error(response.message || '上传失败')
    }
  } catch (error) {
    console.error('❌ [Image Upload] 上传失败:', error)
    message.error(error.response?.data?.message || '上传失败，请重试')
  } finally {
    event.target.value = ''
  }
}

// 🔥 处理附件上传
const handleAttachmentUpload = async (event) => {
  const file = event.target.files[0]
  if (!file) {
    console.error('❌ [Attachment Upload] 未选择文件')
    return
  }
  
  console.log('📤 [Attachment Upload] 开始上传附件:', file.name)
  console.log('📤 [Attachment Upload] 文件大小:', file.size, 'bytes')
  console.log('📤 [Attachment Upload] 文件类型:', file.type)
  console.log('📤 [Attachment Upload] File 对象:', file)
  
  // 验证文件是否为空
  if (file.size === 0) {
    message.error('文件内容为空，请选择有效的文件')
    event.target.value = ''
    return
  }
  
  // 验证文件大小（5MB）
  if (file.size > 5 * 1024 * 1024) {
    message.error('附件大小不能超过 5MB')
    event.target.value = ''
    return
  }
  
  try {
    console.log('🚀 [Attachment Upload] 调用 API 上传...')
    const response = await uploadPostFile(file)
    console.log('✅ [Attachment Upload] API 响应:', response)
    
    if (response.code === 200) {
      message.success('✅ 附件上传成功')
      // 自动插入链接到编辑器
      const fileUrl = response.data.url
      const fileMarkdown = `\n[${file.name}](${fileUrl})\n`
      if (vditor) {
        vditor.insertValue(fileMarkdown)
      }
      // 重新加载资源列表
      await loadMyResources()
    } else {
      message.error(response.message || '上传失败')
    }
  } catch (error) {
    console.error('❌ [Attachment Upload] 上传失败:', error)
    message.error(error.response?.data?.message || '上传失败，请重试')
  } finally {
    event.target.value = ''
  }
}

// 加载我的所有文件资源
const loadMyResources = async () => {
  try {
    loadingImages.value = true
    const res = await getMyFiles()
    if (res.code === 200) {
      myFiles.value = res.data || []
      console.log('📸 加载文件资源:', myFiles.value.length, '个')
    }
  } catch (error) {
    console.error('加载文件资源失败:', error)
    message.error('加载文件资源失败')
  } finally {
    loadingImages.value = false
  }
}

// 插入图片到编辑器
const insertImageToEditor = (imageUrl, imageName) => {
  if (!vditor) {
    message.warning('请先切换到 Markdown 编辑器模式')
    return
  }
  
  const imageMarkdown = `\n![${imageName}](${imageUrl})\n`
  vditor.insertValue(imageMarkdown)
  message.success('✅ 图片已插入')
}

// 插入文件链接到编辑器
const insertFileToEditor = (fileUrl, fileName) => {
  if (!vditor) {
    message.warning('请先切换到 Markdown 编辑器模式')
    return
  }
  
  const fileMarkdown = `\n[${fileName}](${fileUrl})\n`
  vditor.insertValue(fileMarkdown)
  message.success('✅ 文件链接已插入')
}

// 判断是否为图片文件
const isImage = (file) => {
  if (!file || !file.fileType) return false
  return file.fileType.startsWith('image/')
}

// 获取文件扩展名
const getFileExtension = (fileName) => {
  if (!fileName) return ''
  const parts = fileName.split('.')
  return parts.length > 1 ? parts[parts.length - 1].toUpperCase() : 'FILE'
}

// 复制图片链接
const copyImageUrl = (imageUrl) => {
  navigator.clipboard.writeText(imageUrl).then(() => {
    message.success('✅ 图片链接已复制到剪贴板')
  }).catch(() => {
    message.error('复制失败，请手动复制')
  })
}

// 删除图片资源
const handleDeleteImage = (imageId, imageName) => {
  Modal.confirm({
    title: '确认删除',
    content: `确定要删除 "${imageName}" 吗？此操作不可恢复！`,
    okText: '删除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      try {
        const res = await deleteImageResource(imageId)
        if (res.code === 200) {
          message.success('删除成功')
          // 重新加载列表
          await loadMyResources()
        }
      } catch (error) {
        console.error('删除文件失败:', error)
        message.error(error.response?.data?.message || '删除失败')
      }
    },
  })
}

// 处理标签选择确认
const handleTagSelected = (tagIds) => {
  formState.tags = tagIds
}

// 移除标签
const removeTag = (tagId) => {
  formState.tags = formState.tags.filter(id => id !== tagId)
}

// 根据 ID 获取标签名
const getTagNameById = (tagId) => {
  if (!tagId) return ''
  const tag = allTags.value.find(t => t.id === tagId)
  return tag ? tag.tagName : String(tagId)
}

// 加载标签列表
const loadTags = async () => {
  try {
    loadingTags.value = true
    const res = await getAllTags()
    if (res.code === 200) {
      allTags.value = res.data || []
      updateTagOptions(allTags.value)
    }
  } catch (error) {
    console.error('加载标签失败:', error)
  } finally {
    loadingTags.value = false
  }
}

// 更新标签选项
const updateTagOptions = (tags) => {
  tagOptions.value = tags.map((tag) => ({
    label: tag.tagName,
    value: tag.tagName,
  }))
}

// 处理标签搜索（用于创建新标签）
const handleTagSearch = (searchText) => {
  if (!searchText) {
    updateTagOptions(allTags.value)
    return
  }
  
  // 过滤现有标签
  const filteredTags = allTags.value.filter((tag) =>
    tag.tagName.toLowerCase().includes(searchText.toLowerCase())
  )
  
  // 如果输入的标签不存在，添加创建提示
  const exists = allTags.value.some(
    (tag) => tag.tagName.toLowerCase() === searchText.toLowerCase()
  )
  
  if (!exists && searchText.trim()) {
    tagOptions.value = [
      ...filteredTags.map((tag) => ({
        label: tag.tagName,
        value: tag.tagName,
      })),
      {
        label: `✨ 创建新标签：${searchText}`,
        value: searchText,
      },
    ]
  } else {
    updateTagOptions(filteredTags)
  }
}

// 初始化 Markdown 编辑器
const initMarkdownEditor = () => {
  if (!vditorContainer.value) return

  vditor = new Vditor(vditorContainer.value, {
    height: 'auto',
    minHeight: 600,
    placeholder: '开始写作吧...支持 Markdown 语法',
    mode: 'ir',
    theme: 'classic',
    icon: 'material',
    cache: {
      enable: true,
      id: 'post_editor_cache',
    },
    // 图片上传配置
    upload: {
      accept: 'image/jpeg,image/jpg,image/png,image/gif,image/webp',  // 🔥 严格限制只接受图片
      url: '/api/file/upload/post',  // 🔥 修复：保留 /api 前缀，让 Vite 代理转发到后端
      linkToImgUrl: '',  // 禁用自动链接转换，我们手动处理
      multiple: false,  // 禁用多文件上传，一次只上传一张
      filename(name) {
        console.log('📝 [Vditor Upload] 处理文件名:', name)
        return name.replace(/[^a-zA-Z0-9\u4e00-\u9fa5\.]/g, '_')
      },
      // 🔥 关键修复：使用 handler 自定义上传逻辑，以便添加 Authorization 头
      async handler(files) {
        console.log('🚀 [Vditor Upload] 开始自定义上传处理')
        console.log('📝 [Vditor Upload] 文件列表:', files)
        console.log('📝 [Vditor Upload] 文件数量:', files.length)
        
        if (!files || files.length === 0) {
          console.error('❌ [Vditor Upload] 文件列表为空！')
          message.error('没有选择文件')
          return JSON.stringify({
            msg: '没有选择文件',
            code: 1,
            data: { errFiles: [], succMap: {} }
          })
        }
        
        const file = files[0]
        console.log('📄 [Vditor Upload] 文件详情:')
        console.log('   - 文件名:', file.name)
        console.log('   - 文件大小:', file.size, 'bytes')
        console.log('   - 文件类型:', file.type)
        console.log('   - File 对象:', file)
        
        const token = localStorage.getItem('access_token')
        console.log('🔑 [Vditor Upload] Token:', token ? token.substring(0, 20) + '...' : '❌ 无 Token')
        
        if (!token) {
          message.error('请先登录！')
          return JSON.stringify({
            msg: '请先登录',
            code: 1,
            data: { errFiles: files.map(f => f.name), succMap: {} }
          })
        }
        
        const formData = new FormData()
        formData.append('file', file)
        
        // 🔥 关键修复：验证 FormData 是否包含文件
        console.log('📦 [Vditor Upload] FormData 内容检查:')
        for (let pair of formData.entries()) {
          console.log('   - Key:', pair[0], ', Value:', pair[1])
          if (pair[1] instanceof File) {
            console.log('   ✅ 文件已正确添加到 FormData')
            console.log('   - FormData 中的文件名:', pair[1].name)
            console.log('   - FormData 中的文件大小:', pair[1].size)
          }
        }
        
        try {
          console.log('🌐 [Vditor Upload] 发送请求到: /api/file/upload/post')
          const response = await fetch('/api/file/upload/post', {
            method: 'POST',
            headers: {
              'Authorization': `Bearer ${token}`
              // 注意：不要手动设置 Content-Type，浏览器会自动设置 multipart/form-data 和 boundary
            },
            body: formData
          })
          
          console.log('📥 [Vditor Upload] HTTP 状态码:', response.status)
          console.log('📥 [Vditor Upload] 响应头:', response.headers)
          
          const result = await response.json()
          console.log('📥 [Vditor Upload] 后端响应:', result)
          
          if (result.code === 200 && result.data && result.data.url) {
            let imageUrl = result.data.url
            
            // 处理相对路径 → 完整 URL
            if (imageUrl.startsWith('/files/')) {
              const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
              imageUrl = baseUrl + imageUrl
              console.log('✅ [Vditor Upload] URL 转换:', imageUrl)
            }
            
            // 🔥 关键修复：手动插入 Markdown 图片语法到编辑器
            const imageMarkdown = `\n![${files[0].name}](${imageUrl})\n`
            vditor.insertValue(imageMarkdown)
            
            // 显示友好的成功提示
            message.success('✅ 图片上传成功！')
            
            // 返回 Vditor 要求的格式（空 msg 表示不显示额外提示）
            return JSON.stringify({
              msg: '',
              code: 0,
              data: {
                errFiles: [],
                succMap: {
                  [files[0].name]: imageUrl
                }
              }
            })
          } else {
            console.error('❌ [Vditor Upload] 上传失败:', result.message)
            message.error(result.message || '图片上传失败')
            return JSON.stringify({
              msg: result.message || '上传失败',
              code: 1,
              data: {
                errFiles: files.map(f => f.name),
                succMap: {}
              }
            })
          }
        } catch (error) {
          console.error('❌ [Vditor Upload] 网络错误:', error)
          message.error(`图片上传失败：${error.message || '请检查网络连接'}`)
          return JSON.stringify({
            msg: '网络错误',
            code: 1,
            data: {
              errFiles: files.map(f => f.name),
              succMap: {}
            }
          })
        }
      },
    },
    input: (value) => {
      formState.content = value
      updatePreview(value)
    },
    after: () => {
      // 确保 markdownIt 已初始化
      if (!md) {
        md = markdownIt()
      }
      
      // 如果是编辑模式，加载已有内容
      if (isEdit.value && route.params.id) {
        loadPostDetail(route.params.id)
      } else {
        // 新增文章时，初始化预览
        updatePreview('')
      }
    },
  })
}

// 更新预览
const updatePreview = (content) => {
  if (!previewContainer.value) return
  
  // 确保 markdownIt 已初始化
  if (!md) {
    md = markdownIt()
  }
  
  try {
    let htmlContent = md.render(content || '')
    
    // 🔥 关键优化：处理图片路径，确保在生产环境中正确显示
    // 替换所有相对路径的图片 URL 为完整 URL
    const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
    htmlContent = htmlContent.replace(
      /<img([^>]*)src=["']\/files\/([^"']+)["']/gi,
      `<img$1src="${baseUrl}/files/$2"`
    )
    
    previewContainer.value.innerHTML = htmlContent
  } catch (error) {
    console.error('Markdown 渲染失败:', error)
    previewContainer.value.innerHTML = content || ''
  }
}

// 初始化富文本编辑器（增强版本，支持图片上传）
const initRichEditor = () => {
  if (!richEditorContainer.value) return

  const editorHtml = `
    <div class="toolbar" style="margin-bottom: 12px; padding: 8px; background: #f5f5f5; border-radius: 8px; display: flex; gap: 8px; flex-wrap: wrap; align-items: center;">
      <button data-command="bold" title="加粗"><b>B</b></button>
      <button data-command="italic" title="斜体"><i>I</i></button>
      <button data-command="underline" title="下划线"><u>U</u></button>
      <button data-command="insertUnorderedList" title="无序列表">•</button>
      <button data-command="insertOrderedList" title="有序列表">1.</button>
      <button data-command="formatBlock" value="h2" title="标题">H2</button>
      <button data-command="formatBlock" value="p" title="段落">P</button>
      <button id="uploadImageButton" title="上传图片">📷 上传图片</button>
      <input type="file" id="imageUploader" accept="image/*" style="display: none;" />
    </div>
    <div id="richContent" contenteditable="true" 
         style="min-height: calc(100vh - 280px); padding: 16px; border: 1px solid #d9d9d9; border-radius: 8px; outline: none;"
         placeholder="开始写作吧..."></div>
  `

  richEditorContainer.value.innerHTML = editorHtml

  // 绑定工具栏事件
  setTimeout(() => {
    const buttons = richEditorContainer.value.querySelectorAll('.toolbar button')
    buttons.forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.preventDefault()
        const command = btn.dataset.command
        const value = btn.dataset.value || ''
        document.execCommand(command, false, value)
      })
    })

    // 处理图片上传
    const uploadBtn = richEditorContainer.value.querySelector('#uploadImageButton')
    const imageUploader = richEditorContainer.value.querySelector('#imageUploader')
    
    if (uploadBtn && imageUploader) {
      uploadBtn.addEventListener('click', () => {
        imageUploader.click()
      })

      imageUploader.addEventListener('change', async (e) => {
        const file = e.target.files[0]
        if (!file) return

        // 验证文件类型
        if (!file.type.startsWith('image/')) {
          message.warning('请选择图片文件')
          return
        }

        // 验证文件大小（5MB）
        if (file.size > 5 * 1024 * 1024) {
          message.warning('图片大小不能超过 5MB')
          return
        }

        try {
          // 上传到后端
          const response = await uploadPostImage(file)
          if (response.code === 200) {
            const imageUrl = response.data.url
            // 插入图片到编辑器
            document.execCommand('insertImage', false, imageUrl)
            message.success('图片上传成功')
          } else {
            message.error(response.message || '图片上传失败')
          }
        } catch (error) {
          console.error('图片上传失败:', error)
          message.error('图片上传失败，请重试')
        } finally {
          // 清空 input，允许重复上传同一张图片
          imageUploader.value = ''
        }
      })
    }

    // 监听内容变化
    const contentDiv = richEditorContainer.value.querySelector('#richContent')
    contentDiv.addEventListener('input', () => {
      formState.content = contentDiv.innerHTML
    })
  }, 100)
}

// 加载文章详情
const loadPostDetail = async (postId) => {
  try {
    const res = await getBlogPost(postId)
    if (res.code === 200) {
      const post = res.data
      formState.title = post.title
      formState.content = post.content
      // 编辑时，将标签 ID 回显
      formState.tags = post.tags?.map((t) => t.id) || []

      if (editorMode.value === 'markdown' && vditor) {
        vditor.setValue(post.content)
        // 更新预览
        updatePreview(post.content)
      } else if (editorMode.value === 'rich' && richEditorContainer.value) {
        const contentDiv = richEditorContainer.value.querySelector('#richContent')
        if (contentDiv) {
          contentDiv.innerHTML = post.content
        }
      }
    }
  } catch (error) {
    console.error('加载文章失败:', error)
    message.error('加载文章失败')
  }
}

// 保存文章
const handleSave = async () => {
  // 验证标题
  if (!formState.title.trim()) {
    message.warning('请输入文章标题')
    return
  }

  // 验证内容
  if (!formState.content.trim()) {
    message.warning('请输入文章内容')
    return
  }

  saving.value = true

  try {
    const postData = {
      title: formState.title,
      content: formState.content,
      summary: formState.content.substring(0, 200),
      tagIds: formState.tags, // 传递标签 ID 列表给后端
    }

    let successMessage = ''
    if (isEdit.value && route.params.id) {
      await updateBlogPost(route.params.id, postData)
      successMessage = '✅ 文章更新成功'
    } else {
      await createBlogPost(postData)
      successMessage = '🎉 文章发布成功'
    }

    message.success(successMessage)
    lastSavedTime.value = new Date().toLocaleTimeString()

    // 跳转前清空编辑器内容（可选）
    if (vditor && !isEdit.value) {
      vditor.setValue('')
    }

    // 立即跳转到我的文章页面，不延迟
    router.push('/my-posts')
  } catch (error) {
    console.error('保存文章失败:', error)
    message.error(error.response?.data?.message || error.message || '保存失败，请重试')
  } finally {
    saving.value = false
  }
}

// 返回上一页
const goBack = () => {
  if (confirm('确定要离开吗？未保存的内容将会丢失')) {
    router.back()
  }
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { 
    year: 'numeric', 
    month: '2-digit', 
    day: '2-digit' 
  })
}

onMounted(() => {
  isEdit.value = !!route.params.id
  // 先加载标签列表
  loadTags().then(() => {
    // 标签加载完成后再初始化编辑器
    initMarkdownEditor()
  })
})

// 监听编辑器模式切换
watch(editorMode, (newMode) => {
  nextTick(() => {
    if (newMode === 'markdown') {
      initMarkdownEditor()
    } else {
      initRichEditor()
    }
  })
})
</script>

<style lang="less" scoped>
.editor-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.editor-header {
  background: white;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  padding: 16px 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: sticky;
  top: 0;
  z-index: 100;

  .header-left {
    display: flex;
    align-items: center;
    gap: 16px;

    .page-title {
      font-size: 20px;
      font-weight: bold;
      color: #333;
      margin: 0;
    }
  }

  .header-actions {
    display: flex;
    gap: 12px;
    align-items: center;
  }
}

.editor-wrapper {
  max-width: 1800px;
  margin: 0 auto;
  padding: 24px;
  display: grid;
  grid-template-columns: 1fr 400px 350px;
  gap: 24px;
  align-items: start;
}

.editor-main {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);

  .title-input {
    margin-bottom: 16px;
    font-size: 24px !important;
    font-weight: bold;

    :deep(.ant-input) {
      border: none;
      border-bottom: 2px solid #f0f0f0;
      border-radius: 0 !important;
    }
  }

  .tag-selector {
    margin-bottom: 24px;
    
    .selected-tags-display {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      padding: 12px;
      background: #fafafa;
      border-radius: 8px;
      min-height: 50px;
    }
  }
}

.markdown-editor-wrapper {
  // 🔥 上传工具栏样式
  .upload-toolbar {
    display: flex;
    gap: 12px;
    margin-bottom: 16px;
    padding: 12px;
    background: #f5f7fa;
    border-radius: 8px;
    align-items: center;
  }
  
  :deep(.vditor) {
    border: 1px solid #d9d9d9;
    border-radius: 8px;
    min-height: 600px;
    
    // 🔥 增大工具栏图标尺寸
    .vditor-toolbar {
      padding: 8px 12px !important;
      
      .vditor-toolbar__item {
        svg {
          width: 20px !important;
          height: 20px !important;
        }
        
        button {
          padding: 6px 10px !important;
          font-size: 14px !important;
        }
      }
    }
  }
  
  :deep(.vditor-reset) {
    min-height: 500px;
    
    // 🔥 优化图片显示样式
    img {
      max-width: 100%;
      height: auto;
      border-radius: 8px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      margin: 16px 0;
      display: block;
    }
  }
}

.rich-editor-wrapper {
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  overflow: hidden;
}

.preview-panel {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  height: fit-content;

  .preview-header {
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 2px solid #f0f0f0;

    h3 {
      font-size: 18px;
      color: #333;
      margin: 0;
    }
  }

  .preview-content {
    line-height: 1.8;
    color: #333;
    min-height: 200px;

    // 🔥 关键修复：使用 :deep() 选择器才能对动态渲染的内容生效
    :deep(img) {
      max-width: 100% !important;
      max-height: 200px !important;  // 缩小预览图片
      width: auto !important;
      height: auto !important;
      border-radius: 8px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      margin: 16px auto !important;
      display: block !important;
      object-fit: contain !important;
    }

    :deep(h1),
    :deep(h2),
    :deep(h3),
    :deep(h4) {
      margin-top: 24px;
      margin-bottom: 16px;
      font-weight: bold;
    }

    :deep(p) {
      margin-bottom: 16px;
    }

    :deep(code) {
      background: #f5f5f5;
      padding: 2px 6px;
      border-radius: 4px;
      font-family: 'Courier New', monospace;
    }

    :deep(pre) {
      background: #f6f8fa;
      padding: 16px;
      border-radius: 8px;
      overflow-x: auto;
      margin-bottom: 16px;

      code {
        background: transparent;
        padding: 0;
      }
    }

    :deep(blockquote) {
      border-left: 4px solid #667eea;
      padding-left: 16px;
      margin: 16px 0;
      color: #666;
    }

    // 🔥 表格样式优化 - 符合人们常见的阅读习惯
    :deep(table) {
      width: 100%;
      border-collapse: collapse;
      margin: 20px 0;
      background: white;
      border-radius: 8px;
      overflow: hidden;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      font-size: 14px;
      display: table;
      table-layout: auto;

      thead {
        background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
        
        tr {
          th {
            padding: 12px 16px;
            text-align: left;
            font-weight: 600;
            color: #333;
            border-bottom: 2px solid #dee2e6;
            white-space: nowrap;
          }
        }
      }

      tbody {
        tr {
          transition: all 0.2s ease;
          
          &:nth-child(even) {
            background-color: #fafbfc;
          }
          
          &:hover {
            background-color: #f0f7ff;
            transform: scale(1.005);
          }
          
          td {
            padding: 12px 16px;
            border-bottom: 1px solid #e9ecef;
            color: #495057;
            line-height: 1.6;
            vertical-align: top;
          }
          
          &:last-child td {
            border-bottom: none;
          }
        }
      }
    }
  }
}

// 图片资源面板
.image-panel {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  height: fit-content;
  max-height: calc(100vh - 150px);
  overflow-y: auto;

  .panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 2px solid #f0f0f0;

    h3 {
      font-size: 18px;
      color: #333;
      margin: 0;
    }
  }

  .panel-content {
    .image-grid {
      display: grid;
      grid-template-columns: 1fr;
      gap: 12px;

      .image-card {
        background: #fafafa;
        border-radius: 8px;
        overflow: hidden;
        transition: all 0.3s ease;
        border: 1px solid #e8e8e8;
        display: flex;
        flex-direction: column;

        &:hover {
          box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
          transform: translateY(-2px);
          border-color: #667eea;
        }

        .image-wrapper {
          width: 100%;
          height: 150px;
          overflow: hidden;
          cursor: pointer;
          background: #f0f0f0;
          display: flex;
          align-items: center;
          justify-content: center;
          flex-shrink: 0;

          img {
            width: 100%;
            height: 100%;
            object-fit: cover;
            transition: transform 0.3s ease;

            &:hover {
              transform: scale(1.05);
            }
          }
        }
        
        // 文件图标包装器（附件样式）
        .file-icon-wrapper {
          width: 100%;
          height: 120px;
          cursor: pointer;
          background: linear-gradient(135deg, #f5f7fa 0%, #e8ecf1 100%);
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          transition: all 0.3s ease;
          flex-shrink: 0;
          border-bottom: 1px solid #e8e8e8;
          
          &:hover {
            background: linear-gradient(135deg, #e8ecf1 0%, #dce1e8 100%);
          }
          
          div {
            margin-top: 8px;
            font-size: 12px;
            color: #666;
            font-weight: 500;
          }
        }

        .image-info {
          padding: 10px 12px;
          display: flex;
          flex-direction: column;
          gap: 6px;

          .image-name {
            font-size: 13px;
            color: #333;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
            font-weight: 500;
            line-height: 1.4;
          }

          .image-meta {
            display: flex;
            justify-content: space-between;
            align-items: center;
            font-size: 11px;
            color: #999;
            line-height: 1.2;
          }

          .image-actions {
            display: flex;
            justify-content: flex-end;
            gap: 4px;
            padding-top: 4px;
            border-top: 1px solid #f0f0f0;
          }
        }
      }
    }
  }
}

@media (max-width: 1400px) {
  .editor-wrapper {
    grid-template-columns: 1fr 400px;
  }

  .image-panel {
    display: none;
  }
}

@media (max-width: 768px) {
  .editor-wrapper {
    grid-template-columns: 1fr;
  }

  .preview-panel {
    display: none;
  }
}
</style>
