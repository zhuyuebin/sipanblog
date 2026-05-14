<template>
  <div class="my-posts-container">
    <!-- 装饰性漂浮元素 -->
    <div class="floating-star star-1"></div>
    <div class="floating-star star-2"></div>
    <div class="floating-star star-3"></div>
    <div class="floating-cloud cloud-1"></div>
    <div class="floating-cloud cloud-2"></div>
    <div class="light-particles"></div>
    
    <!-- 顶部导航栏 -->
    <header class="header">
      <div class="header-content">
        <!-- 左侧：Logo 和系统名 -->
        <div class="logo-section" @click="$router.push('/')">
          <div class="logo-icon">📝</div>
          <h1 class="logo-text">思泮博客</h1>
        </div>

        <!-- 中间：搜索栏 -->
        <div class="search-box">
          <a-input-search
            v-model:value="searchKeyword"
            placeholder="搜索我的文章..."
            size="large"
            @search="handleSearch"
          />
        </div>

        <!-- 右侧：用户操作区 -->
        <div class="user-section">
          <a-button type="primary" size="large" @click="$router.push('/')">
            返回首页
          </a-button>
          
          <!-- 消息通知按钮 -->
          <a-badge :count="unreadCount" :number-style="{ backgroundColor: '#ff6b6b' }">
            <a-button 
              type="text" 
              size="large" 
              @click="showNotificationModal = true"
              class="notification-btn"
            >
              <template #icon>
                <bell-outlined style="font-size: 20px" />
              </template>
            </a-button>
          </a-badge>
          
          <a-dropdown>
            <div class="avatar-wrapper">
              <a-avatar :size="44" shape="square" class="user-avatar">
                <template #icon>
                  <img v-if="userAvatar && !userAvatar.includes('default')" :src="userAvatar" alt="avatar" />
                  <UserOutlined v-else />
                </template>
              </a-avatar>
              <span v-if="getDisplayName() !== '游客'" class="user-nickname">{{ getDisplayName() }}</span>
            </div>
            <template #overlay>
              <a-menu class="user-menu">
                <a-menu-item key="profile" @click="showProfileModal = true">
                  <user-outlined />个人中心
                </a-menu-item>
                <a-menu-item key="create" @click="handleCreatePost">
                  <edit-outlined />写文章
                </a-menu-item>
                <a-menu-divider />
                <a-menu-item key="logout" @click="handleLogout">
                  <logout-outlined />退出登录
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </div>
      </div>
    </header>

    <!-- 主内容区 -->
    <main class="main-content">
      <div class="content-wrapper">
        <!-- 左侧文章管理区 -->
        <div class="posts-management">
          <div class="page-header">
            <h2>我的文章</h2>
            <div class="header-actions">
              <a-radio-group v-model:value="statusFilter" @change="fetchMyPosts">
                <a-radio-button :value="null">全部</a-radio-button>
                <a-radio-button :value="2">已发布</a-radio-button>
                <a-radio-button :value="0">草稿</a-radio-button>
                <a-radio-button :value="1">待审核</a-radio-button>
                <a-radio-button :value="3">已拒绝</a-radio-button>
              </a-radio-group>
              <a-button type="primary" @click="handleCreatePost">
                <template #icon><plus-outlined /></template>
                写文章
              </a-button>
            </div>
          </div>

          <!-- 文章列表 -->
          <div class="posts-list">
            <div
              v-for="post in posts"
              :key="post.id"
              class="post-card warm-shadow"
            >
              <div class="card-header">
                <h3 class="card-title">{{ post.title }}</h3>
                <div class="status-actions">
                  <div class="tags-group">
                    <a-tag color="red" v-if="isHotPost(post)">🔥 热门</a-tag>
                    <a-tag :color="getStatusColor(post.status)">
                      {{ getStatusText(post.status) }}
                    </a-tag>
                  </div>
                  <div class="action-buttons">
                    <a-button 
                      type="link" 
                      size="small"
                      @click="viewPostDetail(post.id)"
                    >
                      查看
                    </a-button>
                    <a-button 
                      type="link" 
                      size="small"
                      @click="editPost(post.id)"
                      v-if="post.status === 0 || post.status === 3"
                    >
                      编辑
                    </a-button>
                    <a-button 
                      type="link" 
                      size="small"
                      danger
                      @click="deletePost(post.id)"
                    >
                      删除
                    </a-button>
                  </div>
                </div>
              </div>
              <p class="card-summary">{{ post.summary || post.content?.substring(0, 150) + '...' }}</p>
              <div class="card-footer">
                <div class="meta-info">
                  <span><eye-outlined /> {{ post.viewCount || 0 }}</span>
                  <span style="margin-left: 16px"><message-outlined /> {{ post.commentCount || 0 }}</span>
                  <span style="margin-left: 16px">
                    <thunderbolt-outlined /> {{ formatDate(post.createTime) }}
                  </span>
                </div>
                <div class="tags">
                  <a-tag 
                    v-for="tag in post.tags" 
                    :key="tag.id || tag"
                    color="blue"
                    size="small"
                  >
                    {{ typeof tag === 'string' ? tag : (tag.tagName || tag.name || '未知标签') }}
                  </a-tag>
                </div>
              </div>
            </div>

            <!-- 空状态 -->
            <a-empty v-if="posts.length === 0" description="暂无文章">
              <a-button type="primary" @click="handleCreatePost">
                写第一篇文章
              </a-button>
            </a-empty>
          </div>

          <!-- 分页 -->
          <div class="pagination-wrapper">
            <a-pagination
              v-model:current="currentPage"
              v-model:page-size="pageSize"
              :total="total"
              show-size-changer
              @change="fetchMyPosts"
            />
          </div>
        </div>
      </div>
    </main>

    <!-- 个人中心对话框 -->
    <a-modal
      v-model:open="showProfileModal"
      :width="800"
      :footer="null"
      title="个人中心"
    >
      <Profile />
    </a-modal>

    <!-- 消息通知对话框 -->
    <a-modal
      v-model:open="showNotificationModal"
      :width="700"
      :footer="null"
      title="消息通知"
    >
      <NotificationPanel @update-unread="fetchUnreadCount" />
    </a-modal>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import { 
  EyeOutlined, 
  MessageOutlined, 
  ThunderboltOutlined,
  PlusOutlined,
  UserOutlined,
  EditOutlined,
  LogoutOutlined,
  BellOutlined
} from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { getBlogPosts, deleteBlogPost } from '@/api/blog'
import { getUnreadCount } from '@/api/notification'
import NotificationPanel from '@/components/NotificationPanel.vue'
import Profile from '@/views/Profile.vue'
import { getAvatarUrl } from '@/utils/avatar'

