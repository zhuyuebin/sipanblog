<template>
  <div class="detail-container">
    <!-- 装饰性漂浮元素 -->
    <div class="floating-leaf leaf-1"></div>
    <div class="floating-leaf leaf-2"></div>
    <div class="floating-leaf leaf-3"></div>

    <div class="glow-spot glow-2"></div>
    <div class="particles"></div>
    
    <!-- 返回按钮 -->
    <div class="back-bar">
      <a-button type="link" @click="goBack">
        <left-outlined /> 返回首页
      </a-button>
    </div>

    <!-- 文章内容 -->
    <article class="article-box warm-shadow">
      <header class="article-header">
        <h1 class="article-title">{{ post.title }}</h1>
        <div class="article-meta">
          <div class="author-info">
            <a-avatar :size="32" style="margin-right: 8px; background-color: #764ba2; overflow: hidden;">
              <template #icon>
                <img v-if="post.authorAvatar" :src="post.authorAvatar" alt="avatar" style="width: 100%; height: 100%; object-fit: cover; display: block;" />
                <span v-else>{{ post.authorName?.charAt(0) || '作' }}</span>
              </template>
            </a-avatar>
            <span class="author-name">{{ post.authorName || '匿名用户' }}</span>
          </div>
          <div class="meta-tags">
            <span><eye-outlined /> {{ post.viewCount || 0 }} 阅读</span>
            <span style="margin-left: 16px"><message-outlined /> {{ post.commentCount || 0 }} 评论</span>
            <span style="margin-left: 16px">{{ formatDate(post.createTime) }}</span>
          </div>
          <div class="tags">
            <a-tag
              v-for="tag in post.tags"
              :key="tag.id || tag"
              color="blue"
              class="post-tag"
            >
              {{ typeof tag === 'string' ? tag : (tag.tagName || tag.name || '未知标签') }}
            </a-tag>
          </div>
        </div>
      </header>

      <div class="article-content" v-html="renderedContent"></div>

      <footer class="article-footer">
        <!-- 点赞分享操作区 -->
        <div class="interaction-bar">
          <div class="action-buttons">
            <!-- 点赞按钮 -->
            <button 
              class="action-btn like-btn" 
              @click="handleLike" 
              :class="{ 'active': isLiked, 'animating': liking }"
              :disabled="liking"
            >
              <span class="btn-icon">
                <LikeFilled v-if="isLiked" :style="{ fontSize: '20px' }" />
                <LikeOutlined v-else :style="{ fontSize: '20px' }" />
              </span>
              <span class="btn-text">
                <span class="count">{{ likeCount }}</span>
                <span class="label">点赞</span>
              </span>
              <!-- 点赞爱心粒子效果 -->
              <span v-if="isLiked" class="heart-particle"></span>
            </button>

            <!-- 分享按钮 -->
            <button 
              class="action-btn share-btn" 
              @click="handleShare"
            >
              <span class="btn-icon">
                <ShareAltOutlined :style="{ fontSize: '20px' }" />
              </span>
              <span class="btn-text">
                <span class="label">分享</span>
              </span>
            </button>
          </div>

          <!-- 分享统计信息 -->
          <div class="share-stats">
            <span class="stat-item">
              <EyeOutlined style="margin-right: 6px" />
              {{ post.viewCount || 0 }} 次阅读
            </span>
            <span class="stat-divider">•</span>
            <span class="stat-item">
              <MessageOutlined style="margin-right: 6px" />
              {{ post.commentCount || 0 }} 条评论
            </span>
          </div>
        </div>
      </footer>
    </article>

    <!-- 评论区域 -->
    <div class="comment-wrapper">
      <CommentList :post-id="route.params.id" @comment-change="handleCommentChange" />
    </div>

    <!-- 回到顶部按钮 -->
    <div 
      class="back-to-top" 
      @click="scrollToTop"
      :class="{ 'visible': showBackToTop }"
    >
      <UpOutlined />
    </div>

    <!-- 分享弹窗 -->
    <div v-if="showShareModal" class="modal-overlay" @click="showShareModal = false">
      <div class="share-modal" @click.stop>
        <div class="modal-header">
          <h3>分享到</h3>
          <button class="close-btn" @click="showShareModal = false">
            <CloseOutlined />
          </button>
        </div>
        <div class="modal-body">
          <!-- 分享方式 -->
          <div class="share-options">
            <button class="share-option" @click="copyLink">
              <div class="option-icon copy">
                <CopyOutlined />
              </div>
              <span class="option-label">复制链接</span>
            </button>
            <button class="share-option" @click="shareToQQ">
              <div class="option-icon qq">
                <QqOutlined />
              </div>
              <span class="option-label">QQ 空间</span>
            </button>
            <button class="share-option" @click="shareToWeibo">
              <div class="option-icon weibo">
                <WeiboOutlined />
              </div>
              <span class="option-label">微博</span>
            </button>
          </div>
          
          <!-- 文章信息预览 -->
          <div class="article-preview">
            <div class="preview-title">{{ post.title }}</div>
            <div class="preview-url">{{ shareUrl }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 文件预览弹窗 -->
    <FilePreviewModal
      v-model:open="showFilePreviewModal"
      :file-info="currentFileInfo"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { LeftOutlined, EyeOutlined, MessageOutlined, LikeOutlined, LikeFilled, ShareAltOutlined, TagOutlined, CopyOutlined, QqOutlined, WechatOutlined, WeiboOutlined, CloseOutlined, UpOutlined } from '@ant-design/icons-vue'
import { getBlogPost, toggleLike, checkIsLiked } from '@/api/blog'
import markdownIt from 'markdown-it'
import hljs from 'highlight.js'
// 使用自定义的暖色调代码高亮样式(不再引入默认主题)
import CommentList from '@/components/CommentList.vue'
import FilePreviewModal from '@/components/FilePreviewModal.vue'

const router = useRouter()
const route = useRoute()
const post = ref({})
// 配置 markdown-it 支持代码高亮
const md = markdownIt({
  html: true,
  linkify: true,
  typographer: true,
  highlight: function (str, lang) {
    console.log('🎨 代码高亮处理 - 语言:', lang)
    console.log('📝 代码内容预览:', str.substring(0, 50))
    
    // 尝试自动检测语言
    let result = null
    let detectedLang = lang
    
    if (lang && hljs.getLanguage(lang)) {
      // 使用指定的语言
      try {
        result = hljs.highlight(str, { language: lang, ignoreIllegals: true })
        detectedLang = lang
        console.log('✅ 使用指定语言高亮成功:', lang)
      } catch (err) {
        console.error('❌ 指定语言高亮失败:', err)
      }
    } else if (!lang) {
      // 如果没有指定语言，尝试自动检测
      try {
        const autoResult = hljs.highlightAuto(str)
        if (autoResult && autoResult.language) {
          result = autoResult
          detectedLang = autoResult.language
          console.log('✅ 自动检测语言成功:', detectedLang)
        }
      } catch (err) {
        console.error('❌ 自动检测语言失败:', err)
      }
    }
    
    // 如果高亮成功，返回带语言类的 HTML
    if (result) {
      return '<pre class="hljs"><code class="hljs language-' + detectedLang + '">' +
             result.value +
             '</code></pre>'
    }
    
    // 如果所有尝试都失败，使用默认转义
    console.log('⚠️ 使用默认转义（无高亮）')
    return '<pre class="hljs"><code>' + md.utils.escapeHtml(str) + '</code></pre>'
  }
})

// 点赞相关状态
const liking = ref(false)  // 点赞操作中
const isLiked = ref(false)  // 是否已点赞
const likeCount = ref(0)  // 点赞数量

// 文件预览弹窗相关
const showFilePreviewModal = ref(false)
const currentFileInfo = ref(null)

const renderedContent = computed(() => {
  let html = md.render(post.value.content || '')
  
  // 🔥 关键优化：处理图片路径，确保在生产环境中正确显示
  // 替换所有相对路径的图片 URL 为完整 URL
  const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
  html = html.replace(
    /<img([^>]*)src=["']\/files\/([^"']+)["']/gi,
    `<img$1src="${baseUrl}/files/$2"`
  )
  
  // 🔥 为文件链接添加预览和下载功能
  html = enhanceFileLinks(html, baseUrl)
  
  return html
})

const loadPostDetail = async () => {
  try {
    // 重置点赞状态（但不使用 watch，因为下面会重新加载）
    isLiked.value = false
    liking.value = false
    
    const res = await getBlogPost(route.params.id)
    if (res.code === 200) {
      post.value = res.data
      // 初始化点赞数据
      likeCount.value = res.data.likeCount || 0
      // 检查当前用户是否已点赞（如果有 token）
      checkIfLiked()
    }
  } catch (error) {
    console.error('加载文章失败:', error)
    message.error('加载文章失败')
  }
}

// 检查是否已点赞
const checkIfLiked = async () => {
  try {
    const token = localStorage.getItem('access_token')
    if (!token) return
    
    const res = await checkIsLiked(1, route.params.id)
    if (res.code === 200) {
      isLiked.value = res.data
    }
  } catch (error) {
    // 如果未登录或检查失败，忽略错误
    console.log('检查点赞状态失败:', error)
  }
}

// 处理点赞
const handleLike = async () => {
  if (liking.value) return  // 防止重复点击
  
  // 检查是否登录
  const token = localStorage.getItem('access_token')
  if (!token) {
    message.warning('请先登录')
    router.push('/login')
    return
  }
  
  try {
    liking.value = true
    const res = await toggleLike(1, route.params.id)  // 1 表示文章类型
    
    if (res.code === 200) {
      // 更新点赞状态和数量
      isLiked.value = res.data.liked
      likeCount.value = res.data.totalLikes
      
      // 显示提示信息
      message.success(res.data.message)
    } else if (res.code === 401) {
      // Token 无效或过期，提示用户重新登录
      message.warning('登录已过期，请重新登录')
      // 清除本地状态
      resetLikeState()
      setTimeout(() => {
        router.push('/login')
      }, 500)
    } else {
      // 其他错误
      message.error(res.message || '点赞失败，请重试')
    }
  } catch (error) {
    console.error('点赞失败:', error)
    // 如果是 401 错误，不显示全局提示（已经单独处理）
    if (error.response?.status !== 401) {
      message.error('点赞失败，请重试')
    }
  } finally {
    liking.value = false
  }
}

// 重置点赞状态（用于退出登录或路由切换）
const resetLikeState = () => {
  isLiked.value = false
  likeCount.value = 0  // 重置为 0，等待加载新数据
  liking.value = false
}

const goBack = () => {
  router.back()
}

const handleShare = () => {
  // 显示分享弹窗
  showShareModal.value = true
}

// 分享弹窗相关
const showShareModal = ref(false)
const shareUrl = computed(() => {
  return window.location.href
})

// 增强文件链接，添加预览和下载按钮
const enhanceFileLinks = (html, baseUrl) => {
  // 匹配文件链接（排除图片链接）
  // 支持格式：[文件名](/files/postFile/...)
  const fileLinkRegex = /<a([^>]*)href=["'](\/files\/(postFile|avatar)[^"']+(?:\.(pdf|doc|docx|xls|xlsx|ppt|pptx|txt|csv|zip|rar)))["']([^>]*)>([^<]*)<\/a>/gi
  
  return html.replace(fileLinkRegex, (match, attrs1, fileUrl, fileType, ext, attrs2, fileName) => {
    const fullUrl = fileUrl.startsWith('/') ? baseUrl + fileUrl : baseUrl + '/' + fileUrl
    
    // 获取文件类型图标
    const iconComponent = getFileIcon(ext.toLowerCase())
    
    return `
      <div class="file-link-wrapper" data-file-url="${fullUrl}" data-file-name="${fileName}" data-file-ext="${ext.toLowerCase()}">
        <a${attrs1}href="${fileUrl}"${attrs2} class="file-link">
          <span class="file-icon">${iconComponent}</span>
          <span class="file-name">${fileName}</span>
        </a>
        <div class="file-actions">
          <button class="file-action-btn preview-btn" onclick="window.handleFilePreview('${fullUrl}', '${fileName}', '${ext.toLowerCase()}')" title="预览">
            👁️ 预览
          </button>
          <button class="file-action-btn download-btn" onclick="window.handleFileDownload('${fullUrl}', '${fileName}')" title="下载">
            ⬇️ 下载
          </button>
        </div>
      </div>
    `
  })
}

// 获取文件类型图标
const getFileIcon = (ext) => {
  const iconMap = {
    'pdf': '📄',
    'doc': '📘',
    'docx': '📘',
    'xls': '📊',
    'xlsx': '📊',
    'ppt': '📽️',
    'pptx': '📽️',
    'txt': '📝',
    'csv': '📋',
    'zip': '📦',
    'rar': '📦'
  }
  return iconMap[ext] || '📎'
}

// 全局方法：处理文件预览
window.handleFilePreview = async (fileUrl, fileName, ext) => {
  currentFileInfo.value = {
    fileUrl,
    fileName,
    ext: ext.toLowerCase()
  }
  
  showFilePreviewModal.value = true
  
  console.log('📄 [文件预览] 打开预览:', { fileUrl, fileName, ext })
}

// 全局方法：处理文件下载
window.handleFileDownload = (fileUrl, fileName) => {
  const link = document.createElement('a')
  link.href = fileUrl
  link.download = fileName
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  message.success('开始下载')
}

// 回到顶部按钮相关
const showBackToTop = ref(false)
const scrollThreshold = 300 // 滚动超过 300px 显示按钮

// 监听滚动事件
const handleScroll = () => {
  showBackToTop.value = window.scrollY > scrollThreshold
}

// 滚动到顶部
const scrollToTop = () => {
  window.scrollTo({
    top: 0,
    behavior: 'smooth'
  })
}

// 复制链接
const copyLink = async () => {
  try {
    await navigator.clipboard.writeText(shareUrl.value)
    message.success('链接已复制到剪贴板')
    showShareModal.value = false
  } catch (error) {
    // 降级方案
    const textarea = document.createElement('textarea')
    textarea.value = shareUrl.value
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    message.success('链接已复制到剪贴板')
    showShareModal.value = false
  }
}

// 分享到 QQ
const shareToQQ = () => {
  const url = `https://sns.qzone.qq.com/cgi-bin/qzshare/cgi_qzshare_onekey?url=${encodeURIComponent(shareUrl.value)}&title=${encodeURIComponent(post.value.title)}`
  window.open(url, '_blank')
  showShareModal.value = false
}

// 分享到微博
const shareToWeibo = () => {
  const url = `https://service.weibo.com/share/share.php?url=${encodeURIComponent(shareUrl.value)}&title=${encodeURIComponent(post.value.title)}`
  window.open(url, '_blank')
  showShareModal.value = false
}

// 处理评论数量变化
const handleCommentChange = async (data) => {
  if (data.increment) {
    // 立即增加评论数（用户体验优化）
    post.value.commentCount = (post.value.commentCount || 0) + 1
    // 延迟后重新加载博文详情获取最新数据（确保数据一致性）
    setTimeout(async () => {
      try {
        await loadPostDetail()
        console.log('✓ 博文数据已刷新，评论数:', post.value.commentCount)
      } catch (error) {
        console.error('刷新博文数据失败:', error)
      }
    }, 500)
  } else if (data.decrement) {
    // 立即减少评论数（用户体验优化）
    post.value.commentCount = Math.max(0, (post.value.commentCount || 1) - 1)
    // 延迟后重新加载博文详情获取最新数据（确保数据一致性）
    setTimeout(async () => {
      try {
        await loadPostDetail()
        console.log('✓ 博文数据已刷新，评论数:', post.value.commentCount)
      } catch (error) {
        console.error('刷新博文数据失败:', error)
      }
    }, 500)
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

// 监听路由变化，重置点赞状态（防止不同用户查看同一篇文章时状态混淆）
watch(() => route.fullPath, (newPath, oldPath) => {
  if (newPath !== oldPath && newPath.includes('/post/')) {
    // 只有在切换到文章详情页时才需要重新加载
    loadPostDetail()
  }
}, { immediate: false })

onMounted(() => {
  loadPostDetail()
  // 添加滚动监听
  window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => {
  // 移除滚动监听
  window.removeEventListener('scroll', handleScroll)
})
</script>

<style lang="less" scoped>
.detail-container {
  min-height: 100vh;
  background: white;
  padding: 32px 24px;
  position: relative;
  animation: gradientShift 15s ease infinite;

  // 添加背景装饰
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background-image: 
      radial-gradient(circle at 30% 40%, rgba(255, 255, 255, 0.2) 0%, transparent 50%),
      radial-gradient(circle at 70% 70%, rgba(255, 255, 255, 0.2) 0%, transparent 50%);
    pointer-events: none;
  }

  // 装饰性漂浮叶子
  .floating-leaf {
    position: fixed;
    width: 60px;
    height: 60px;
    pointer-events: none;
    z-index: 0;
    opacity: 0.4;

    &::before {
      content: '🍂';
      font-size: 40px;
      filter: sepia(0.3) brightness(1.1);
    }
  }

  .leaf-1 {
    top: 10%;
    left: 8%;
    animation: leafFloat1 20s ease-in-out infinite;
  }

  .leaf-2 {
    top: 50%;
    right: 12%;
    animation: leafFloat2 25s ease-in-out infinite;
  }

  .leaf-3 {
    bottom: 20%;
    left: 15%;
    animation: leafFloat3 22s ease-in-out infinite;
  }

  // 装饰性光晕
  .glow-spot {
    position: fixed;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255, 200, 150, 0.3) 0%, transparent 70%);
    pointer-events: none;
    z-index: 0;
  }

  .glow-1 {
    top: 15%;
    right: 20%;
    width: 200px;
    height: 200px;
    animation: glowPulse 8s ease-in-out infinite;
  }

  .glow-2 {
    bottom: 25%;
    left: 10%;
    width: 150px;
    height: 150px;
    animation: glowPulse 10s ease-in-out infinite reverse;
  }

  // 装饰性粒子
  .particles {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    pointer-events: none;
    z-index: 0;

    &::before {
      content: '';
      position: absolute;
      width: 6px;
      height: 6px;
      background: rgba(255, 210, 160, 0.5);
      border-radius: 50%;
      box-shadow: 
        100px 200px 0 -2px rgba(255, 190, 140, 0.4),
        300px 150px 0 -1px rgba(255, 200, 150, 0.5),
        500px 300px 0 -2px rgba(255, 180, 130, 0.4),
        700px 100px 0 -1px rgba(255, 220, 170, 0.5),
        900px 250px 0 -2px rgba(255, 200, 160, 0.4);
      animation: particleFloat 30s linear infinite;
    }
  }
}

.back-bar {
  max-width: 1000px;
  margin: 0 auto 28px;
  animation: slideInLeft 0.6s ease-out;

  .ant-btn {
    color: #ff6b6b;
    border-color: rgba(255, 107, 107, 0.5);
    background: rgba(255, 107, 107, 0.1);
    backdrop-filter: blur(10px);
    padding: 8px 20px;
    border-radius: 25px;
    transition: all 0.3s ease;
    font-weight: 500;
  
    &:hover {
      background: rgba(255, 107, 107, 0.2);
      border-color: #ff6b6b;
      transform: translateX(-4px);
      box-shadow: 0 4px 12px rgba(255, 107, 107, 0.3);
    }
  }
}

.comment-wrapper {
  max-width: 1000px;
  margin: 40px auto 0;
}

// 回到顶部按钮
.back-to-top {
  position: fixed;
  right: 40px;
  bottom: 60px;
  width: 50px;
  height: 50px;
  background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 6px 20px rgba(255, 107, 107, 0.4);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  z-index: 99;
  opacity: 0;
  visibility: hidden;
  transform: translateY(20px) scale(0.8);
  color: white;
  font-size: 22px;
  border: 2px solid rgba(255, 255, 255, 0.2);

  &.visible {
    opacity: 1;
    visibility: visible;
    transform: translateY(0) scale(1);
  }

  &:hover {
    transform: translateY(-4px) scale(1.05);
    box-shadow: 0 8px 28px rgba(255, 107, 107, 0.55);
    background: linear-gradient(135deg, #ff8e53 0%, #feca57 100%);
  }

  &:active {
    transform: translateY(-2px) scale(0.98);
  }
}

.article-box {
  max-width: 1000px;
  margin: 0 auto;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 48px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.3);
  transition: all 0.3s ease;
  animation: fadeInUp 0.8s ease-out;

  &:hover {
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
  }

  .article-header {
    margin-bottom: 40px;
    padding-bottom: 32px;
    border-bottom: 3px solid rgba(102, 126, 234, 0.1);

    .article-title {
      font-size: 36px;
      font-weight: bold;
      color: #333;
      margin-bottom: 20px;
      line-height: 1.3;
      background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      animation: titleFadeIn 1s ease-out;
    }

    .article-meta {
      display: flex;
      flex-direction: column;
      gap: 12px;
      color: #999;
      font-size: 14px;
    
      .author-info {
        display: flex;
        align-items: center;
              
        .ant-avatar {
          border: 2px solid rgba(255, 107, 107, 0.2);
          box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
          transition: all 0.3s ease;
                
          &:hover {
            transform: scale(1.1);
            border-color: rgba(255, 107, 107, 0.4);
            box-shadow: 0 4px 12px rgba(255, 107, 107, 0.2);
          }
        }
    
        .author-name {
          color: #ff6b6b;
          font-weight: 600;
          font-size: 15px;
          transition: all 0.3s ease;
        }
        
        &:hover .author-name {
          color: #ff8e53;
        }
      }

      .meta-tags {
        display: flex;
        align-items: center;
      }

      .tags {
        display: flex;
        gap: 8px;
        flex-wrap: wrap;
        margin-top: 12px;

        .post-tag {
          font-size: 13px;
          padding: 6px 16px;
          border-radius: 20px;
          transition: all 0.3s ease;
          border: 2px solid transparent;
          font-weight: 500;
          animation: tagSlideIn 0.5s ease-out backwards;

          &:nth-child(1) { animation-delay: 0.1s; }
          &:nth-child(2) { animation-delay: 0.15s; }
          &:nth-child(3) { animation-delay: 0.2s; }
          &:nth-child(4) { animation-delay: 0.25s; }
          &:nth-child(5) { animation-delay: 0.3s; }

          &:hover {
            transform: translateY(-2px);
            box-shadow: 0 5px 14px rgba(255, 107, 107, 0.25);
            filter: brightness(1.08);
            border-color: rgba(255, 107, 107, 0.25);
          }
        }
      }
    }
  }

  .article-content {
    line-height: 2;
    color: #4A5568; /* 学术风格深灰色 */
    font-size: 17px;
    font-weight: 300;

    :deep(h1),
    :deep(h2),
    :deep(h3),
    :deep(h4) {
      margin-top: 40px;
      margin-bottom: 20px;
      font-weight: bold;
      color: #333;
      background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      transition: all 0.3s ease;

      &:hover {
        background: linear-gradient(135deg, #ff8e53 0%, #feca57 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
      }
    }

    :deep(p) {
      margin-bottom: 16px;
      color: #4A5568; /* 学术风格深灰色 */
    }

    :deep(code) {
      background: #f0f0f0;
      padding: 3px 8px;
      border-radius: 6px;
      font-family: 'Courier New', monospace;
      color: #333;
      font-size: 0.9em;
      border: 1px solid #ddd;
      transition: all 0.3s ease;
    
      &:hover {
        background: #e0e0e0;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      }
    }

    :deep(pre.hljs) {
      background: #f8f9fa;
      padding: 20px;
      border-radius: 12px;
      overflow-x: auto;
      margin: 20px 0;
      border: 1px solid #e1e4e8;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      transition: all 0.3s ease;
      line-height: 1.6;
      font-size: 14px;
    
      &:hover {
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
        transform: translateY(-2px);
        border-color: #d1d5da;
      }
    
      code {
        background: transparent !important;
        padding: 0 !important;
        color: inherit !important;
        font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
        border: none !important;
        display: block;
        width: 100%;
      }

      // 语法高亮 - 关键词
      .hljs-keyword,
      .hljs-selector-tag,
      .hljs-literal,
      .hljs-section,
      .hljs-link {
        color: #d73a49 !important;
        font-weight: 600;
      }

      // 函数名
      .hljs-function .hljs-title,
      .hljs-title.function_ {
        color: #6f42c1 !important;
        font-weight: 600;
      }

      // 字符串
      .hljs-string,
      .hljs-doctag,
      .hljs-template-variable {
        color: #032f62 !important;
      }

      // 数字和常量
      .hljs-number,
      .hljs-symbol,
      .hljs-bullet,
      .hljs-built_in,
      .hljs-builtin-name {
        color: #005cc5 !important;
      }

      // 注释
      .hljs-comment,
      .hljs-quote {
        color: #6a737d !important;
        font-style: italic;
      }

      // 类名和类型
      .hljs-class .hljs-title,
      .hljs-type {
        color: #22863a !important;
        font-weight: 600;
      }

      // 参数和变量
      .hljs-params,
      .hljs-variable,
      .hljs-subst {
        color: #24292e !important;
      }

      // 属性和标签
      .hljs-attr,
      .hljs-attribute,
      .hljs-tag {
        color: #22863a !important;
      }

      // 操作符和标点
      .hljs-operator,
      .hljs-punctuation {
        color: #24292e !important;
      }

      // 元数据
      .hljs-meta {
        color: #6a737d !important;
      }

      // 强调文本
      .hljs-emphasis {
        font-style: italic;
      }

      .hljs-strong {
        font-weight: bold;
      }
    }

    :deep(blockquote) {
      border-left: 5px solid #4A5568; /* 学术风格深灰色 */
      padding-left: 20px;
      margin: 20px 0;
      color: #4A5568; /* 学术风格深灰色 */
      background: #f8f9fa;
      padding: 16px 20px;
      border-radius: 8px;
      font-style: italic;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
      transition: all 0.3s ease;
    
      &:hover {
        background: #e9ecef;
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
      }
    }

    :deep(img) {
      max-width: 100%;
      height: auto;
      border-radius: 12px;
      margin: 20px 0;
      box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
      transition: transform 0.3s ease;

      &:hover {
        transform: scale(1.015);
      }
    }

    // 🔥 文件链接样式
    :deep(.file-link-wrapper) {
      display: inline-flex;
      align-items: center;
      gap: 12px;
      padding: 12px 16px;
      margin: 12px 0;
      background: linear-gradient(135deg, rgba(102, 126, 234, 0.05) 0%, rgba(118, 75, 162, 0.05) 100%);
      border: 2px solid rgba(102, 126, 234, 0.15);
      border-radius: 12px;
      transition: all 0.3s ease;

      &:hover {
        background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
        border-color: rgba(102, 126, 234, 0.3);
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.15);
        transform: translateY(-2px);
      }

      .file-link {
        display: flex;
        align-items: center;
        gap: 8px;
        text-decoration: none;
        color: #4a5568;
        font-weight: 500;
        flex: 1;

        .file-icon {
          font-size: 24px;
          line-height: 1;
        }

        .file-name {
          font-size: 15px;
          word-break: break-all;
        }

        &:hover {
          color: #667eea;
        }
      }

      .file-actions {
        display: flex;
        gap: 8px;

        .file-action-btn {
          padding: 6px 12px;
          border: 1px solid rgba(102, 126, 234, 0.3);
          background: white;
          border-radius: 8px;
          font-size: 13px;
          cursor: pointer;
          transition: all 0.3s ease;
          white-space: nowrap;

          &.preview-btn {
            &:hover {
              background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
              color: white;
              border-color: transparent;
              transform: translateY(-1px);
              box-shadow: 0 4px 8px rgba(102, 126, 234, 0.3);
            }
          }

          &.download-btn {
            &:hover {
              background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
              color: white;
              border-color: transparent;
              transform: translateY(-1px);
              box-shadow: 0 4px 8px rgba(255, 107, 107, 0.3);
            }
          }
        }
      }
    }

    :deep(ul),
    :deep(ol) {
      margin-bottom: 16px;
      padding-left: 24px;
    }

    :deep(li) {
      margin-bottom: 8px;
    }

    // 🔥 表格样式优化 - 符合人们常见的阅读习惯
    :deep(table) {
      width: 100%;
      border-collapse: collapse;
      margin: 24px 0;
      background: white;
      border-radius: 10px;
      overflow: hidden;
      box-shadow: 0 3px 12px rgba(0, 0, 0, 0.1);
      font-size: 15px;
      display: table;
      table-layout: auto;

      thead {
        background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
        
        tr {
          th {
            padding: 14px 18px;
            text-align: left;
            font-weight: 600;
            color: #2d3748;
            border-bottom: 2px solid #dee2e6;
            white-space: nowrap;
            letter-spacing: 0.3px;
          }
        }
      }

      tbody {
        tr {
          transition: all 0.25s ease;
          
          &:nth-child(even) {
            background-color: #fafbfc;
          }
          
          &:hover {
            background-color: #f0f7ff;
            transform: scale(1.008);
            box-shadow: 0 2px 8px rgba(102, 126, 234, 0.1);
          }
          
          td {
            padding: 14px 18px;
            border-bottom: 1px solid #e9ecef;
            color: #4a5568;
            line-height: 1.7;
            vertical-align: top;
          }
          
          &:last-child td {
            border-bottom: none;
          }
        }
      }
    }
  }

  .article-footer {
    margin-top: 48px;
    padding-top: 32px;
    border-top: 3px solid rgba(74, 85, 104, 0.1); /* 学术风格深灰色 */
    animation: fadeIn 1s ease-out 0.3s backwards;

    .interaction-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 20px;

      .action-buttons {
        display: flex;
        gap: 16px;

        .action-btn {
          display: flex;
          align-items: center;
          gap: 8px;
          padding: 12px 28px;
          border-radius: 50px;
          border: 2px solid rgba(255, 107, 107, 0.2);
          background: linear-gradient(135deg, rgba(255, 255, 255, 0.95) 0%, rgba(255, 245, 240, 0.9) 100%);
          cursor: pointer;
          transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
          font-size: 15px;
          font-weight: 500;
          color: #666;
          box-shadow: 0 4px 12px rgba(255, 107, 107, 0.1);
          position: relative;
          overflow: hidden;

          &::before {
            content: '';
            position: absolute;
            top: 0;
            left: -100%;
            width: 100%;
            height: 100%;
            background: linear-gradient(
              90deg,
              transparent,
              rgba(255, 255, 255, 0.6),
              transparent
            );
            transition: left 0.5s ease;
          }

          &:hover {
            transform: translateY(-2px);
            box-shadow: 0 6px 18px rgba(255, 107, 107, 0.2);
            border-color: rgba(255, 107, 107, 0.3);

            &::before {
              left: 100%;
            }
          }

          .btn-icon {
            display: flex;
            align-items: center;
            justify-content: center;
            transition: transform 0.3s ease;
          }

          .btn-text {
            display: flex;
            flex-direction: column;
            align-items: center;
            gap: 2px;

            .count {
              font-size: 16px;
              font-weight: bold;
              color: #333;
            }

            .label {
              font-size: 12px;
              color: #999;
            }
          }

          // 点赞按钮特殊样式
          &.like-btn {
            &.active {
              background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
              border-color: transparent;
              color: white;
              box-shadow: 0 6px 20px rgba(255, 107, 107, 0.4);

              .btn-text {
                .count,
                .label {
                  color: white;
                }
              }

              .btn-icon {
                animation: heartBeat 0.6s ease-in-out;
              }

              .heart-particle {
                position: absolute;
                top: -50%;
                left: 50%;
                transform: translateX(-50%);
                font-size: 24px;
                color: #ff4757;
                animation: heartFloat 1s ease-out forwards;
                pointer-events: none;
              }
            }

            &.animating {
              .btn-icon {
                animation: likeShake 0.4s ease-in-out;
              }
            }
          }

          // 分享按钮特殊样式
          &.share-btn {
            &:hover {
              background: linear-gradient(135deg, rgba(102, 126, 234, 0.08) 0%, rgba(102, 126, 234, 0.12) 100%);
              border-color: rgba(102, 126, 234, 0.3);
            }
          }
        }
      }

      .share-stats {
        display: flex;
        align-items: center;
        gap: 16px;
        color: #999;
        font-size: 14px;

        .stat-item {
          display: flex;
          align-items: center;
          gap: 4px;
        }

        .stat-divider {
          color: rgba(0, 0, 0, 0.1);
        }
      }
    }
  }
}

// 渐变背景动画
@keyframes gradientShift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

// 淡入动画
@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

// 淡入上浮动画
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 左侧滑入动画
@keyframes slideInLeft {
  from {
    opacity: 0;
    transform: translateX(-30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

// 标题淡入动画
@keyframes titleFadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 作者名字发光效果
@keyframes authorGlow {
  0%, 100% { text-shadow: 0 0 4px rgba(255, 107, 107, 0.3); }
  50% { text-shadow: 0 0 8px rgba(255, 142, 83, 0.5); }
}

// 文章卡片光晕
@keyframes articleGlow {
  0%, 100% { box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15); }
  50% { box-shadow: 0 16px 48px rgba(255, 107, 107, 0.2); }
}

// 标签滑入动画
@keyframes tagSlideIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 叶子漂浮动画 1
@keyframes leafFloat1 {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg);
  }
  25% {
    transform: translate(50px, -30px) rotate(90deg);
  }
  50% {
    transform: translate(-30px, 50px) rotate(180deg);
  }
  75% {
    transform: translate(40px, 20px) rotate(270deg);
  }
}

// 叶子漂浮动画 2
@keyframes leafFloat2 {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg);
  }
  20% {
    transform: translate(-60px, -40px) rotate(-90deg);
  }
  40% {
    transform: translate(30px, -60px) rotate(-180deg);
  }
  60% {
    transform: translate(-40px, 40px) rotate(-270deg);
  }
  80% {
    transform: translate(50px, 30px) rotate(-360deg);
  }
}

