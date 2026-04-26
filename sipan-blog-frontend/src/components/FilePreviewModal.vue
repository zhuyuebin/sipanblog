<template>
  <a-modal
    v-model:open="visible"
    :title="fileInfo?.fileName || '文件预览'"
    width="90%"
    :footer="null"
    :body-style="{ padding: 0 }"
    wrap-class-name="file-preview-modal"
    @cancel="handleClose"
  >
    <!-- 工具栏 -->
    <div v-if="fileInfo" class="preview-toolbar">
      <div class="toolbar-left">
        <a-tag color="blue">{{ fileInfo.ext?.toUpperCase() }}</a-tag>
        <span class="file-size" v-if="fileInfo.fileSize">{{ formatFileSize(fileInfo.fileSize) }}</span>
      </div>
      <div class="toolbar-right">
        <a-button size="small" @click="handleDownload">
          <DownloadOutlined />
          下载
        </a-button>
        <a-tooltip title="关闭">
          <a-button size="small" type="text" @click="handleClose">
            <CloseOutlined />
          </a-button>
        </a-tooltip>
      </div>
    </div>

    <!-- 预览内容区域 -->
    <div v-if="fileInfo" class="preview-container">
      <!-- PDF 预览 -->
      <div v-if="fileInfo.ext === 'pdf'" class="pdf-preview-wrapper">
        <!-- 错误提示 -->
        <a-alert
          v-if="pdfLoadError"
          type="error"
          message="PDF 加载失败"
          :description="pdfLoadError"
          show-icon
          closable
          style="margin: 20px"
        />
        
        <!-- PDF iframe - 直接使用浏览器原生 PDF 阅读器 -->
        <iframe 
          v-show="!pdfLoadError"
          :src="fullFileUrl" 
          class="pdf-iframe"
          @error="handlePdfError"
          @load="handlePdfLoad"
        />
        
        <!-- 加载中状态 -->
        <div v-if="pdfLoading" class="loading-overlay">
          <a-spin size="large" tip="正在加载 PDF..." />
        </div>
      </div>
      
      <!-- 文本文件预览（包括 txt、csv、md） -->
      <div v-else-if="['txt', 'csv', 'md'].includes(fileInfo.ext)" class="text-preview">
        <a-spin :spinning="loading" tip="正在加载内容...">
          <div v-if="textContent" class="text-content-wrapper">
            <!-- Markdown 文件渲染为 HTML -->
            <div v-if="fileInfo.ext === 'md'" v-html="renderedMarkdown" class="markdown-content"></div>
            <!-- 普通文本文件 -->
            <pre v-else class="text-content">{{ textContent }}</pre>
          </div>
          <a-empty v-else description="暂无内容" />
        </a-spin>
      </div>
      
      <!-- Office 文件预览（Word、Excel、PPT） -->
      <div v-else-if="['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx'].includes(fileInfo.ext)" class="unsupported-preview">
        <div class="unsupported-content">
          <a-result
            status="info"
            title="暂时无法预览，请下载查看"
            sub-title="Office 文档暂不支持在线预览，请下载后使用本地软件打开"
          >
            <template #icon>
              <FileOutlined style="font-size: 64px; color: #1890ff;" />
            </template>
            <template #extra>
              <a-space :size="16">
                <a-button type="primary" size="large" @click="handleDownload">
                  <DownloadOutlined />
                  下载文件
                </a-button>
                <a-button size="large" @click="handleClose">
                  关闭
                </a-button>
              </a-space>
            </template>
          </a-result>
        </div>
      </div>
      
      <!-- 压缩文件预览（zip、rar等，提示下载） -->
      <div v-else-if="['zip', 'rar', '7z', 'gz'].includes(fileInfo.ext)" class="unsupported-preview">
        <div class="unsupported-content">
          <a-result
            status="info"
            title="压缩文件不支持在线预览"
            sub-title="请下载后使用解压软件查看"
          >
            <template #icon>
              <FileZipOutlined style="font-size: 64px; color: #faad14;" />
            </template>
            <template #extra>
              <a-space :size="16">
                <a-button type="primary" size="large" @click="handleDownload">
                  <DownloadOutlined />
                  下载文件
                </a-button>
                <a-button size="large" @click="handleClose">
                  关闭
                </a-button>
              </a-space>
            </template>
          </a-result>
        </div>
      </div>
      
      <!-- 其他不支持预览的文件类型 -->
      <div v-else class="unsupported-preview">
        <div class="unsupported-content">
          <a-result
            status="warning"
            title="该文件类型暂不支持在线预览"
            sub-title="请下载后在本地查看"
          >
            <template #extra>
              <a-space :size="16">
                <a-button type="primary" size="large" @click="handleDownload">
                  <DownloadOutlined />
                  下载文件
                </a-button>
                <a-button size="large" @click="handleClose">
                  关闭
                </a-button>
              </a-space>
            </template>
          </a-result>
        </div>
      </div>
    </div>
  </a-modal>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { message } from 'ant-design-vue'
