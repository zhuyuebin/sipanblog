<template>
  <div class="search-results-container">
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
        <!-- 左侧搜索结果 -->
        <div class="search-results">
          <div class="results-header">
            <h2>
              <search-outlined />
              <span v-if="currentSearchType.key === 'tag'">标签搜索结果</span>
              <span v-else-if="currentSearchType.key === 'all'">综合搜索结果</span>
              <span v-else>文章搜索结果</span>
            </h2>
            <div class="search-info">
              <span class="keyword">"{{ keyword }}"</span>
              <span class="count" v-if="currentSearchType.key === 'tag' ? tagResults.length > 0 : posts.length > 0">
                找到 {{ total }} 条结果
              </span>
              <span class="count" v-else-if="searched">未找到相关结果</span>
            </div>
          </div>

          <!-- 标签搜索结果 -->
          <div v-if="currentSearchType.key === 'tag'" class="tag-results">
            <div class="tag-list">
              <div
                v-for="tag in tagResults"
                :key="tag.id"
                class="tag-item"
              >
                <div class="tag-info">
                  <a-tag color="blue" style="font-size: 16px; padding: 6px 12px;">
                    {{ tag.tagName }}
                  </a-tag>
                  <span class="tag-code">{{ tag.tagCode }}</span>
                </div>
                <p class="tag-description">{{ tag.description || '暂无描述' }}</p>
              </div>
            </div>
            <a-empty v-if="tagResults.length === 0 && searched" description="未找到相关标签" />
          </div>

          <!-- 文章搜索结果 -->
          <div v-else class="article-results">
            <!-- 返回首页按钮 - 始终显示 -->
            <div class="back-home-section">
              <a-button type="default" class="back-home-btn" @click="goHome">
                <template #icon>
                  <home-outlined />
                </template>
                返回首页
              </a-button>
            </div>
            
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
                    <a-avatar :size="24" style="margin-right: 8px; background-color: #764ba2;">
                      <template #icon>
                        <img v-if="post.authorAvatar" :src="post.authorAvatar" alt="avatar" style="width: 100%; height: 100%; object-fit: cover;" @error="(e) => e.target.style.display='none'" />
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
            </div>
            
            <!-- 空状态 -->
            <div v-if="posts.length === 0 && searched" class="empty-results">
              <a-empty description="未找到相关文章">
                <template #image>
                  <search-outlined style="font-size: 64px; color: #d9d9d9;" />
                </template>
              </a-empty>
              <div class="back-home-section empty-back-home">
                <a-button type="primary" class="back-home-btn" @click="goHome">
                  <template #icon>
                    <home-outlined />
                  </template>
                  返回首页
                </a-button>
              </div>
            </div>
          </div>

          <!-- 分页 -->
          <div class="pagination-wrapper" v-if="total > pageSize">
            <a-pagination
              v-model:current="currentPage"
              v-model:page-size="pageSize"
              :total="total"
              show-size-changer
              @change="fetchResults"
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

          <!-- 返回最新列表 -->
          <div class="back-panel warm-shadow">
            <h3>快速导航</h3>
            <div style="display: flex; flex-direction: column; gap: 12px; margin-top: 16px;">
              <a-button type="primary" @click="$router.push('/latest')">🕐 最新列表</a-button>
              <a-button @click="$router.push('/hot')">🔥 最热列表</a-button>
              <a-button @click="goBack">↩️ 返回首页</a-button>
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
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { EyeOutlined, MessageOutlined, BellOutlined, UserOutlined, HeartOutlined, SearchOutlined, DownOutlined, HomeOutlined } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { getBlogPosts, searchTags } from '@/api/blog'
import { getUnreadCount } from '@/api/notification'
import NotificationPanel from '@/components/NotificationPanel.vue'
import Profile from '@/views/Profile.vue'
import { getAvatarUrl } from '@/utils/avatar'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 从路由参数获取搜索关键词
const keyword = ref(route.query.keyword || '')
const searchKeyword = ref(keyword.value)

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
const tagResults = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const searched = ref(false)

// 搜索类型
const currentSearchType = ref({ key: route.query.type || 'article', label: '文章' })
const searchTypeDropdownVisible = ref(false)

// 搜索类型选项
const searchTypes = [
  { key: 'article', label: '文章' },
  { key: 'tag', label: '标签' },
  { key: 'all', label: '综合' }
]

// 未读通知数量
const unreadCount = ref(0)