// 叶子漂浮动画 3
@keyframes leafFloat3 {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg);
  }
  33% {
    transform: translate(-40px, -50px) rotate(120deg);
  }
  66% {
    transform: translate(60px, -30px) rotate(240deg);
  }
}

// 光晕脉动动画
@keyframes glowPulse {
  0%, 100% {
    opacity: 0.3;
    transform: scale(1);
  }
  50% {
    opacity: 0.5;
    transform: scale(1.1);
  }
}

// 粒子漂浮动画
@keyframes particleFloat {
  0% {
    transform: translateY(0) translateX(0);
    opacity: 0;
  }
  10% {
    opacity: 1;
  }
  90% {
    opacity: 1;
  }
  100% {
    transform: translateY(-100vh) translateX(50px);
    opacity: 0;
  }
}

// 心跳动画
@keyframes heartBeat {
  0%, 100% {
    transform: scale(1);
  }
  25% {
    transform: scale(1.3);
  }
  50% {
    transform: scale(1);
  }
  75% {
    transform: scale(1.15);
  }
}

// 爱心漂浮动画
@keyframes heartFloat {
  0% {
    top: -50%;
    opacity: 1;
    transform: translateX(-50%) scale(0.5);
  }
  100% {
    top: -150%;
    opacity: 0;
    transform: translateX(-50%) scale(1.5);
  }
}

