<template>
  <div class="comment-tree">
    <div
      v-for="comment in comments"
      :key="comment.id"
      class="comment-node"
    >
      <!-- 评论内容 -->
      <div class="comment-body">
        <div class="comment-avatar">
          <a-avatar :size="avatarSize" style="background-color: #667eea; overflow: hidden;">
            <template #icon>
              <img v-if="comment.avatar" :src="comment.avatar" alt="avatar" style="width: 100%; height: 100%; object-fit: cover; display: block;" />
              <span v-else>{{ getUserName(comment).charAt(0) }}</span>
            </template>
          </a-avatar>
        </div>
        
        <div class="comment-main">
          <div class="comment-header">
            <span class="user-name">{{ getUserName(comment) }}</span>
            <!-- 显示回复关系：谁向谁回复 -->
            <template v-if="comment.parentId && comment.replyUserId">
              <span class="reply-indicator">
                回复 <span class="reply-to-user">@{{ getReplyUserName(comment) }}</span>
              </span>
            </template>
          </div>
          
          <div class="comment-text">{{ comment.content }}</div>
          
          <div class="comment-footer">
            <div class="comment-actions">
              <!-- 点赞按钮 -->
              <a-button type="link" size="small" class="action-btn like-btn" @click="handleLike(comment)" :class="{ 'liked': comment.isLiked }">
                <component :is="comment.isLiked ? LikeFilled : LikeOutlined" /> 
                <span class="like-count">{{ comment.likeCount || 0 }}</span>
              </a-button>
              
              <a-button type="link" size="small" class="action-btn" @click="handleReply(comment)">
                <message-outlined /> 回复
              </a-button>
              
              <a-popconfirm
                v-if="isOwnComment(comment)"
                title="确定要删除这条评论吗？"
                ok-text="确定"
                cancel-text="取消"
                @confirm="handleDelete(comment)"
              >
                <a-button type="link" size="small" class="action-btn" danger>
                  <delete-outlined /> 删除
                </a-button>
              </a-popconfirm>
              
              <a-popconfirm
                title="确定要举报这条评论吗？"
                ok-text="确定"
                cancel-text="取消"
                @confirm="handleReport(comment)"
              >
                <a-button type="link" size="small" class="action-btn" danger>
                  <warning-outlined /> 举报
                </a-button>
              </a-popconfirm>
            </div>
            
            <span class="comment-time">{{ formatDate(comment.createTime) }}</span>
          </div>
          
          <!-- 回复输入框 -->
          <div v-if="showReplyInput && replyingCommentId === comment.id" class="reply-editor">
            <a-textarea
              ref="replyInputRef"
              v-model:value="replyContent"
              placeholder="写下你的回复..."
              :rows="3"
              class="reply-textarea"
              @pressEnter="submitReply"
            />
            <div class="reply-buttons">
              <a-button type="primary" size="small" @click="submitReply" :loading="submitting">
                提交
              </a-button>
              <a-button size="small" @click="cancelReply">
                取消
              </a-button>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 递归展示子评论 - 只在 depth=0 时展示（即只展示父评论的所有回复） -->
      <div v-if="comment.replies && comment.replies.length > 0 && depth === 0" class="replies-container">
        <!-- 平铺展示所有子孙评论，不递归嵌套 -->
        <div
          v-for="reply in getAllDescendantComments(comment)"
          :key="reply.id"
          class="reply-item"
        >
          <div class="comment-body">
            <div class="comment-avatar">
              <a-avatar :size="avatarSize" style="background-color: #667eea; overflow: hidden;">
                <template #icon>
                  <img v-if="reply.avatar" :src="reply.avatar" alt="avatar" style="width: 100%; height: 100%; object-fit: cover; display: block;" />
                  <span v-else>{{ getUserName(reply).charAt(0) }}</span>
                </template>
              </a-avatar>
            </div>
            
            <div class="comment-main">
              <div class="comment-header">
                <span class="user-name">{{ getUserName(reply) }}</span>
                <!-- 显示回复关系 -->
                <template v-if="reply.replyUserId">
                  <span class="reply-indicator">
                    回复 <span class="reply-to-user">@{{ getReplyUserName(reply) }}</span>
                  </span>
                </template>
              </div>
              
              <div class="comment-text">{{ reply.content }}</div>
              
              <div class="comment-footer">
                <div class="comment-actions">
                  <!-- 点赞按钮 -->
                  <a-button type="link" size="small" class="action-btn like-btn" @click="handleLike(reply)" :class="{ 'liked': reply.isLiked }">
                    <component :is="reply.isLiked ? LikeFilled : LikeOutlined" /> 
                    <span class="like-count">{{ reply.likeCount || 0 }}</span>
                  </a-button>
                  
                  <a-button type="link" size="small" class="action-btn" @click="handleReply(reply)">
                    <message-outlined /> 回复
                  </a-button>
                  
                  <a-popconfirm
                    v-if="isOwnComment(reply)"
                    title="确定要删除这条评论吗？"
                    ok-text="确定"
                    cancel-text="取消"
                    @confirm="() => handleDelete(reply)"
                  >
                    <a-button type="link" size="small" class="action-btn" danger>
                      <delete-outlined /> 删除
                    </a-button>
                  </a-popconfirm>
                  
                  <a-popconfirm
                    title="确定要举报这条评论吗？"
                    ok-text="确定"
                    cancel-text="取消"
                    @confirm="() => handleReport(reply)"
                  >
                    <a-button type="link" size="small" class="action-btn" danger>
                      <warning-outlined /> 举报
                    </a-button>
                  </a-popconfirm>
                </div>
                
                <span class="comment-time">{{ formatDate(reply.createTime) }}</span>
              </div>
              
              <!-- 回复输入框 -->
              <div v-if="showReplyInput && replyingCommentId === reply.id" class="reply-editor">
                <a-textarea
                  ref="replyInputRef"
                  v-model:value="replyContent"
                  placeholder="写下你的回复..."
                  :rows="3"
                  class="reply-textarea"
                  @pressEnter="submitReply"
                />
                <div class="reply-buttons">
                  <a-button type="primary" size="small" @click="submitReply" :loading="submitting">
                    提交
                  </a-button>
                  <a-button size="small" @click="cancelReply">
                    取消
                  </a-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { message } from 'ant-design-vue'