// 获取搜索结果
const fetchResults = async () => {
  if (!keyword.value.trim()) {
    return
  }

  searched.value = true
  
  try {
    if (currentSearchType.value.key === 'tag') {
      // 标签搜索 - 大小写不敏感
      const res = await searchTags(keyword.value)
      if (res.code === 200) {
        tagResults.value = res.data || []
        total.value = tagResults.value.length
        console.log('标签搜索结果:', tagResults.value, '总数:', total.value)
      }
    } else {
      // 文章搜索和综合搜索 - 大小写不敏感
      const params = {
        pageNum: currentPage.value,
        pageSize: pageSize.value,
        titleKeyword: keyword.value, // 后端已经实现了大小写不敏感的模糊查询
        orderBy: 'create_time',
        order: 'desc',
        status: 2, // 只显示已发布的文章
      }

      const res = await getBlogPosts(params)
      console.log('=== 文章搜索API完整响应 ===')
      console.log('res:', res)
      console.log('res.code:', res.code)
      console.log('res.data:', res.data)
      console.log('res.data.records:', res.data?.records)
      console.log('res.data.total:', res.data?.total)
      console.log('res.data.current:', res.data?.current)
      console.log('res.data.size:', res.data?.size)
      console.log('========================')
      
      if (res.code === 200) {
        posts.value = res.data.records || []
        total.value = res.data.total || 0
        console.log('文章搜索结果:', posts.value, '总数:', total.value)
      }
    }
  } catch (error) {
    console.error('搜索失败:', error)
    message.error('搜索失败，请稍后重试')
  }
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
    // 更新路由参数
    router.push({
      path: '/search',
      query: {
        keyword: keyword.value,
        type: key
      }
    })
    // 重新搜索
    currentPage.value = 1
    fetchResults()
  }
}

// 搜索
const handleSearch = () => {
  if (!searchKeyword.value.trim()) {
    message.warning('请输入搜索关键词')
    return
  }
  
  // 更新路由参数
  router.push({
    path: '/search',
    query: {
      keyword: searchKeyword.value,
      type: currentSearchType.value.key
    }
  })
  
  keyword.value = searchKeyword.value
  currentPage.value = 1
  fetchResults()
}