const router = useRouter()
const userStore = useUserStore()

// 头像显示
const userAvatar = computed(() => {
  if (!userStore.userInfo) return getAvatarUrl('')
  return getAvatarUrl(userStore.userInfo.avatar)
})

// 获取显示名称 - 根据真实身份信息决定
const getDisplayName = () => {
  const userInfo = userStore.userInfo
  if (!userInfo) return '游客'
  
  // 如果实名认证已通过，显示真实姓名
  if (userInfo.realnameStatus === 1 && userInfo.realname) {
    return userInfo.realname
  }
  
  // 否则显示昵称
  return userInfo.nickname || '游客'
}

// 对话框控制
const showProfileModal = ref(false)
const showNotificationModal = ref(false)

// 未读通知数量
const unreadCount = ref(0)

// 文章列表数据
const posts = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const searchKeyword = ref('')
const statusFilter = ref(null)

// 获取文章列表
const fetchMyPosts = async () => {
  // 确保用户信息已加载，添加超时控制
  if (!userStore.userInfo?.userId) {
    console.warn('用户信息未加载，尝试刷新用户信息...')
    try {
      // 添加超时控制，避免无限等待
      const timeoutPromise = new Promise((_, reject) => 
        setTimeout(() => reject(new Error('获取用户信息超时')), 5000)
      )
      
      await Promise.race([
        userStore.fetchUserInfo(),
        timeoutPromise
      ])
    } catch (error) {
      console.error('刷新用户信息失败:', error)
      message.error('获取用户信息失败，请重新登录')
      // 清除无效状态并跳转登录页
      userStore.clearUserState()
      router.push('/login')
      return
    }
  }
  
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      titleKeyword: searchKeyword.value,
      userId: userStore.userInfo?.userId, // 当前登录用户的 ID（使用 userId 字段）
      status: statusFilter.value,
      orderBy: 'create_time',
      order: 'desc',
    }

    const res = await getBlogPosts(params)
    if (res.code === 200) {
      posts.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取文章列表失败:', error)
    message.error('获取文章列表失败')
  }
}

