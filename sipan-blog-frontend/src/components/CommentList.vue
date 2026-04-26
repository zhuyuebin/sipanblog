<template>
  <div class="comment-section">
    <h3 class="section-title">
      <message-outlined /> {{ total }} 条评论
    </h3>

    <!-- 发表评论表单 -->
    <div class="post-comment-form" v-if="userStore.isLoggedIn()">
      <a-textarea
        v-model:value="commentContent"
        placeholder="写下你的评论，和大家一起交流吧~"
        :rows="4"
        class="comment-input"
      />
      <div class="form-actions">
        <div class="form-buttons">
          <a-button type="primary" @click="handlePostComment" :loading="posting" size="large">
            发表评论
          </a-button>
          <span class="tip-text">文明评论，理性表达</span>
        </div>
      </div>
    </div>

    <!-- 未登录提示 -->
    <div class="login-tip" v-else>
      <p>登录后才可以发表评论哦~</p>
      <a-button type="primary" @click="$router.push('/login')">
        立即登录
      </a-button>
    </div>

    <!-- 评论列表 -->
    <div class="comment-list-wrapper">
      <CommentTreeItem
        v-if="comments.length > 0"
        :comments="comments"
        :depth="0"
        :post-id="postId"
        :all-comments="allComments"
        @reply="handleSubmitReply"
        @delete="handleDelete"
        @report="handleReport"
      />
      
      <!-- 空状态 -->
      <a-empty v-else description="暂无评论，快来抢沙发吧~" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { MessageOutlined } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { getComments, createComment, replyComment, reportComment, deleteComment } from '@/api/comment'
import CommentTreeItem from './CommentTreeItem.vue'

const props = defineProps({
  postId: {
    type: String,
    required: true,
  },
})

const emit = defineEmits(['comment-change'])

const userStore = useUserStore()

// 评论数据
const comments = ref([])
const allComments = ref([]) // 存储所有评论，用于查找回复关系
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const posting = ref(false)
const commentContent = ref('')

// 获取评论列表
const fetchComments = async () => {
  try {
    const res = await getComments({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      postId: props.postId,
    })
    
    if (res.code === 200) {
      const allCommentsData = res.data.records || []
      total.value = res.data.total || 0
      
      // 保存所有评论数据（用于查找回复关系）
      allComments.value = collectAllComments(allCommentsData)
      
      // 只展示顶级评论（有树形结构的）
      comments.value = allCommentsData.filter(c => !c.parentId || c.parentId === null)
      
      console.log('加载评论成功:', comments.value.length, '条顶级评论', allComments.value.length, '总评论')
    }
  } catch (error) {
    console.error('加载评论失败:', error)
    message.error('加载评论失败')
  }
}

// 递归收集所有评论（包括子评论）
const collectAllComments = (commentList) => {
  let result = []
  for (const comment of commentList) {
    result.push(comment)
    if (comment.replies && comment.replies.length > 0) {
      result = result.concat(collectAllComments(comment.replies))
    }
  }
  return result
}

// 发表评论
const handlePostComment = async () => {
  if (!commentContent.value.trim()) {
    message.warning('请输入评论内容')
    return
  }

  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }

  posting.value = true
  try {
    await createComment({
      postId: props.postId,
      content: commentContent.value,
      parentId: null,
      replyUserId: null,
    })
    
    message.success('评论成功，等待审核后显示')
    commentContent.value = ''
    fetchComments()
    // 通知父组件更新博文数据
    emit('comment-change', { increment: true })
  } catch (error) {
    console.error('发表评论失败:', error)
    message.error('发表评论失败：' + (error.message || '未知错误'))
  } finally {
    posting.value = false
  }
}

// 提交回复（从子组件传递上来）
const handleSubmitReply = async ({ parentId, content }) => {
  try {
    await replyComment(parentId, content)
    fetchComments() // 刷新评论列表
    // 通知父组件更新博文数据
    emit('comment-change', { increment: true })
  } catch (error) {
    console.error('回复评论失败:', error)
    throw error // 向上传递错误
  }
}

// 举报评论
const handleReport = async (comment) => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }

  try {
    await reportComment(comment.id, '内容不当')
    message.success('举报成功，管理员将尽快处理')
  } catch (error) {
    console.error('举报评论失败:', error)
    if (error.response?.data?.message?.includes('已经举报过')) {
      message.warning('您已经举报过该评论，请勿重复举报')
    } else {
      message.error('举报失败：' + (error.message || '未知错误'))
    }
  }
}

// 删除评论
const handleDelete = async (comment) => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }

  try {
    await deleteComment(comment.id)
    message.success('删除成功')
    fetchComments()
    // 通知父组件更新博文数据（减少评论数）
    emit('comment-change', { decrement: true })
  } catch (error) {
    console.error('删除评论失败:', error)
    message.error('删除失败：' + (error.message || '未知错误'))
  }
}

onMounted(() => {
  fetchComments()
})
</script>

<style lang="less" scoped>
.comment-section {
  margin-top: 40px;
  padding-top: 24px;
  border-top: 2px solid #f0f0f0;
  width: 100%;

  .section-title {
    font-size: 20px;
    font-weight: bold;
    color: #333;
    margin-bottom: 24px;
    display: flex;
    align-items: center;
    gap: 8px;
  }
}

.post-comment-form {
  margin-bottom: 32px;
  width: 100%;
  
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 24px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.15);

  .comment-input {
    width: 100% !important;
    border-radius: 8px !important;
    border: none !important;
    background-color: rgba(255, 255, 255, 0.95) !important;
    font-size: 14px !important;
    
    &:focus {
      box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.5);
    }
  }

  .form-actions {
    margin-top: 16px;
    
    .form-buttons {
      display: flex;
      align-items: center;
      gap: 12px;
      
      .tip-text {
        font-size: 12px;
        color: rgba(255, 255, 255, 0.8);
      }
    }
  }
}

.login-tip {
  text-align: center;
  padding: 48px 24px;
  background: #fafafa;
  border-radius: 12px;
  margin-bottom: 24px;

  p {
    font-size: 14px;
    color: #666;
    margin-bottom: 16px;
  }
}

.comment-list-wrapper {
  width: 100%;
  background-color: #f5f5f5; // 灰色背景突出父评论卡片
  padding: 20px;
  border-radius: 8px;
}
</style>