import { MessageOutlined, DeleteOutlined, WarningOutlined, LikeOutlined, LikeFilled } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { toggleCommentLike, checkIsCommentLiked } from '@/api/comment'

const props = defineProps({
  comments: {
    type: Array,
    default: () => [],
  },
  depth: {
    type: Number,
    default: 0,
  },
  parentId: {
    type: String,
    default: null,
  },
  postId: {
    type: String,
    required: true,
  },
  avatarSize: {
    type: Number,
    default: 40,
  },
  // 接收所有评论数据，用于查找回复的用户名
  allComments: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['reply', 'delete', 'report'])

const userStore = useUserStore()
const replyContent = ref('')
const replyingCommentId = ref(null)
const currentReplyComment = ref(null)
const submitting = ref(false)

// 判断是否是根节点
const isRoot = computed(() => props.depth === 0)

// 获取头像背景色（根据评论 ID 生成固定颜色）
const getAvatarColor = (commentId) => {
  const colors = ['#667eea', '#764ba2', '#9c88ff', '#f093fb', '#4facfe', '#43e97b', '#fa709a', '#fee140']
  if (!commentId) return colors[0]
  
  // 使用 ID 的哈希值选择固定颜色
  let hash = 0
  for (let i = 0; i < commentId.length; i++) {
    hash = ((hash << 5) - hash) + commentId.charCodeAt(i)
    hash = hash & hash
  }
  return colors[Math.abs(hash) % colors.length]
}

// 获取用户名称
const getUserName = (comment) => {
  return comment.nickname || comment.username || comment.authorName || '匿名用户'
}

// 获取被回复的用户名称
const getReplyUserName = (comment) => {
  if (!comment.replyUserId) return '用户'
  
  // 从所有评论中查找回复的用户
  const repliedUserComment = props.allComments.find(c => c.userId === comment.replyUserId)
  if (repliedUserComment) {
    return getUserName(repliedUserComment)
  }
  
  // 如果没有找到，尝试从当前评论列表中查找
  const foundInCurrent = props.comments.find(c => c.userId === comment.replyUserId)
  if (foundInCurrent) {
    return getUserName(foundInCurrent)
  }
  
  return '用户'
}

// 递归获取所有子孙评论（扁平化）
const getAllDescendantComments = (comment) => {
  let result = []
  if (comment.replies && comment.replies.length > 0) {
    for (const reply of comment.replies) {
      result.push(reply)
      // 递归获取该回复的子评论
      result = result.concat(getAllDescendantComments(reply))
    }
  }
  return result
}

// 格式化时间
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour
  
  if (diff < minute) {
    return '刚刚'
  } else if (diff < hour) {
    return Math.floor(diff / minute) + '分钟前'
  } else if (diff < day) {
    return Math.floor(diff / hour) + '小时前'
  } else {
    return Math.floor(diff / day) + '天前'
  }
}