// 搜索 - 跳转到搜索结果页面
const handleSearch = () => {
  if (!searchKeyword.value.trim()) {
    message.warning('请输入搜索关键词')
    return
  }
  // 跳转到搜索结果页面，实现大小写不敏感搜索
  router.push({
    path: '/search',
    query: {
      keyword: searchKeyword.value,
      type: 'article'
    }
  })
}

// 查看文章详情
const viewPostDetail = (postId) => {
  router.push(`/post/${postId}`)
}

// 编辑文章
const editPost = (postId) => {
  router.push(`/post/edit/${postId}`)
}

// 创建文章
const handleCreatePost = () => {
  if (!userStore.isRealnameVerified()) {
    message.warning('请先完成实名认证才能发布文章')
    router.push('/realname?redirect=/my-posts')
    return
  }
  router.push('/post/create')
}

// 删除文章
const deletePost = (postId) => {
  Modal.confirm({
    title: '确认删除',
    content: '确定要删除这篇文章吗？删除后无法恢复。',
    okText: '确认',
    cancelText: '取消',
    onOk: async () => {
      try {
        const res = await deleteBlogPost(postId)
        if (res.code === 200) {
          message.success('删除成功')
          fetchMyPosts()
        }
      } catch (error) {
        console.error('删除文章失败:', error)
        message.error('删除文章失败')
      }
    },
  })
}

// 获取状态文本
const getStatusText = (status) => {
  const statusMap = {
    0: '草稿',
    1: '待审核',
    2: '已发布',
    3: '已拒绝',
    4: '下架'
  }
  return statusMap[status] || '未知'
}

// 获取状态颜色
const getStatusColor = (status) => {
  const colorMap = {
    0: 'default',
    1: 'processing',
    2: 'success',
    3: 'error',
    4: 'default'
  }
  return colorMap[status] || 'default'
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
  const month = 30 * day
  const year = 365 * day

  if (diff < minute) {
    return '刚刚'
  } else if (diff < hour) {
    return Math.floor(diff / minute) + '分钟前'
  } else if (diff < day) {
    return Math.floor(diff / hour) + '小时前'
  } else if (diff < month) {
    return Math.floor(diff / day) + '天前'
  } else if (diff < year) {
    return Math.floor(diff / month) + '个月前'
  } else {
    return Math.floor(diff / year) + '年前'
  }
}

// 判断是否为热门文章（根据后端返回的热度分数）
const isHotPost = (post) => {
  // 直接使用后端计算的热度分数
  const hotScore = post.hotScore || 0
  return hotScore >= 300
}

// 退出登录
const handleLogout = async () => {
  await userStore.userLogout()
  message.success('已退出登录')
  router.push('/')
}

// 获取未读通知数量
const fetchUnreadCount = async () => {
  if (!userStore.isLoggedIn()) {
    unreadCount.value = 0
    return
  }

  try {
    const res = await getUnreadCount()
    if (res.code === 200) {
      unreadCount.value = res.data
    }
  } catch (error) {
    console.warn('获取未读通知失败:', error)
    unreadCount.value = 0
  }
}

// 页面加载时获取数据
onMounted(async () => {
  if (!userStore.isLoggedIn()) {
    message.error('请先登录')
    router.push('/login')
    return
  }
  
  // 确保用户信息已加载（带超时控制）
  if (!userStore.userInfo?.userId) {
    try {
      const timeoutPromise = new Promise((_, reject) => 
        setTimeout(() => reject(new Error('获取用户信息超时')), 5000)
      )
      
      await Promise.race([
        userStore.fetchUserInfo(),
        timeoutPromise
      ])
    } catch (error) {
      console.error('刷新用户信息失败:', error)
      message.error('获取用户信息失败，请重新登录')
      userStore.clearUserState()
      router.push('/login')
      return
    }
  }
  
  fetchMyPosts()
  // 延迟加载通知，避免阻塞主要内容的显示
  setTimeout(() => {
    fetchUnreadCount()
  }, 500)
})
</script>

