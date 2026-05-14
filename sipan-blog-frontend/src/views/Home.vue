<template>
  <div class="home-container">
    <!-- 已移除装饰性悬浮元素 -->
    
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
          <div class="search-container">
            <!-- 搜索类型选择器 -->
            <a-dropdown v-model:open="searchTypeDropdownVisible">
              <div class="search-type-selector">
                <span class="type-label">{{ currentSearchType.label }}</span>
                <down-outlined class="type-arrow" />
              </div>
              <template #overlay>
                <a-menu @click="handleSearchTypeChange">
                  <a-menu-item key="article">
                    <template #icon>📄</template>
                    搜索文章
                  </a-menu-item>
                  <a-menu-item key="tag">
                    <template #icon>🏷️</template>
                    搜索标签
                  </a-menu-item>
                  <a-menu-item key="all">
                    <template #icon>🔍</template>
                    综合搜索
                  </a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
            
            <!-- 搜索输入框 -->
            <a-input
              v-model:value="searchKeyword"
              :placeholder="getSearchPlaceholder()"
              size="large"
              @pressEnter="handleSearch"
              class="search-input"
            >
              <template #prefix>
                <search-outlined class="search-icon" />
              </template>
            </a-input>
            
            <!-- 搜索按钮 -->
            <a-button type="primary" class="search-btn" @click="handleSearch">
              <template #icon>
                <search-outlined />
              </template>
              搜索
            </a-button>
          </div>
        </div>

        <!-- 右侧：用户操作区 -->
        <div class="user-section">
          <template v-if="!userStore.isLoggedIn()">
            <a-button type="primary" size="large" @click="$router.push('/login')">
              登录
            </a-button>
            <a-button size="large" @click="$router.push('/register')">
              注册
            </a-button>
          </template>
          <template v-else>
            <!-- 消息通知按钮 -->
            <div class="notification-wrapper">
              <a-badge 
                :count="unreadCount" 
                :number-style="{
                  backgroundColor: '#ff4757',
                  boxShadow: '0 2px 8px rgba(255, 71, 87, 0.4)',
                  fontSize: '12px',
                  minWidth: '18px',
                  height: '18px',
                  lineHeight: '18px',
                  padding: '0 5px',
                  border: '2px solid white'
                }"
                :offset="[-5, 5]"
              >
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
            </div>
            
            <a-dropdown>
              <div class="avatar-wrapper">
                <a-avatar :size="44" shape="square" class="user-avatar">
                  <template #icon>
                    <img v-if="userAvatar && !userAvatar.includes('default')" :src="userAvatar" alt="avatar" />
                    <UserOutlined v-else />
                  </template>
                </a-avatar>
                <span v-if="userStore.userInfo?.nickname" class="user-nickname">{{ userStore.userInfo.nickname }}</span>
              </div>
              <template #overlay>
                <a-menu>
                  <a-menu-item key="my-posts" @click="$router.push('/my-posts')">
                    我的文章
                  </a-menu-item>
                  <a-menu-item key="profile" @click="showProfileModal = true">
                    个人中心
                  </a-menu-item>
                  <a-menu-divider />
                  <a-menu-item key="logout" @click="handleLogout">
                    退出登录
                  </a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
          </template>
        </div>
      </div>
    </header>

    <!-- 主内容区 -->
    <main class="main-content">
      <div class="content-wrapper">
        <!-- 左侧文章列表 -->
        <div class="article-list">
          <div class="list-header">
            <h2>最新文章</h2>
            <div class="filter-tabs">
              <a-button-group>
                <a-button type="primary" disabled class="latest-btn">🕐 最新列表</a-button>
                <a-button type="primary" @click="$router.push('/hot')" class="hot-btn">🔥 最热列表</a-button>
              </a-button-group>
            </div>
          </div>

          <!-- 文章卡片列表 -->
          <div class="article-cards">
            <div
              v-for="post in posts"
              :key="post.id"
              class="article-card warm-shadow"
              @click="viewPostDetail(post.id)"
            >
              <div class="card-header">
                <h3 class="card-title">{{ post.title }}</h3>
                <div class="header-tags">
                  <a-tag color="red" v-if="isHotPost(post)">🔥 热门</a-tag>
                  <a-tag color="blue" v-if="post.status === 2">已发布</a-tag>
                </div>
              </div>
              <p class="card-summary">{{ post.summary || post.content?.substring(0, 200) + '...' }}</p>
              <div class="card-footer">
                <div class="author-info">
                  <a-avatar :size="24" style="margin-right: 8px; background-color: #764ba2; overflow: hidden;">
                    <template #icon>
                      <img v-if="post.authorAvatar" :src="post.authorAvatar" alt="avatar" style="width: 100%; height: 100%; object-fit: cover; display: block;" />
                      <span v-else>{{ post.authorName?.charAt(0) || '作' }}</span>
                    </template>
                  </a-avatar>
                  <span class="author-name" style="color: #6B7280;">{{ post.authorName || '匿名用户' }}</span>
                </div>
                <div class="meta-info">
                  <span><eye-outlined /> {{ post.viewCount || 0 }}</span>
                  <span style="margin-left: 16px"><heart-outlined /> {{ post.likeCount || 0 }}</span>
                  <span style="margin-left: 16px"><message-outlined /> {{ post.commentCount || 0 }}</span>
                  <span style="margin-left: 16px">{{ formatDate(post.createTime) }}</span>
                </div>
              </div>
            </div>

            <!-- 空状态 -->
            <a-empty v-if="posts.length === 0" description="暂无文章" />
          </div>

          <!-- 分页 -->
          <div class="pagination-wrapper">
            <a-pagination
              v-model:current="currentPage"
              v-model:page-size="pageSize"
              :total="total"
              show-size-changer
              @change="fetchPosts"
            />
          </div>
        </div>

        <!-- 右侧边栏 -->
        <aside class="sidebar">
          <!-- 未登录用户的提示 -->
          <div v-if="!userStore.isLoggedIn()" class="login-tip-panel warm-shadow">
            <h3>欢迎访问思泮博客</h3>
            <p style="color: #666; margin: 12px 0;">登录后可享受更多功能</p>
            <div style="display: flex; gap: 8px; margin-top: 16px;">
              <a-button type="primary" @click="$router.push('/login')">登录</a-button>
              <a-button @click="$router.push('/register')">注册</a-button>
            </div>
          </div>

          <!-- 热门标签 -->
          <div class="tags-panel warm-shadow">
            <h3>热门标签</h3>
            <div class="tag-cloud">
              <a-tag color="cyan" style="cursor: pointer">Vue</a-tag>
              <a-tag color="green" style="cursor: pointer">Spring Boot</a-tag>
              <a-tag color="blue" style="cursor: pointer">JavaScript</a-tag>
              <a-tag color="volcano" style="cursor: pointer">Java</a-tag>
              <a-tag color="geekblue" style="cursor: pointer">数据库</a-tag>
            </div>
          </div>

          <!-- 文章推荐 -->
          <div class="recommend-panel warm-shadow">
            <h3>
              <fire-outlined style="margin-right: 8px; color: #ff6b6b;" />
              文章推荐
            </h3>
            <div class="recommend-list">
              <div
                v-for="post in recommendedPosts"
                :key="post.postId"
                class="recommend-item"
                @click="viewPostDetail(post.postId)"
              >
                <div class="recommend-title">{{ post.title }}</div>
                <div class="recommend-meta">
                  <span class="recommend-author">{{ post.authorName }}</span>
                  <span v-if="post.similarityScore > 0" class="recommend-score">
                    匹配度 {{ (post.similarityScore * 100).toFixed(0) }}%
                  </span>
                </div>
                <div v-if="post.reason" class="recommend-reason">
                  <a-tag size="small" color="blue">{{ post.reason }}</a-tag>
                </div>
              </div>
              
              <!-- 加载状态 -->
              <div v-if="recommendLoading" class="recommend-loading">
                <a-spin size="small" />
                <span style="margin-left: 8px; color: #999;">加载中...</span>
              </div>
              
              <!-- 空状态 -->
              <a-empty v-if="!recommendLoading && recommendedPosts.length === 0" description="暂无推荐" :image-style="{ height: '60px' }" />
            </div>
          </div>
        </aside>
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
import { message } from 'ant-design-vue'
import { EyeOutlined, MessageOutlined, BellOutlined, UserOutlined, HeartOutlined, SearchOutlined, DownOutlined, FireOutlined } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { getBlogPosts, searchTags, getRecommendations } from '@/api/blog'
import { getUnreadCount } from '@/api/notification'
import NotificationPanel from '@/components/NotificationPanel.vue'
import Profile from '@/views/Profile.vue'
import { getAvatarUrl } from '@/utils/avatar'