// 判断是否是自己发的评论
const isOwnComment = (comment) => {
  if (!userStore.isLoggedIn()) return false
  const currentUser = userStore.getUserInfo()
  return comment.userId === currentUser?.userId
}

// 显示回复输入框
const showReplyInput = computed(() => {
  return replyingCommentId.value !== null
})

// 处理回复点击
const handleReply = (comment) => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }
  
  replyingCommentId.value = comment.id
  currentReplyComment.value = comment
  replyContent.value = ''
}

// 取消回复
const cancelReply = () => {
  replyingCommentId.value = null
  currentReplyComment.value = null
  replyContent.value = ''
}

// 提交回复
const submitReply = async () => {
  if (!replyContent.value.trim()) {
    message.warning('请输入回复内容')
    return
  }
  
  submitting.value = true
  try {
    await emit('reply', {
      parentId: currentReplyComment.value.id,
      content: replyContent.value,
    })
    
    message.success('回复成功')
    cancelReply()
  } catch (error) {
    console.error('回复失败:', error)
  } finally {
    submitting.value = false
  }
}

// 删除评论
const handleDelete = (comment) => {
  emit('delete', comment)
}

// 举报评论
const handleReport = (comment) => {
  emit('report', comment)
}

// 处理点赞
const handleLike = async (comment) => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }
  
  if (comment.liking) return // 防止重复点击
  
  try {
    comment.liking = true
    const res = await toggleCommentLike(comment.id)
    
    if (res.code === 200) {
      // 更新点赞状态和数量
      comment.isLiked = res.data.liked
      comment.likeCount = res.data.totalLikes
      
      // 显示提示信息
      message.success(res.data.message)
    } else if (res.code === 401) {
      message.warning('登录已过期，请重新登录')
    } else {
      message.error(res.message || '点赞失败，请重试')
    }
  } catch (error) {
    console.error('点赞失败:', error)
    if (error.response?.status !== 401) {
      message.error('点赞失败，请重试')
    }
  } finally {
    comment.liking = false
  }
}

// 检查评论的点赞状态
const checkCommentLikeStatus = async (comment) => {
  if (!userStore.isLoggedIn()) return
  
  try {
    const res = await checkIsCommentLiked(comment.id)
    if (res.code === 200) {
      comment.isLiked = res.data
    }
  } catch (error) {
    console.log('检查评论点赞状态失败:', error)
  }
}

// 递归初始化评论的点赞状态
const initCommentLikeStatus = (comment) => {
  // 保存原有的 likeCount（如果已经在前端更新过）
  const originalLikeCount = comment.likeCount
  
  // 初始化点赞相关字段
  if (!comment.hasOwnProperty('isLiked')) {
    comment.isLiked = false
  }
  if (!comment.hasOwnProperty('liking')) {
    comment.liking = false
  }
  // 确保 likeCount 有值（使用后端返回的值，如果没有则默认为 0）
  comment.likeCount = comment.likeCount || 0
  
  console.log(`初始化评论 ${comment.id} 的点赞状态:`, {
    likeCount: comment.likeCount,
    isLiked: comment.isLiked,
    hasOriginalLikeCount: originalLikeCount !== undefined && originalLikeCount !== null
  })
  
  // 检查点赞状态
  checkCommentLikeStatus(comment)
  
  // 递归处理子评论
  if (comment.replies && comment.replies.length > 0) {
    comment.replies.forEach(reply => {
      initCommentLikeStatus(reply)
    })
  }
}