<style lang="less" scoped>
.my-posts-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4edf5 50%, #d6e4f0 100%);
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
      radial-gradient(circle at 20% 50%, rgba(255, 255, 255, 0.2) 0%, transparent 50%),
      radial-gradient(circle at 80% 80%, rgba(255, 255, 255, 0.2) 0%, transparent 50%);
    pointer-events: none;
  }

  // 装饰性漂浮五角星
  .floating-star {
    position: fixed;
    width: 40px;
    height: 40px;
    pointer-events: none;
    z-index: 0;
    opacity: 0.3;

    &::before {
      content: '⭐';
      font-size: 30px;
      filter: brightness(1.2) sepia(0.2);
    }
  }

  .star-1 {
    top: 15%;
    left: 12%;
    animation: starFloat1 18s ease-in-out infinite;
  }

  .star-2 {
    top: 45%;
    right: 8%;
    animation: starFloat2 22s ease-in-out infinite;
  }

  .star-3 {
    bottom: 25%;
    left: 18%;
    animation: starFloat3 20s ease-in-out infinite;
  }

  // 装饰性云朵
  .floating-cloud {
    position: fixed;
    pointer-events: none;
    z-index: 0;
    opacity: 0.25;

    &::before {
      content: '☁️';
      font-size: 60px;
      filter: brightness(1.1);
    }
  }

  .cloud-1 {
    top: 8%;
    right: 15%;
    animation: cloudFloat1 25s ease-in-out infinite;
  }

  .cloud-2 {
    bottom: 15%;
    right: 20%;
    animation: cloudFloat2 28s ease-in-out infinite;
  }

  // 装饰性光点群
  .light-particles {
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
      width: 5px;
      height: 5px;
      background: rgba(255, 220, 170, 0.6);
      border-radius: 50%;
      box-shadow: 
        150px 100px 0 -1px rgba(255, 200, 150, 0.5),
        350px 200px 0 -2px rgba(255, 190, 140, 0.4),
        550px 150px 0 -1px rgba(255, 210, 160, 0.5),
        750px 250px 0 -2px rgba(255, 180, 130, 0.4),
        950px 180px 0 -1px rgba(255, 200, 150, 0.5);
      animation: lightFloat1 28s linear infinite;
    }

    &::after {
      content: '';
      position: absolute;
      width: 4px;
      height: 4px;
      background: rgba(255, 210, 160, 0.7);
      border-radius: 50%;
      box-shadow: 
        200px 150px 0 -1px rgba(255, 190, 140, 0.5),
        400px 100px 0 -2px rgba(255, 200, 150, 0.4),
        600px 200px 0 -1px rgba(255, 180, 130, 0.5),
        800px 120px 0 -2px rgba(255, 220, 170, 0.4);
      animation: lightFloat2 25s linear reverse infinite;
    }
  }
}