const router = useRouter()
const userStore = useUserStore()

// 对话框控制
const showProfileModal = ref(false)
const showNotificationModal = ref(false)

// 头像显示
const userAvatar = computed(() => {
  if (!userStore.userInfo) return getAvatarUrl('')
  return getAvatarUrl(userStore.userInfo.avatar)
})

// 文章列表数据
const posts = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const searchKeyword = ref('')
const currentSearchType = ref({ key: 'article', label: '文章' })
const searchTypeDropdownVisible = ref(false)

// 搜索类型选项
const searchTypes = [
  { key: 'article', label: '文章' },
  { key: 'tag', label: '标签' },
  { key: 'all', label: '综合' }
]

// 未读通知数量
const unreadCount = ref(0)

// 推荐文章数据
const recommendedPosts = ref([])
const recommendLoading = ref(false)

// 获取文章列表
const fetchPosts = async () => {
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      titleKeyword: searchKeyword.value,
      orderBy: 'create_time', // 默认按创建时间排序
      order: 'desc',
      status: 2, // 只显示已发布的文章
    }

    const res = await getBlogPosts(params)
    if (res.code === 200) {
      posts.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取文章列表失败:', error)
  }
}

// 获取未读通知数量
const fetchUnreadCount = async () => {
  // 只有登录用户才获取未读通知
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
    // 如果获取失败 (比如 token 过期、403 等),设置为 0
    console.warn('获取未读通知失败:', error)
    unreadCount.value = 0
  }
}