// 点赞抖动动画
@keyframes likeShake {
  0%, 100% {
    transform: rotate(0deg);
  }
  25% {
    transform: rotate(-15deg);
  }
  50% {
    transform: rotate(15deg);
  }
  75% {
    transform: rotate(-8deg);
  }
}

// 分享弹窗样式
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  animation: overlayFadeIn 0.3s ease-out;

  .share-modal {
    background: white;
    border-radius: 20px;
    padding: 32px;
    min-width: 420px;
    max-width: 90vw;
    box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
    animation: modalSlideIn 0.4s cubic-bezier(0.4, 0, 0.2, 1);

    .modal-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 24px;
      padding-bottom: 16px;
      border-bottom: 2px solid rgba(0, 0, 0, 0.05);

      h3 {
        font-size: 20px;
        font-weight: bold;
        color: #333;
        margin: 0;
      }

      .close-btn {
        width: 32px;
        height: 32px;
        border-radius: 50%;
        border: none;
        background: transparent;
        cursor: pointer;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 18px;
        color: #999;
        transition: all 0.3s ease;

        &:hover {
          background: rgba(0, 0, 0, 0.05);
          color: #333;
          transform: rotate(90deg);
        }
      }
    }

    .modal-body {
      .share-options {
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: 16px;
        margin-bottom: 24px;

        .share-option {
          display: flex;
          flex-direction: column;
          align-items: center;
          gap: 12px;
          padding: 20px;
          border: 2px solid rgba(0, 0, 0, 0.08);
          border-radius: 16px;
          background: linear-gradient(135deg, rgba(255, 255, 255, 0.95) 0%, rgba(250, 250, 250, 0.9) 100%);
          cursor: pointer;
          transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

          &:hover {
            transform: translateY(-4px);
            box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
            border-color: transparent;
          }

          .option-icon {
            width: 48px;
            height: 48px;
            border-radius: 12px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 24px;
            color: white;
            transition: transform 0.3s ease;

            &.copy {
              background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            }

            &.qq {
              background: linear-gradient(135deg, #12b7f5 0%, #0099ff 100%);
            }

            &.weibo {
              background: linear-gradient(135deg, #e6162d 0%, #ff4d4f 100%);
            }
          }

          .option-label {
            font-size: 14px;
            color: #666;
            font-weight: 500;
          }
        }
      }

      .article-preview {
        padding: 20px;
        background: linear-gradient(135deg, rgba(255, 107, 107, 0.05) 0%, rgba(255, 142, 83, 0.05) 100%);
        border-radius: 12px;
        border-left: 4px solid rgba(255, 107, 107, 0.3);

        .preview-title {
          font-size: 15px;
          font-weight: 600;
          color: #333;
          margin-bottom: 12px;
          line-height: 1.5;
        }

        .preview-url {
          font-size: 13px;
          color: #999;
          word-break: break-all;
          line-height: 1.6;
        }
      }
    }
  }
}

// 弹窗淡入动画
@keyframes overlayFadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

// 弹窗滑入动画
@keyframes modalSlideIn {
  from {
    opacity: 0;
    transform: translateY(-30px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>