.header {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  position: sticky;
  top: 0;
  z-index: 100;
  border-bottom: 1px solid rgba(255, 255, 255, 0.3);

  .header-content {
    max-width: 1400px;
    margin: 0 auto;
    padding: 16px 24px;
    display: grid;
    grid-template-columns: 280px 1fr 280px;
    align-items: center;
    gap: 24px;

    .logo-section {
      display: flex;
      align-items: center;
      gap: 12px;
      cursor: pointer;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

      &:hover {
        transform: scale(1.05) translateY(-2px);
      }

      .logo-icon {
        font-size: 36px;
        filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.1));
      }

      .logo-text {
        font-size: 26px;
        font-weight: bold;
        background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
        letter-spacing: 1px;
        transition: all 0.3s ease;
        animation: textShimmer 3s ease-in-out infinite;
      }
      
      &:hover .logo-text {
        animation: textGlow 1.5s ease-in-out infinite;
      }
    }

    .search-box {
      justify-self: center;
      width: 100%;
      max-width: 500px;

      :deep(.ant-input) {
        border-radius: 25px !important;
        border: 2px solid transparent;
        background: linear-gradient(white, white) padding-box,
                    linear-gradient(135deg, #ff9a9e, #fecfef) border-box;
        transition: all 0.3s ease;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

        &:hover {
          box-shadow: 0 4px 12px rgba(255, 107, 107, 0.15);
        }

        &:focus {
          border-color: #ff6b6b;
          box-shadow: 0 4px 16px rgba(255, 107, 107, 0.2);
        }
      }
    }

    .user-section {
      justify-self: end;
      display: flex;
      align-items: center;
      gap: 16px;

      .avatar-wrapper {
        display: flex;
        align-items: center;
        gap: 10px;
        padding: 6px 12px;
        border-radius: 30px;
        background: linear-gradient(135deg, rgba(255, 255, 255, 0.9) 0%, rgba(248, 249, 250, 0.95) 100%);
        backdrop-filter: blur(10px);
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
        border: 2px solid transparent;
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
        cursor: pointer;

        &:hover {
          transform: translateY(-2px);
          box-shadow: 0 4px 16px rgba(255, 107, 107, 0.2);
          border-color: rgba(255, 107, 107, 0.15);
          background: linear-gradient(135deg, rgba(255, 255, 255, 1) 0%, rgba(255, 250, 245, 0.98) 100%);

          .user-avatar {
            transform: scale(1.1) rotate(5deg);
          }
        }

        .user-avatar {
          position: relative;
          border: 2px solid #fff;
          box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
          transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
          overflow: hidden;
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          display: flex;
          align-items: center;
          justify-content: center;

          :deep(img) {
            width: 100%;
            height: 100%;
            object-fit: cover;
            transition: all 0.3s ease;
          }

          :deep(.anticon) {
            font-size: 28px;
            color: white;
          }

          &::after {
            content: '';
            position: absolute;
            top: 0;
            left: 0;
            right: 0;
            bottom: 0;
            border-radius: 8px;
            background: linear-gradient(135deg, rgba(255, 255, 255, 0.2) 0%, transparent 50%, rgba(255, 255, 255, 0.1) 100%);
            pointer-events: none;
          }
        }

        .user-nickname {
          font-size: 14px;
          font-weight: 600;
          color: #333;
          letter-spacing: 0.5px;
          transition: all 0.3s ease;
          max-width: 120px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
          background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
          -webkit-background-clip: text;
          -webkit-text-fill-color: transparent;
          background-clip: text;
        }
      }

      .notification-btn {
        width: 44px;
        height: 44px;
        padding: 0;
        border-radius: 50%;
        background: linear-gradient(135deg, rgba(255, 255, 255, 0.9) 0%, rgba(248, 249, 250, 0.95) 100%);
        backdrop-filter: blur(10px);
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
        border: 2px solid transparent;
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
        color: #ff6b6b;
        display: flex;
        align-items: center;
        justify-content: center;

        &:hover {
          transform: translateY(-2px);
          box-shadow: 0 4px 16px rgba(255, 107, 107, 0.2);
          border-color: rgba(255, 107, 107, 0.15);
          background: linear-gradient(135deg, rgba(255, 255, 255, 1) 0%, rgba(255, 250, 245, 0.98) 100%);
          color: #ff5252;
        }

        :deep(.anticon) {
          font-size: 20px;
          display: flex;
          align-items: center;
          justify-content: center;
        }
      }

      .user-menu {
        min-width: 160px;
        border-radius: 12px;
        box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
        border: 1px solid rgba(255, 107, 107, 0.1);
        overflow: hidden;

        .ant-menu-item {
          display: flex;
          align-items: center;
          gap: 8px;
          padding: 12px 20px !important;
          transition: all 0.3s ease;
          font-weight: 500;

          &:hover {
            background: linear-gradient(90deg, rgba(255, 107, 107, 0.08) 0%, rgba(255, 142, 83, 0.05) 100%);
            color: #ff6b6b;
          }

          .anticon {
            font-size: 16px;
            color: #ff6b6b;
            transition: all 0.3s ease;
          }

          &:hover .anticon {
            transform: scale(1.15) rotate(5deg);
          }
        }

        .ant-menu-divider {
          margin: 4px 0 !important;
          border-color: rgba(255, 107, 107, 0.1) !important;
        }
      }
    }
  }
}