// 获取推荐文章
const fetchRecommendations = async () => {
  // 如果正在加载，直接返回
  if (recommendLoading.value) return

  recommendLoading.value = true
  try {
    const res = await getRecommendations(8) // 推荐8篇文章
    if (res.code === 200) {
      recommendedPosts.value = res.data || []
      console.log('✅ 推荐文章加载成功:', recommendedPosts.value.length, '篇')
    }
  } catch (error) {
    console.error(' 获取推荐文章失败:', error)
    recommendedPosts.value = []
  } finally {
    recommendLoading.value = false
  }
}

// 刷新用户信息（用于同步实名认证状态）
const refreshUserInfo = async () => {
  if (!userStore.isLoggedIn()) {
    return
  }
  
  try {
    await userStore.fetchUserInfo()
    console.log('用户信息已刷新:', userStore.userInfo)
  } catch (error) {
    console.error('刷新用户信息失败:', error)
  }
}

// 获取搜索占位符
const getSearchPlaceholder = () => {
  switch (currentSearchType.value.key) {
    case 'article':
      return '搜索文章标题或内容...'
    case 'tag':
      return '搜索标签名称...'
    case 'all':
      return '综合搜索文章内容、标签...'
    default:
      return '搜索感兴趣的文章...'
  }
}

// 切换搜索类型
const handleSearchTypeChange = ({ key }) => {
  const type = searchTypes.find(t => t.key === key)
  if (type) {
    currentSearchType.value = type
    searchTypeDropdownVisible.value = false
    // 清空搜索框并重新搜索
    searchKeyword.value = ''
    currentPage.value = 1
    fetchPosts()
  }
}