// 初始化时检查所有评论的点赞状态
const initLikeStatus = () => {
  try {
    if (!props.comments || props.comments.length === 0) return
    
    // 递归初始化每个顶级评论及其所有子评论
    props.comments.forEach(comment => {
      initCommentLikeStatus(comment)
    })
  } catch (error) {
    console.error('初始化点赞状态失败:', error)
  }
}

// 在组件挂载时初始化点赞状态
onMounted(() => {
  initLikeStatus()
})

// 监听评论数据变化，重新初始化点赞状态
watch(() => props.comments, (newComments) => {
  console.log('评论数据更新，重新初始化点赞状态', newComments?.length || 0, '条评论')
  // 延迟一下确保 DOM 更新完成
  setTimeout(() => {
    initLikeStatus()
  }, 100)
}, { deep: true })

// 向上传递事件
const handleReplyClick = (data) => {
  emit('reply', data)
}

const handleDeleteClick = (comment) => {
  emit('delete', comment)
}

const handleReportClick = (comment) => {
  emit('report', comment)
}
</script>

<style lang="less" scoped>
.comment-tree {
  width: 100%;
}

.comment-node {
  // 父评论之间增加间距和视觉区分
  margin-bottom: 24px;
  padding: 16px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border: 1px solid #f0f0f0;
}

.comment-body {
  display: flex;
  gap: 12px;
  padding: 0; // 移除 padding
}

.comment-avatar {
  flex-shrink: 0;
}

.comment-main {
  flex: 1;
  min-width: 0;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  flex-wrap: wrap;
  
  .user-name {
    font-weight: 600;
    color: #333;
    font-size: 14px;
  }
  
  .reply-indicator {
    font-size: 12px;
    color: #999;
    font-weight: normal;
    background-color: #f5f5f5;
    padding: 2px 8px;
    border-radius: 10px;
    
    .reply-to-user {
      color: #667eea;
      font-weight: 500;
    }
  }
}

.comment-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
  
  .comment-actions {
    display: flex;
    gap: 8px;
    
    .action-btn {
      padding: 4px 8px;
      font-size: 12px;
      height: auto;
      color: #666;
      transition: color 0.2s ease;
      
      &:hover {
        color: #667eea;
      }
      
      &.like-btn {
        display: flex;
        align-items: center;
        gap: 4px;
        
        .like-count {
          font-size: 12px;
          margin-left: 2px;
        }
        
        &.liked {
          color: #ff4d4f;
          
          &:hover {
            color: #ff7875;
          }
        }
      }
    }
  }
  
  .comment-time {
    font-size: 12px;
    color: #999;
    white-space: nowrap;
    margin-left: 16px;
  }
}

.comment-text {
  font-size: 14px;
  line-height: 1.6;
  color: #333;
  margin-bottom: 8px;
  word-break: break-word;
  white-space: pre-wrap; // 保留换行符
}

.comment-actions {
  display: flex;
  gap: 8px;
  
  .action-btn {
    padding: 4px 8px;
    font-size: 12px;
    height: auto;
    color: #666;
    transition: color 0.2s ease;
    
    &:hover {
      color: #667eea;
    }
  }
}

.reply-editor {
  margin-top: 12px;
  
  .reply-textarea {
    border-radius: 8px !important;
    border-color: #e8e8e8 !important;
    
    &:focus {
      border-color: #667eea !important;
      box-shadow: 0 0 0 2px rgba(102, 126, 234, 0.1);
    }
  }
  
  .reply-buttons {
    display: flex;
    gap: 8px;
    margin-top: 8px;
    justify-content: flex-end;
  }
}

.replies-container {
  // 所有子评论在同一级展示，固定缩进
  margin-top: 16px;
  margin-left: 48px; // 固定的缩进距离，表示从属于父评论
  padding: 16px;
  background-color: #fafafa; // 浅灰色背景区分
  border-radius: 8px;
  border-left: 3px solid #667eea; // 左侧蓝色边框表示从属关系
}

.reply-item {
  // 每个回复之间的间距
  margin-bottom: 16px;
  
  &:last-child {
    margin-bottom: 0;
  }
}
</style>
