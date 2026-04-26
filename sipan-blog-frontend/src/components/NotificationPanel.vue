ka'pian<template>
  <div class="notification-panel">
    <div v-if="notifications.length === 0" class="empty-state">
      <a-empty description="暂无新消息" :image="simpleImage" />
    </div>

    <a-list
      v-else
      :data-source="notifications"
      :loading="loading"
      size="small"
    >
      <template #renderItem="{ item }">
        <a-list-item
          :class="['notification-item', { unread: !item.isRead }]"
          @click="handleViewNotification(item)"
        >
          <a-list-item-meta>
            <template #title>
              <div class="notification-title">
                {{ item.title }}
                <a-badge dot v-if="!item.isRead" style="margin-left: 8px" />
              </div>
            </template>
            <template #description>
              <div class="notification-content">{{ item.content }}</div>
              <div class="notification-time">{{ formatDate(item.createTime) }}</div>
            </template>
          </a-list-item-meta>
          <template #actions>
            <a-button type="link" size="small" @click.stop="handleDelete(item.id)">
              删除
            </a-button>
          </template>
        </a-list-item>
      </template>
    </a-list>

    <div v-if="notifications.length > 0" class="panel-actions">
      <a-button type="link" block @click="handleReadAll">全部已读</a-button>
    </div>

    <!-- 通知详情对话框 -->
    <a-modal
      v-model:open="visible"
      :title="selectedNotification?.title || '通知详情'"
      width="600px"
      :footer="null"
      @cancel="closeModal"
    >
      <div class="notification-detail">
        <div class="detail-header">
          <a-tag color="blue" v-if="selectedNotification?.type === 'system'">系统通知</a-tag>
          <a-tag color="green" v-else-if="selectedNotification?.type === 'comment'">评论通知</a-tag>
          <a-tag color="blue" v-else-if="selectedNotification?.type === 'audit'">审核通知</a-tag>
          <span class="detail-time">{{ formatFullDate(selectedNotification?.createTime) }}</span>
        </div>
        <div class="detail-content">
          {{ selectedNotification?.content }}
        </div>
        <div v-if="selectedNotification?.relatedUrl" class="detail-action">
          <a-button type="primary" @click="handleGoTo(selectedNotification.relatedUrl)">
            查看详情
          </a-button>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { Empty } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getNotifications, markAsRead, readAll, deleteNotification } from '@/api/notification'

const userStore = useUserStore()
const router = useRouter()
const notifications = ref([])
const loading = ref(false)
const simpleImage = Empty.PRESENTED_IMAGE_SIMPLE

// 对话框相关
const visible = ref(false)
const selectedNotification = ref(null)

// 获取通知列表
const fetchNotifications = async () => {
  // 未登录用户不加载通知
  if (!userStore.isLoggedIn()) {
    return
  }
  
  loading.value = true
  try {
    const res = await getNotifications({ page: 1, size: 5 })
    if (res.code === 200) {
      notifications.value = res.data || []
    }
  } catch (error) {
    console.warn('获取通知列表失败:', error)
  } finally {
    loading.value = false
  }
}

// 查看通知
const handleViewNotification = async (item) => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录查看详情')
    return
  }
  
  if (!item.isRead) {
    try {
      await markAsRead(item.id)
      item.isRead = true
      // 触发父组件更新未读数
      emit('update-unread')
    } catch (error) {
      console.error('标记已读失败:', error)
    }
  }
  
  // 如果是实名认证审核通知，刷新用户信息
  if (item.type === 'audit' && (item.title.includes('实名认证') || item.content.includes('实名认证'))) {
    try {
      await userStore.fetchUserInfo()
      console.log('收到实名审核通知，已刷新用户信息:', userStore.userInfo)
      
      // 如果审核通过，显示祝贺消息
      if (item.title.includes('通过')) {
        message.success('🎉 恭喜您已通过实名认证！')
      } else if (item.title.includes('未通过')) {
        message.warning('⚠️ 实名认证未通过，请重新提交申请')
      }
    } catch (error) {
      console.error('刷新用户信息失败:', error)
    }
  }
  
  // 显示对话框
  selectedNotification.value = item
  visible.value = true
}

// 关闭对话框
const closeModal = () => {
  visible.value = false
  selectedNotification.value = null
}

// 跳转到相关页面
const handleGoTo = (url) => {
  if (url) {
    router.push(url)
    closeModal()
  }
}

// 全部已读
const handleReadAll = async () => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }
  
  try {
    await readAll()
    notifications.value.forEach((item) => {
      item.isRead = true
    })
    message.success('全部标记为已读')
    
    // 触发父组件更新未读数
    emit('update-unread')
  } catch (error) {
    console.error('全部已读失败:', error)
  }
}

// 删除通知
const handleDelete = async (id) => {
  if (!userStore.isLoggedIn()) {
    message.warning('请先登录')
    return
  }
  
  try {
    await deleteNotification(id)
    notifications.value = notifications.value.filter((item) => item.id !== id)
    message.success('删除成功')
    
    // 触发父组件更新未读数
    emit('update-unread')
  } catch (error) {
    console.error('删除失败:', error)
  }
}

// 格式化日期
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

// 格式化完整日期
const formatFullDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

const emit = defineEmits(['update-unread'])

onMounted(() => {
  fetchNotifications()
})
</script>

<style lang="less" scoped>
.notification-panel {
  .empty-state {
    padding: 20px 0;
  }

  .notification-item {
    cursor: pointer;
    transition: all 0.25s ease;
    border-radius: 8px !important;
    margin-bottom: 8px !important;

    &:hover {
      background-color: #fafafa;
    }

    &.unread {
      background-color: #e6f7ff;

      :deep(.ant-list-item-meta-title) {
        font-weight: bold;
      }
    }

    .notification-title {
      display: flex;
      align-items: center;
      font-size: 14px;
      color: #333;
    }

    .notification-content {
      font-size: 13px;
      color: #666;
      margin-top: 4px;
      overflow: hidden;
      text-overflow: ellipsis;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
    }

    .notification-time {
      font-size: 12px;
      color: #999;
      margin-top: 4px;
    }
  }

  .panel-actions {
    margin-top: 12px;
    border-top: 1px solid #f0f0f0;
    padding-top: 12px;
  }
}

// 通知详情对话框样式
.notification-detail {
  .detail-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 20px;
    padding-bottom: 16px;
    border-bottom: 1px solid #f0f0f0;

    .detail-time {
      font-size: 13px;
      color: #999;
      margin-left: auto;
    }
  }

  .detail-content {
    font-size: 15px;
    line-height: 1.8;
    color: #333;
    min-height: 100px;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .detail-action {
    margin-top: 24px;
    text-align: right;
  }
}
</style>