// 搜索
const handleSearch = async () => {
  if (!searchKeyword.value.trim()) {
    message.warning('请输入搜索关键词')
    return
  }
  
  // 跳转到搜索结果页面，实现大小写不敏感搜索
  router.push({
    path: '/search',
    query: {
      keyword: searchKeyword.value,
      type: currentSearchType.value.key
    }
  })
}

// 查看文章详情
const viewPostDetail = (postId) => {
  router.push(`/post/${postId}`)
}

// 写文章
const handleCreatePost = () => {
  if (!userStore.isRealnameVerified()) {
    message.warning('请先完成实名认证才能发布文章')
    router.push('/realname?redirect=/post/create')
    return
  }
  router.push('/post/create')
}

// 退出登录
const handleLogout = async () => {
  await userStore.userLogout()
  message.success('已退出登录')
  // 使用 router.push 确保带上 base 路径 /blog/
  router.push('/')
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

// 页面加载时获取数据
onMounted(() => {
  fetchPosts()
  // 获取推荐文章
  fetchRecommendations()
  // 延迟加载通知，避免阻塞主要内容的显示
  setTimeout(() => {
    fetchUnreadCount()
  }, 500)
  
  // 刷新用户信息，确保实名认证状态是最新的
  if (userStore.isLoggedIn()) {
    refreshUserInfo()
  }
})
</script>

<style lang="less" scoped>
.home-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4edf5 50%, #d6e4f0 100%);
  position: relative;
  overflow-x: hidden;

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
      radial-gradient(circle at 80% 80%, rgba(255, 255, 255, 0.2) 0%, transparent 50%),
      radial-gradient(circle at 40% 20%, rgba(255, 200, 150, 0.15) 0%, transparent 40%);
    pointer-events: none;
  }

  // 漂浮的装饰圆圈 - 已移除以防止残影问题
  /*
  &::after {
    content: '';
    position: fixed;
    top: 10%;
    right: 5%;
    width: 300px;
    height: 300px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255, 160, 123, 0.25) 0%, transparent 70%);
    animation: float 25s ease-in-out infinite;
    pointer-events: none;
    z-index: 0;
  }
  */

  // 装饰性漂浮气泡 1 - 已移除以防止残影问题
  /*
  .floating-orb-1 {
    position: fixed;
    top: 20%;
    left: 10%;
    width: 80px;
    height: 80px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255, 200, 150, 0.4) 0%, transparent 70%);
    animation: floatOrb1 20s ease-in-out infinite;
    pointer-events: none;
    z-index: 0;
  }
  */

  // 装饰性漂浮气泡 2 - 已移除以防止残影问题
  /*
  .floating-orb-2 {
    position: fixed;
    top: 60%;
    left: 5%;
    width: 60px;
    height: 60px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255, 150, 130, 0.35) 0%, transparent 70%);
    animation: floatOrb2 24s ease-in-out infinite;
    pointer-events: none;
    z-index: 0;
  }
  */

  // 装饰性漂浮气泡 3 - 已移除以防止残影问题
  /*
  .floating-orb-3 {
    position: fixed;
    bottom: 15%;
    right: 10%;
    width: 100px;
    height: 100px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255, 180, 140, 0.3) 0%, transparent 70%);
    animation: floatOrb3 28s ease-in-out infinite;
    pointer-events: none;
    z-index: 0;
  }
  */

  // 装饰性光点群 - 已移除以防止残影问题
  /*
  .sparkles {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    pointer-events: none;
    z-index: 0;
    overflow: hidden;

    &::before {
      content: '';
      position: absolute;
      top: 30%;
      left: 20%;
      width: 4px;
      height: 4px;
      background: rgba(255, 200, 150, 0.6);
      border-radius: 50%;
      box-shadow: 
        0 0 10px rgba(255, 200, 150, 0.8),
        200px 100px 0 -1px rgba(255, 180, 140, 0.5),
        400px -50px 0 0px rgba(255, 220, 160, 0.6),
        600px 200px 0 -1px rgba(255, 190, 150, 0.5),
        800px 50px 0 1px rgba(255, 210, 170, 0.6);
      animation: sparkleFloat 30s linear infinite;
    }

    &::after {
      content: '';
      position: absolute;
      top: 50%;
      right: 15%;
      width: 3px;
      height: 3px;
      background: rgba(255, 190, 140, 0.7);
      border-radius: 50%;
      box-shadow: 
        0 0 8px rgba(255, 190, 140, 0.9),
        -150px -80px 0 -0.5px rgba(255, 170, 130, 0.5),
        -350px 120px 0 0.5px rgba(255, 200, 150, 0.6),
        -500px -150px 0 -1px rgba(255, 180, 140, 0.5);
      animation: sparkleFloat 26s linear reverse infinite;
    }
  }
  */
}