.main-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 32px 24px;

  .content-wrapper {
    display: flex;
    justify-content: center;
  }
}

.posts-management {
  width: 100%;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 32px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.3);
  transition: all 0.3s ease;

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 32px;
    padding-bottom: 24px;
    border-bottom: 3px solid rgba(255, 107, 107, 0.1);

    h2 {
      font-size: 28px;
      color: #333;
      margin: 0;
      background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      font-weight: bold;
      animation: titleFadeIn 1s ease-out;
    }

    .header-actions {
      display: flex;
      gap: 12px;
      align-items: center;
    }
  }

  .posts-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .post-card {
    background: linear-gradient(135deg, #fff5f0 0%, #ffe8d6 100%);
    border-radius: 20px;
    padding: 24px;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    border: 2px solid transparent;
    position: relative;
    overflow: hidden;
    animation: fadeInUp 0.6s ease-out backwards;

    &::before {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 4px;
      background: linear-gradient(90deg, #ff6b6b, #ff8e53, #feca57);
      transform: scaleX(0);
      transition: transform 0.4s ease;
    }

    &:hover {
      transform: translateY(-6px) scale(1.01);
      box-shadow: 0 12px 32px rgba(255, 107, 107, 0.25);
      border-color: rgba(255, 107, 107, 0.2);

      &::before {
        transform: scaleX(1);
      }
    }

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16px;

      .card-title {
        font-size: 22px;
        color: #333;
        margin: 0;
        flex: 1;
        font-weight: bold;
        transition: color 0.3s ease;

        &:hover {
          color: #ff6b6b;
        }
      }

      .status-actions {
        display: flex;
        align-items: center;
        gap: 12px;

        .tags-group {
          display: flex;
          gap: 8px;
          align-items: center;
        }

        .action-buttons {
          display: flex;
          gap: 8px;
        }
      }
    }

    .card-summary {
      color: #666;
      line-height: 1.8;
      margin-bottom: 20px;
      overflow: hidden;
      text-overflow: ellipsis;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      font-size: 15px;
    }

    .card-footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      color: #999;
      font-size: 14px;

      .meta-info {
        display: flex;
        align-items: center;
        font-weight: 500;

        .anticon {
          color: #ff6b6b;
          transition: all 0.3s ease;
        }
        
        &:hover .anticon {
          color: #ff8e53;
          transform: scale(1.1);
        }
      }

      .tags {
        display: flex;
        gap: 8px;
        flex-wrap: wrap;

        .ant-tag {
          border-radius: 12px;
          padding: 4px 12px;
          font-weight: 500;
          transition: all 0.3s ease;
          background: linear-gradient(135deg, rgba(255, 255, 255, 0.8) 0%, rgba(255, 255, 255, 0.95) 100%);
          border: 2px solid rgba(255, 107, 107, 0.15);
          animation: tagPopIn 0.4s ease-out backwards;

          &:nth-child(1) { animation-delay: 0.1s; }
          &:nth-child(2) { animation-delay: 0.15s; }
          &:nth-child(3) { animation-delay: 0.2s; }

          &:hover {
            transform: translateY(-2px) scale(1.05);
            box-shadow: 0 4px 12px rgba(255, 107, 107, 0.25);
            border-color: rgba(255, 107, 107, 0.3);
            background: linear-gradient(135deg, rgba(255, 255, 255, 0.95) 0%, rgba(255, 255, 255, 1) 100%);
          }
        }
      }
    }
  }

  .pagination-wrapper {
    margin-top: 32px;
    text-align: center;

    :deep(.ant-pagination) {
      .ant-pagination-item {
        border-radius: 50%;
        border: 2px solid rgba(255, 107, 107, 0.2);
        transition: all 0.3s ease;
        animation: paginationFadeIn 0.6s ease-out backwards;

        &:nth-child(1) { animation-delay: 0.1s; }
        &:nth-child(2) { animation-delay: 0.15s; }
        &:nth-child(3) { animation-delay: 0.2s; }
        &:nth-child(4) { animation-delay: 0.25s; }
        &:nth-child(5) { animation-delay: 0.3s; }

        &:hover {
          border-color: #ff6b6b;
          transform: scale(1.1);
        }

        &.ant-pagination-item-active {
          background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
          border-color: transparent;
          color: white;
          font-weight: bold;
          animation: pulse 2s ease-in-out infinite;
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

// 文字闪烁效果
@keyframes textShimmer {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.85; }
}

// 文字发光效果
@keyframes textGlow {
  0%, 100% { filter: brightness(1); }
  50% { filter: brightness(1.15); }
}

// 标题闪烁效果
@keyframes titleShimmer {
  0%, 100% { color: #ff6b6b; }
  50% { color: #ff8e53; }
}

// 卡片光晕动画
@keyframes cardGlow {
  0%, 100% { box-shadow: 0 12px 32px rgba(255, 107, 107, 0.25); }
  50% { box-shadow: 0 16px 40px rgba(255, 142, 83, 0.35); }
}

// 脉冲动画
@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(255, 107, 107, 0.4); }
  50% { box-shadow: 0 0 0 10px rgba(255, 107, 107, 0); }
}

// 标签弹出动画
@keyframes tagPopIn {
  from {
    opacity: 0;
    transform: scale(0.8);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

// 分页项淡入动画
@keyframes paginationFadeIn {
  from {
    opacity: 0;
    transform: scale(0.8);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

// 星星漂浮动画 1
@keyframes starFloat1 {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg) scale(1);
    opacity: 0.3;
  }
  25% {
    transform: translate(40px, -40px) rotate(90deg) scale(1.1);
    opacity: 0.4;
  }
  50% {
    transform: translate(-30px, 30px) rotate(180deg) scale(0.9);
    opacity: 0.25;
  }
  75% {
    transform: translate(30px, 40px) rotate(270deg) scale(1.05);
    opacity: 0.35;
  }
}

// 星星漂浮动画 2
@keyframes starFloat2 {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg) scale(1);
    opacity: 0.3;
  }
  20% {
    transform: translate(-50px, -30px) rotate(-72deg) scale(1.15);
    opacity: 0.4;
  }
  40% {
    transform: translate(40px, -50px) rotate(-144deg) scale(0.85);
    opacity: 0.25;
  }
  60% {
    transform: translate(-30px, 50px) rotate(-216deg) scale(1.1);
    opacity: 0.35;
  }
  80% {
    transform: translate(50px, 20px) rotate(-288deg) scale(0.95);
    opacity: 0.38;
  }
}

// 星星漂浮动画 3
@keyframes starFloat3 {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg) scale(1);
    opacity: 0.3;
  }
  33% {
    transform: translate(-40px, -60px) rotate(120deg) scale(1.2);
    opacity: 0.4;
  }
  66% {
    transform: translate(50px, -40px) rotate(240deg) scale(0.8);
    opacity: 0.25;
  }
}

// 云朵漂浮动画 1
@keyframes cloudFloat1 {
  0%, 100% {
    transform: translate(0, 0) scale(1);
    opacity: 0.25;
  }
  50% {
    transform: translate(-60px, 20px) scale(1.1);
    opacity: 0.3;
  }
}

// 云朵漂浮动画 2
@keyframes cloudFloat2 {
  0%, 100% {
    transform: translate(0, 0) scale(1);
    opacity: 0.25;
  }
  50% {
    transform: translate(50px, -30px) scale(0.9);
    opacity: 0.2;
  }
}

// 光点漂浮动画 1
@keyframes lightFloat1 {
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
    transform: translateY(-100vh) translateX(80px);
    opacity: 0;
  }
}

// 光点漂浮动画 2
@keyframes lightFloat2 {
  0% {
    transform: translateY(-100vh) translateX(0);
    opacity: 0;
  }
  10% {
    opacity: 1;
  }
  90% {
    opacity: 1;
  }
  100% {
    transform: translateY(0) translateX(-80px);
    opacity: 0;
  }
}
</style>