import { DownloadOutlined, CloseOutlined, FileOutlined, FileZipOutlined, EyeOutlined } from '@ant-design/icons-vue'
import { convertOfficeToHtmlByPath } from '@/api/resource'
import markdownIt from 'markdown-it'

const props = defineProps({
  open: {
    type: Boolean,
    default: false
  },
  fileInfo: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:open'])

const visible = computed({
  get: () => props.open,
  set: (value) => emit('update:open', value)
})

const loading = ref(false)
const textContent = ref('')
const renderedMarkdown = ref('')
const pdfLoadError = ref('')
const pdfLoading = ref(false)
const officeLoading = ref(false)
const officeHtmlContent = ref('')

// 初始化 markdown-it
const md = markdownIt({
  html: true,
  linkify: true,
  typographer: true,
  breaks: true
})

// 获取完整的文件 URL
const fullFileUrl = computed(() => {
  if (!props.fileInfo?.fileUrl) return ''
  
  const url = props.fileInfo.fileUrl
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  
  // 开发环境：直接使用相对路径，由 Vite 代理处理
  if (import.meta.env.DEV) {
    return url.startsWith('/') ? url : '/' + url
  }
  
  // 生产环境：拼接基础 URL
  const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
  return url.startsWith('/') ? baseUrl + url : baseUrl + '/' + url
})

// 获取 Office 在线预览 URL
const officeViewerUrl = computed(() => {
  const fullUrl = fullFileUrl.value
  
  // 开发环境提示
  if (import.meta.env.DEV) {
    console.warn('⚠️ [Office预览] 开发环境下微软 Office Online Viewer 无法访问本地文件')
    
    return 'data:text/html;charset=utf-8,' + encodeURIComponent(`
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="UTF-8">
        <style>
          body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100vh;
            margin: 0;
            background: #f5f5f5;
            color: #333;
          }
          .container {
            text-align: center;
            padding: 40px;
            background: white;
            border-radius: 8px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.1);
            max-width: 500px;
          }
          .icon { font-size: 64px; margin-bottom: 20px; }
          h2 { margin: 0 0 10px 0; color: #1890ff; }
          p { color: #666; line-height: 1.6; margin: 10px 0; }
          .tip {
            background: #fff7e6;
            border: 1px solid #ffd591;
            padding: 12px;
            border-radius: 4px;
            margin: 20px 0;
            font-size: 14px;
          }
        </style>
      </head>
      <body>
        <div class="container">
          <div class="icon">📊</div>
          <h2>开发环境预览限制</h2>
          <p>微软 Office Online Viewer 无法访问本地开发服务器的文件</p>
          <div class="tip">
            💡 <strong>解决方案：</strong><br>
            1. 点击"下载文件"按钮下载后本地查看<br>
            2. 或部署到生产环境后使用在线预览功能
          </div>
          <p style="font-size: 12px; color: #999;">文件路径：${fullUrl}</p>
        </div>
      </body>
      </html>
    `)
  }
  
  // 生产环境：使用微软 Office Online Viewer
  return `https://view.officeapps.live.com/op/embed.aspx?src=${encodeURIComponent(fullUrl)}`
})

// 监听弹窗打开，加载文本内容
watch([() => props.open, () => props.fileInfo], async ([newOpen, newFileInfo]) => {
  if (newOpen && newFileInfo) {
    // 重置状态
    pdfLoading.value = false
    pdfLoadError.value = ''
    renderedMarkdown.value = ''
    officeHtmlContent.value = ''
    
    if (newFileInfo.ext === 'pdf') {
      pdfLoading.value = true
    } else if (['txt', 'csv', 'md'].includes(newFileInfo.ext)) {
      await loadTextContent()
    }
    // Office 文件和压缩文件不再自动加载，直接显示下载提示
  }
}, { immediate: true })

// 加载文本文件内容
const loadTextContent = async () => {
  loading.value = true
  textContent.value = ''
  renderedMarkdown.value = ''
  pdfLoadError.value = ''
  
  try {
    const response = await fetch(fullFileUrl.value)
    
    if (!response.ok) {
      throw new Error('文件读取失败')
    }
    
    const text = await response.text()
    // 限制显示长度，避免过大文件导致页面卡顿
    const limitedText = text.length > 50000 
      ? text.substring(0, 50000) + '\n\n...（文件过大，仅显示前50000字符）' 
      : text
    
    textContent.value = limitedText
    
    // 如果是 Markdown 文件，渲染为 HTML
    if (props.fileInfo?.ext === 'md') {
      renderedMarkdown.value = md.render(limitedText)
    }
  } catch (error) {
    console.error('加载文本内容失败:', error)
    message.error('加载文本内容失败')
    textContent.value = '无法加载文件内容，请尝试下载后查看'
  } finally {
    loading.value = false
  }
}

// PDF 开始加载
const handlePdfLoad = () => {
  pdfLoading.value = false
  console.log('✅ [PDF] 加载成功')
}

// PDF 加载失败
const handlePdfError = () => {
  pdfLoading.value = false
  console.error('❌ [PDF] 加载失败，URL:', fullFileUrl.value)
  pdfLoadError.value = `无法加载 PDF 文件，请检查：
1. 文件 URL: ${fullFileUrl.value}
2. 尝试直接访问该 URL 是否可用
3. 检查后端文件服务是否正常运行`
}

// 加载 Office 文件的 HTML 内容（本地转换，无需联网）
const loadOfficeHtml = async () => {
  if (!props.fileInfo?.fileUrl || !props.fileInfo?.fileName) {
    message.warning('文件信息不完整')
    return
  }
  
  officeLoading.value = true
  officeHtmlContent.value = ''
  
  try {
    console.log('📄 [Office转换] 开始转换:', props.fileInfo.fileName)
    const res = await convertOfficeToHtmlByPath({
      filePath: props.fileInfo.fileUrl,
      fileName: props.fileInfo.fileName
    })
    if (res.code === 200 && res.data.htmlContent) {
      officeHtmlContent.value = res.data.htmlContent
      console.log('✅ [Office转换] 转换成功')
    } else {
      throw new Error(res.message || '转换失败')
    }
  } catch (error) {
    console.error('❌ [Office转换] 转换失败:', error)
    message.error('Office 文件转换失败: ' + (error.message || '未知错误'))
    officeHtmlContent.value = '<div style="padding: 40px; text-align: center; color: #999;">文件转换失败，请尝试下载后查看</div>'
  } finally {
    officeLoading.value = false
  }
}

// 下载文件
const handleDownload = () => {
  if (!props.fileInfo?.fileUrl) {
    message.warning('文件链接不存在')
    return
  }
  
  const link = document.createElement('a')
  link.href = fullFileUrl.value
  link.download = props.fileInfo.fileName
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  message.success('开始下载')
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return (bytes / Math.pow(k, i)).toFixed(2) + ' ' + sizes[i]
}

// 关闭弹窗
const handleClose = () => {
  visible.value = false
  textContent.value = ''
  renderedMarkdown.value = ''
  pdfLoadError.value = ''
  pdfLoading.value = false
  officeHtmlContent.value = ''
}
</script>

<style lang="less" scoped>
// 工具栏样式
.preview-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
  border-bottom: 1px solid #dee2e6;
  
  .toolbar-left {
    display: flex;
    align-items: center;
    gap: 12px;
    
    .file-size {
      font-size: 13px;
      color: #6c757d;
      font-weight: 500;
    }
  }
  
  .toolbar-right {
    display: flex;
    gap: 8px;
  }
}

.preview-container {
  height: calc(85vh - 60px); // 减去工具栏高度
  overflow: hidden;
  position: relative;
  
  .pdf-preview-wrapper {
    position: relative;
    height: 100%;
    width: 100%;
    background: #f5f5f5;
    
    .pdf-iframe {
      width: 100%;
      height: 100%;
      border: none;
      display: block;
    }
    
    .loading-overlay {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      display: flex;
      align-items: center;
      justify-content: center;
      background: rgba(255, 255, 255, 0.9);
      z-index: 10;
    }
  }
  
  .text-preview {
    height: 100%;
    overflow: auto;
    background: #fafafa;
    
    .text-content-wrapper {
      padding: 24px;
      height: 100%;
      overflow: auto;
      
      .text-content {
        margin: 0;
        padding: 24px;
        background: white;
        border-radius: 8px;
        font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
        font-size: 14px;
        line-height: 1.8;
        white-space: pre-wrap;
        word-wrap: break-word;
        color: #2d3748;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
        border: 1px solid #e2e8f0;
      }
      
      // Markdown 渲染样式
      .markdown-content {
        padding: 32px;
        background: white;
        border-radius: 8px;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
        border: 1px solid #e2e8f0;
        color: #2d3748;
        line-height: 1.8;
        font-size: 15px;
        
        :deep(h1), :deep(h2), :deep(h3), :deep(h4), :deep(h5), :deep(h6) {
          margin: 24px 0 16px 0;
          color: #1a202c;
          font-weight: 600;
          line-height: 1.3;
        }
        
        :deep(h1) { font-size: 32px; border-bottom: 2px solid #e2e8f0; padding-bottom: 8px; }
        :deep(h2) { font-size: 28px; border-bottom: 1px solid #e2e8f0; padding-bottom: 6px; }
        :deep(h3) { font-size: 24px; }
        :deep(h4) { font-size: 20px; }
        :deep(h5) { font-size: 18px; }
        :deep(h6) { font-size: 16px; }
        
        :deep(p) {
          margin: 12px 0;
          line-height: 1.8;
        }
        
        :deep(a) {
          color: #4299e1;
          text-decoration: none;
          transition: color 0.2s;
          
          &:hover {
            color: #3182ce;
            text-decoration: underline;
          }
        }
        
        :deep(strong) {
          font-weight: 600;
          color: #1a202c;
        }
        
        :deep(em) {
          font-style: italic;
        }
        
        :deep(ul), :deep(ol) {
          margin: 12px 0;
          padding-left: 28px;
          
          li {
            margin: 6px 0;
            line-height: 1.7;
          }
        }
        
        :deep(blockquote) {
          margin: 16px 0;
          padding: 12px 20px;
          border-left: 4px solid #4299e1;
          background: #ebf8ff;
          border-radius: 4px;
          color: #2c5282;
          
          p {
            margin: 8px 0;
          }
        }
        
        :deep(code) {
          background: #f7fafc;
          padding: 2px 6px;
          border-radius: 3px;
          font-family: 'Consolas', 'Monaco', monospace;
          font-size: 0.9em;
          color: #e53e3e;
          border: 1px solid #e2e8f0;
        }
        
        :deep(pre) {
          background: #2d3748;
          color: #f7fafc;
          padding: 20px;
          border-radius: 6px;
          overflow-x: auto;
          margin: 16px 0;
          
          code {
            background: transparent;
            color: inherit;
            padding: 0;
            border: none;
            font-size: 14px;
            line-height: 1.6;
          }
        }
        
        :deep(table) {
          width: 100%;
          border-collapse: collapse;
          margin: 16px 0;
          background: white;
          border-radius: 6px;
          overflow: hidden;
          box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
          
          th, td {
            border: 1px solid #e2e8f0;
            padding: 10px 14px;
            text-align: left;
          }
          
          th {
            background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
            font-weight: 600;
            color: #2d3748;
          }
          
          tr:hover {
            background-color: #f8f9fa;
          }
        }
        
        :deep(img) {
          max-width: 100%;
          height: auto;
          display: block;
          margin: 16px 0;
          border-radius: 6px;
          box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
        }
        
        :deep(hr) {
          margin: 24px 0;
          border: none;
          border-top: 2px solid #e2e8f0;
        }
      }
    }
  }
  
  .office-preview {
    height: 100%;
    overflow: auto;
    background: #f5f5f5;
    
    .office-html-content {
      width: 100%;
      min-height: 100%;
      
      :deep(*) {
        box-sizing: border-box;
      }
      
      :deep(table) {
        width: 100%;
        border-collapse: collapse;
        margin: 15px 0;
        background: white;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
        border-radius: 6px;
        overflow: hidden;
        
        th, td {
          border: 1px solid #e2e8f0;
          padding: 12px 16px;
          text-align: left;
        }
        
        th {
          background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
          font-weight: 600;
          color: #2d3748;
        }
        
        tr:hover {
          background-color: #f8f9fa;
          transition: background-color 0.2s ease;
        }
      }
      
      :deep(p) {
        margin: 12px 0;
        line-height: 1.8;
        color: #4a5568;
      }
      
      :deep(h1), :deep(h2), :deep(h3), :deep(h4), :deep(h5), :deep(h6) {
        margin: 24px 0 12px 0;
        color: #2d3748;
        font-weight: 600;
        line-height: 1.4;
      }
      
      :deep(h1) { font-size: 28px; }
      :deep(h2) { font-size: 24px; }
      :deep(h3) { font-size: 20px; }
      :deep(h4) { font-size: 18px; }
      :deep(h5) { font-size: 16px; }
      :deep(h6) { font-size: 14px; }
      
      :deep(img) {
        max-width: 100%;
        height: auto;
        display: block;
        margin: 16px 0;
        border-radius: 6px;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      }
      
      :deep(.document-container) {
        max-width: 1200px;
        margin: 0 auto;
        padding: 40px;
        background: white;
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
        min-height: 100%;
      }
      
      :deep(ul), :deep(ol) {
        margin: 12px 0;
        padding-left: 24px;
        
        li {
          margin: 6px 0;
          line-height: 1.6;
        }
      }
      
      :deep(blockquote) {
        margin: 16px 0;
        padding: 12px 20px;
        border-left: 4px solid #4299e1;
        background: #ebf8ff;
        border-radius: 4px;
        color: #2c5282;
      }
      
      :deep(code) {
        background: #f7fafc;
        padding: 2px 6px;
        border-radius: 3px;
        font-family: 'Consolas', 'Monaco', monospace;
        font-size: 0.9em;
        color: #e53e3e;
        border: 1px solid #e2e8f0;
      }
      
      :deep(pre) {
        background: #2d3748;
        color: #f7fafc;
        padding: 16px;
        border-radius: 6px;
        overflow-x: auto;
        margin: 16px 0;
        
        code {
          background: transparent;
          color: inherit;
          padding: 0;
          border: none;
        }
      }
    }
  }
  
  .unsupported-preview {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    background: linear-gradient(135deg, #f8f9fa 0%, #ffffff 100%);
    padding: 40px;
    
    .unsupported-content {
      width: 100%;
      max-width: 600px;
      
      :deep(.ant-result) {
        padding: 48px 24px;
        
        .ant-result-icon {
          margin-bottom: 24px;
        }
        
        .ant-result-title {
          font-size: 20px;
          font-weight: 600;
          margin-bottom: 12px;
        }
        
        .ant-result-subtitle {
          font-size: 14px;
          color: #8c8c8c;
          margin-bottom: 32px;
        }
        
        .ant-result-extra {
          margin-top: 32px;
        }
      }
    }
  }
}
</style>

<style lang="less">
// 全局样式（不使用 scoped）
.file-preview-modal {
  .ant-modal {
    top: 5vh;
    
    .ant-modal-content {
      border-radius: 12px;
      overflow: hidden;
      box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
    }
    
    .ant-modal-header {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border-bottom: none;
      padding: 18px 24px;
      position: relative;
      
      .ant-modal-title {
        color: white;
        font-weight: 500;
        font-size: 15px;
        letter-spacing: 0.5px;
        display: flex;
        align-items: center;
        gap: 8px;
      }
    }
    
    .ant-modal-close {
      top: 50%;
      right: 16px;
      transform: translateY(-50%);
      width: 28px;
      height: 28px;
      line-height: 28px;
      color: rgba(255, 255, 255, 0.75);
      background: rgba(255, 255, 255, 0.15);
      border-radius: 6px;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      backdrop-filter: blur(10px);
      border: 1px solid rgba(255, 255, 255, 0.1);
      
      &:hover {
        color: white;
        background: rgba(255, 255, 255, 0.25);
        border-color: rgba(255, 255, 255, 0.3);
        transform: translateY(-50%) scale(1.1);
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
      }
      
      &:active {
        transform: translateY(-50%) scale(0.95);
      }
      
      .ant-modal-close-x {
        font-size: 13px;
        display: flex;
        align-items: center;
        justify-content: center;
        width: 100%;
        height: 100%;
      }
    }
    
    .ant-modal-body {
      padding: 0;
      max-height: 85vh;
      overflow: hidden;
    }
  }
}
</style>