// 漂浮动画
@keyframes float {
  0%, 100% { transform: translate(0, 0) scale(1); }
  33% { transform: translate(-15px, 15px) scale(1.02); }
  66% { transform: translate(10px, -10px) scale(0.98); }
}

// 淡入动画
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

// 悬浮动画
@keyframes hoverFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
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
    grid-template-columns: 280px 1fr 200px;
    align-items: center;
    gap: 24px;

    .logo-section {
      display: flex;
      align-items: center;
      gap: 12px;
      cursor: pointer;
      transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);

      &:hover {
        transform: scale(1.02) translateY(-1px);
      }

      .logo-icon {
        font-size: 36px;
        filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.1));
      }

      .logo-text {
        font-size: 26px;
        font-weight: bold;
        background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
        letter-spacing: 1px;
        transition: all 0.3s ease;
        animation: textShimmer 3s ease-in-out infinite;
      }

      &:hover .logo-text {
        background: linear-gradient(135deg, #ff8e53 0%, #ff6b6b 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
        animation: textGlow 1.5s ease-in-out infinite;
      }
    }

    .search-box {
      justify-self: center;
      width: 100%;
      max-width: 650px;

      .search-container {
        display: flex;
        align-items: stretch;
        background: white;
        border-radius: 28px;
        overflow: hidden;
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
        
        &:hover {
          box-shadow: 0 6px 20px rgba(255, 107, 107, 0.15);
          transform: translateY(-1px);
        }
        
        &:focus-within {
          box-shadow: 0 6px 24px rgba(255, 107, 107, 0.25);
          transform: translateY(-2px);
        }
      }

      // 搜索类型选择器
      .search-type-selector {
        display: flex !important;
        align-items: center;
        gap: 6px;
        padding: 8px 16px;
        cursor: pointer;
        transition: all 0.3s ease;
        background: linear-gradient(135deg, rgba(255, 107, 107, 0.08) 0%, rgba(255, 142, 83, 0.12) 100%);
        border-right: 1px solid rgba(255, 107, 107, 0.15);
        white-space: nowrap;
        min-width: 90px;
        justify-content: center;
        height: auto;
        
        &:hover {
          background: linear-gradient(135deg, rgba(255, 107, 107, 0.15) 0%, rgba(255, 142, 83, 0.2) 100%);
        }

        .type-label {
          font-size: 14px;
          font-weight: 600;
          color: #ff6b6b;
          letter-spacing: 0.5px;
        }

        .type-arrow {
          font-size: 11px;
          color: #ff8e53;
          transition: transform 0.3s ease;
        }

        &:hover .type-arrow {
          transform: rotate(180deg);
        }
      }

      // 搜索输入框
      .search-input {
        flex: 1;
        border: none !important;
        box-shadow: none !important;
        border-radius: 0 !important;
        
        :deep(.ant-input) {
          border: none !important;
          padding: 8px 16px;
          font-size: 15px;
          border-radius: 0 !important;
          
          &::placeholder {
            color: #b0b8c4;
            transition: color 0.3s ease;
          }
          
          &:focus::placeholder {
            color: #d0d5dd;
          }
        }
        
        :deep(.ant-input-prefix) {
          .search-icon {
            color: #ff6b6b;
            font-size: 17px;
            margin-left: 8px;
            transition: all 0.3s ease;
          }
        }
        
        :deep(.ant-input-affix-wrapper) {
          border: none !important;
          box-shadow: none !important;
          padding: 0;
          background: transparent;
          border-radius: 0 !important;
          
          &:focus-within,
          &:hover,
          &:active {
            box-shadow: none !important;
            border-color: transparent !important;
          }
        }
      }

      // 搜索按钮
      .search-btn {
        background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%) !important;
        border: none !important;
        border-radius: 0 28px 28px 0 !important;
        height: auto !important;
        padding: 8px 24px !important;
        margin: 0 !important;
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1) !important;
        box-shadow: none !important;
        font-weight: 600;
        font-size: 15px;
        color: white !important;
        display: flex !important;
        align-items: center !important;
        
        &:hover {
          background: linear-gradient(135deg, #ff5252 0%, #ff7b3d 100%) !important;
          box-shadow: none !important;
        }
        
        &:active {
          transform: scale(0.98);
        }
        
        .anticon {
          font-size: 16px;
          color: white !important;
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

      .notification-wrapper {
        position: relative;
        display: inline-block;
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
        position: relative;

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
    }
  }
}