// 查看文章详情
const viewPostDetail = (postId) => {
  router.push(`/post/${postId}`)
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
    return Math.floor(diff / month) + '个月前'
  } else if (diff < year) {
    return Math.floor(diff / year) + '年前'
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

// 返回首页
const goHome = () => {
  router.push('/')
}

// 返回上一页
const goBack = () => {
  router.back()
}

// 监听路由参数变化
watch(() => route.query, () => {
  keyword.value = route.query.keyword || ''
  searchKeyword.value = keyword.value
  currentSearchType.value = searchTypes.find(t => t.key === (route.query.type || 'article')) || searchTypes[0]
  currentPage.value = 1
  fetchResults()
}, { deep: true })

// 页面加载时获取数据
onMounted(() => {
  if (keyword.value.trim()) {
    fetchResults()
  }
  setTimeout(() => {
    fetchUnreadCount()
  }, 500)
})
</script>

<style lang="less" scoped>
.search-results-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4edf5 50%, #d6e4f0 100%);
  position: relative;
  overflow-x: hidden;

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
      }

      &:hover .logo-text {
        background: linear-gradient(135deg, #ff8e53 0%, #ff6b6b 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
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

.search-results {
  .results-header {
    margin-bottom: 28px;
    padding: 20px;
    background: #f5f7fa;
    border-radius: 16px;
    box-shadow: none;

    h2 {
      font-size: 24px;
      color: #333;
      margin: 0 0 12px 0;
      display: flex;
      align-items: center;
      gap: 8px;
      background: linear-gradient(135deg, #4a5568 0%, #2d3748 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      font-weight: bold;

      :deep(.anticon) {
        font-size: 22px;
      }
    }

    .search-info {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 14px;
      color: #666;

      .keyword {
        font-weight: bold;
        color: #ff6b6b;
        font-size: 15px;
      }

      .count {
        color: #999;
      }
    }
  }

  .tag-results {
    .tag-list {
      display: flex;
      flex-direction: column;
      gap: 16px;

      .tag-item {
        background: white;
        border-radius: 16px;
        padding: 20px;
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
        transition: all 0.3s ease;

        &:hover {
          transform: translateY(-2px);
          box-shadow: 0 6px 20px rgba(255, 107, 107, 0.15);
        }

        .tag-info {
          display: flex;
          align-items: center;
          gap: 12px;
          margin-bottom: 8px;

          .tag-code {
            font-size: 13px;
            color: #999;
            font-family: monospace;
          }
        }

        .tag-description {
          color: #666;
          font-size: 14px;
          margin: 0;
          line-height: 1.6;
        }
      }
    }
  }

  .article-results {
    // 空状态区域
    .empty-results {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 60px 20px;
      background: white;
      border-radius: 20px;
      box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
      
      :deep(.ant-empty) {
        margin-bottom: 24px;
        
        .ant-empty-description {
          color: #999;
          font-size: 16px;
          margin-top: 16px;
        }
      }
      
      .back-home-section {
        margin-bottom: 0;
        
        .back-home-btn {
          background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%) !important;
          border: none !important;
          border-radius: 12px !important;
          padding: 10px 28px !important;
          font-weight: 600 !important;
          font-size: 15px !important;
          color: white !important;
          transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1) !important;
          box-shadow: 0 4px 16px rgba(255, 107, 107, 0.3) !important;
          display: flex !important;
          align-items: center !important;
          gap: 8px !important;
          
          &:hover {
            background: linear-gradient(135deg, #ff5252 0%, #ff7b3d 100%) !important;
            transform: translateY(-3px) !important;
            box-shadow: 0 6px 20px rgba(255, 107, 107, 0.4) !important;
          }
          
          &:active {
            transform: translateY(-1px) scale(0.98) !important;
          }
          
          .anticon {
            font-size: 18px;
            transition: transform 0.3s ease;
          }
          
          &:hover .anticon {
            transform: translateX(-4px);
          }
        }
      }
    }
    
    // 返回首页区域
    .back-home-section {
      margin-bottom: 20px;
      display: flex;
      justify-content: flex-start;
      
      &.empty-back-home {
        margin-bottom: 0;
        margin-top: 0;
      }
      
      .back-home-btn {
        background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%) !important;
        border: 2px solid rgba(255, 107, 107, 0.2) !important;
        border-radius: 12px !important;
        padding: 8px 20px !important;
        font-weight: 600 !important;
        font-size: 14px !important;
        color: #ff6b6b !important;
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1) !important;
        box-shadow: 0 2px 8px rgba(255, 107, 107, 0.1) !important;
        display: flex !important;
        align-items: center !important;
        gap: 8px !important;
        
        &:hover {
          background: linear-gradient(135deg, #fff5f5 0%, #ffe8e8 100%) !important;
          border-color: rgba(255, 107, 107, 0.4) !important;
          transform: translateY(-2px) !important;
          box-shadow: 0 4px 16px rgba(255, 107, 107, 0.2) !important;
          color: #ff4757 !important;
        }
        
        &:active {
          transform: translateY(0) scale(0.98) !important;
        }
        
        .anticon {
          font-size: 16px;
          transition: transform 0.3s ease;
        }
        
        &:hover .anticon {
          transform: translateX(-3px);
        }
      }
    }
    
    .article-cards {
      display: flex;
      flex-direction: column;
      gap: 16px;
      color: #4A5568;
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
        color: #6B7280;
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
  }

  .pagination-wrapper {
    margin-top: 32px;
    text-align: center;

    :deep(.ant-pagination) {
      .ant-pagination-item {
        border-radius: 50%;
        border: 2px solid rgba(255, 107, 107, 0.2);
        transition: all 0.3s ease;

        &:hover {
          border-color: #ff6b6b;
          transform: scale(1.1);
        }

        &.ant-pagination-item-active {
          background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
          border-color: transparent;
          color: white;
          font-weight: bold;
        }
      }
    }
  }
}

.sidebar {
  display: flex;
  flex-direction: column;
  gap: 20px;

  .notification-panel,
  .login-tip-panel,
  .back-panel {
    background: white;
    border-radius: 20px;
    padding: 24px;
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
    border: 1px solid rgba(255, 255, 255, 0.3);
    transition: all 0.3s ease;

    &:hover {
      transform: translateY(-4px);
      box-shadow: 0 12px 32px rgba(255, 107, 107, 0.15);
    }

    h3 {
      font-size: 18px;
      color: #333;
      margin: 0 0 16px 0;
      background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      font-weight: bold;
    }
  }

  .back-panel {
    .ant-btn {
      width: 100%;
      border-radius: 12px;
      font-weight: 500;
      transition: all 0.3s ease;

      &:hover {
        transform: translateY(-2px);
        box-shadow: 0 4px 12px rgba(255, 107, 107, 0.2);
      }
    }
  }
}
</style>