.main-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 32px 24px;

  .content-wrapper {
    display: grid;
    grid-template-columns: 1fr 320px;
    gap: 32px;
  }
}

.article-list {
  .list-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 28px;
    padding: 20px;
    background: #f5f7fa;
    border-radius: 16px;
    box-shadow: none;

    h2 {
      font-size: 26px;
      color: #333;
      margin: 0;
      background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      font-weight: bold;
    }

    .filter-tabs {
      :deep(.ant-btn-group) {
        .ant-btn {
          margin: 0 4px;
          
          &:first-child {
            margin-left: 0;
          }
          
          &:last-child {
            margin-right: 0;
          }
        }
        
        // 最新列表按钮 - 蓝色主题
        .latest-btn {
          background: linear-gradient(135deg, #5BA3F6 0%, #5BA3F6 100%) !important;
          border-color: transparent !important;
          color: white !important;
          opacity: 0.65;
          cursor: not-allowed;
          box-shadow: 0 2px 8px rgba(91, 163, 246, 0.2);
          
          &:hover {
            background: linear-gradient(135deg, #5BA3F6 0%, #5BA3F6 100%) !important;
            border-color: transparent !important;
            color: white !important;
          }
        }
        
        // 最热列表按钮 - 粉色/红色主题
        .hot-btn {
          background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%) !important;
          border-color: transparent !important;
          color: white !important;
          box-shadow: 0 2px 8px rgba(255, 107, 107, 0.2);
          transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
          
          &:hover {
            background: linear-gradient(135deg, #ff5252 0%, #ff7b3d 100%) !important;
            transform: translateY(-2px);
            box-shadow: 0 4px 12px rgba(255, 107, 107, 0.3);
          }
          
          &:active {
            transform: translateY(0);
          }
        }
      }
    }
  }

  .article-cards {
    display: flex;
    flex-direction: column;
    gap: 16px;
    color: #4A5568; /* 学术风格深灰色 */
  }

  .article-card {
    background: white;
    border-radius: 20px;
    padding: 24px;
    cursor: pointer;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    border: 1px solid rgba(255, 255, 255, 0.3);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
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
      transform: translateY(-4px) scale(1.005);
      box-shadow: 0 8px 24px rgba(255, 107, 107, 0.2);
      border-color: rgba(255, 107, 107, 0.15);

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
        font-weight: bold;
        transition: color 0.3s ease;
      }

      &:hover .card-title {
        color: #ff6b6b;
      }

      .header-tags {
        display: flex;
        gap: 8px;
        align-items: center;
      }
    }

    .card-summary {
      color: #6B7280; /* 中灰色，学术风格 */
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

      .author-info {
        display: flex;
        align-items: center;

        .ant-avatar {
          border: 2px solid rgba(255, 107, 107, 0.15);
          box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
          transition: all 0.3s ease;
          
          &:hover {
            transform: scale(1.15);
            border-color: rgba(255, 107, 107, 0.3);
            box-shadow: 0 4px 10px rgba(255, 107, 107, 0.15);
          }
        }

        .author-name {
          color: #ff6b6b;
          font-weight: 500;
          transition: all 0.3s ease;
        }
        
        &:hover .author-name {
          color: #ff8e53;
        }
      }

      .meta-info {
        display: flex;
        align-items: center;
        font-weight: 500;

        .anticon {
          color: #ff6b6b;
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

// 脉冲动画
@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(255, 107, 107, 0.4); }
  50% { box-shadow: 0 0 0 10px rgba(255, 107, 107, 0); }
}

.sidebar {
  display: flex;
  flex-direction: column;
  gap: 20px;
  animation: fadeInUp 0.8s ease-out;

  .notification-panel,
  .tags-panel,
  .login-tip-panel,
  .recommend-panel {
    background: white;
    border-radius: 20px;
    padding: 24px;
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
    border: 1px solid rgba(255, 255, 255, 0.3);
    transition: all 0.3s ease;
    animation: slideInRight 0.6s ease-out backwards;

    &:hover {
      transform: translateY(-4px);
      box-shadow: 0 12px 32px rgba(255, 107, 107, 0.15);
    }

    h3 {
      font-size: 20px;
      color: #333;
      margin: 0 0 16px 0;
      background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      font-weight: bold;
      display: flex;
      align-items: center;
    }

    .panel-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 20px;

      h3 {
        font-size: 20px;
        color: #333;
        margin: 0;
        background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
        font-weight: bold;
      }
    }

    .tag-cloud {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;

      .ant-tag {
        margin: 0 !important;
        padding: 6px 16px;
        font-size: 14px;
        border-radius: 20px;
        border: 2px solid transparent;
        transition: all 0.3s ease;
        cursor: pointer;
        font-weight: 500;
        animation: tagPopIn 0.4s ease-out backwards;

        &:hover {
          transform: translateY(-3px) scale(1.05);
          box-shadow: 0 6px 16px rgba(255, 107, 107, 0.2);
          filter: brightness(1.05);
          animation: tagBounce 0.6s ease-in-out;
        }
      }
    }
  }

  // 推荐面板样式
  .recommend-panel {
    .recommend-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
      max-height: 400px;
      overflow-y: auto;

      &::-webkit-scrollbar {
        width: 4px;
      }

      &::-webkit-scrollbar-thumb {
        background: rgba(255, 107, 107, 0.3);
        border-radius: 2px;
      }
    }

    .recommend-item {
      padding: 12px;
      border-radius: 12px;
      background: linear-gradient(135deg, rgba(255, 255, 255, 0.9) 0%, rgba(248, 249, 250, 0.95) 100%);
      border: 1px solid rgba(255, 107, 107, 0.1);
      cursor: pointer;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

      &:hover {
        transform: translateX(4px);
        background: linear-gradient(135deg, rgba(255, 255, 255, 1) 0%, rgba(255, 250, 245, 0.98) 100%);
        border-color: rgba(255, 107, 107, 0.25);
        box-shadow: 0 4px 12px rgba(255, 107, 107, 0.1);
      }

      .recommend-title {
        font-size: 14px;
        font-weight: 600;
        color: #333;
        margin-bottom: 8px;
        line-height: 1.5;
        overflow: hidden;
        text-overflow: ellipsis;
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        transition: color 0.3s ease;
      }

      &:hover .recommend-title {
        color: #ff6b6b;
      }

      .recommend-meta {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 6px;
        font-size: 12px;

        .recommend-author {
          color: #666;
        }

        .recommend-score {
          color: #ff6b6b;
          font-weight: 600;
          background: linear-gradient(135deg, rgba(255, 107, 107, 0.1) 0%, rgba(255, 142, 83, 0.1) 100%);
          padding: 2px 8px;
          border-radius: 10px;
        }
      }

      .recommend-reason {
        margin-top: 6px;
      }
    }

    .recommend-loading {
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20px;
      color: #999;
      font-size: 13px;
    }
  }
}

// 面板悬浮动画
@keyframes panelHover {
  0%, 100% { box-shadow: 0 12px 32px rgba(255, 107, 107, 0.15); }
  50% { box-shadow: 0 16px 40px rgba(255, 107, 107, 0.25); }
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

// 卡片光晕动画
@keyframes cardGlow {
  0%, 100% { box-shadow: 0 12px 32px rgba(255, 107, 107, 0.25); }
  50% { box-shadow: 0 16px 40px rgba(255, 142, 83, 0.35); }
}

// 从右侧滑入动画
@keyframes slideInRight {
  from {
    opacity: 0;
    transform: translateX(30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

// 标签颜色变化动画
@keyframes tagColorShift {
  0%, 100% { border-color: rgba(255, 107, 107, 0.3); }
  50% { border-color: rgba(255, 142, 83, 0.5); }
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

// 标签弹跳动画
@keyframes tagBounce {
  0%, 100% { transform: translateY(-3px) scale(1.05); }
  50% { transform: translateY(-6px) scale(1.08); }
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

// 气泡漂浮动画 1
@keyframes floatOrb1 {
  0%, 100% {
    transform: translate(0, 0) scale(1);
    opacity: 0.4;
  }
  25% {
    transform: translate(30px, -30px) scale(1.1);
    opacity: 0.5;
  }
  50% {
    transform: translate(-20px, 20px) scale(0.9);
    opacity: 0.3;
  }
  75% {
    transform: translate(20px, 30px) scale(1.05);
    opacity: 0.45;
  }
}

// 气泡漂浮动画 2
@keyframes floatOrb2 {
  0%, 100% {
    transform: translate(0, 0) scale(1);
    opacity: 0.35;
  }
  33% {
    transform: translate(-40px, -20px) scale(1.15);
    opacity: 0.45;
  }
  66% {
    transform: translate(30px, 40px) scale(0.85);
    opacity: 0.3;
  }
}

// 气泡漂浮动画 3
@keyframes floatOrb3 {
  0%, 100% {
    transform: translate(0, 0) scale(1);
    opacity: 0.3;
  }
  20% {
    transform: translate(-50px, -40px) scale(1.2);
    opacity: 0.4;
  }
  40% {
    transform: translate(40px, -30px) scale(0.9);
    opacity: 0.25;
  }
  60% {
    transform: translate(-30px, 50px) scale(1.1);
    opacity: 0.35;
  }
  80% {
    transform: translate(50px, 20px) scale(0.95);
    opacity: 0.38;
  }
}

// 光点漂浮动画
@keyframes sparkleFloat {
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
    transform: translateY(-100vh) translateX(100px);
    opacity: 0;
  }
}

@media (max-width: 1024px) {
  .content-wrapper {
    grid-template-columns: 1fr;
  }

  .sidebar {
    order: -1;
  }
}
</style>
