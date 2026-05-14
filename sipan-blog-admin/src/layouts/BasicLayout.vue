<template>
  <a-layout class="layout">
    <!-- 侧边栏 -->
    <a-layout-sider
      v-model:collapsed="collapsed"
      :trigger="null"
      collapsible
      class="sider"
      theme="dark"
    >
      <div class="logo">
        <h1 v-if="!collapsed">思泮博客</h1>
        <h1 v-else>思</h1>
      </div>
      <a-menu
        v-model:selectedKeys="selectedKeys"
        v-model:openKeys="openKeys"
        theme="dark"
        mode="inline"
      >
        <a-menu-item key="dashboard" @click="navigateTo('/dashboard')">
          <home-outlined />
          <span>控制台</span>
        </a-menu-item>
        
        <a-sub-menu key="user">
          <template #title>
            <user-outlined />
            <span>用户管理</span>
          </template>
          <a-menu-item key="user-list" @click="navigateTo('/user/list')">用户列表</a-menu-item>
          <a-menu-item key="role-list" @click="navigateTo('/user/role')">角色管理</a-menu-item>
          <a-menu-item key="permission-list" @click="navigateTo('/user/permission')">权限管理</a-menu-item>
        </a-sub-menu>
        
        <a-sub-menu key="blog">
          <template #title>
            <file-text-outlined />
            <span>博客管理</span>
          </template>
          <a-menu-item key="post-list" @click="navigateTo('/blog/post')">文章列表</a-menu-item>
          <a-menu-item key="tag-list" @click="navigateTo('/blog/tag')">标签管理</a-menu-item>
          <a-menu-item key="comment-list" @click="navigateTo('/blog/comment')">评论管理</a-menu-item>
          <a-menu-item key="report-list" @click="navigateTo('/blog/report')">举报管理</a-menu-item>
          <a-menu-item key="like-list" @click="navigateTo('/blog/like')">点赞管理</a-menu-item>
        </a-sub-menu>
        
        <a-sub-menu key="media">
          <template #title>
            <picture-outlined />
            <span>多媒体资源</span>
          </template>
          <a-menu-item key="image-list" @click="navigateTo('/media/image')">图片资源</a-menu-item>
          <a-menu-item key="file-list" @click="navigateTo('/media/file')">文件资源</a-menu-item>
        </a-sub-menu>
        
        <a-sub-menu key="analysis">
          <template #title>
            <bar-chart-outlined />
            <span>数据分析</span>
          </template>
          <a-menu-item key="comment-analysis" @click="navigateTo('/analysis/comment')">评论数据分析</a-menu-item>
          <a-menu-item key="reader-interest-analysis" @click="navigateTo('/analysis/reader-interest')">读者兴趣迁移分析</a-menu-item>
        </a-sub-menu>
        
        <a-sub-menu key="dictionary">
          <template #title>
            <database-outlined />
            <span>数据字典管理</span>
          </template>
          <a-menu-item key="sensitive-word-list" @click="navigateTo('/system/sensitive-word')">评论敏感词管理</a-menu-item>
        </a-sub-menu>
        
        <a-sub-menu key="system">
          <template #title>
            <setting-outlined />
            <span>系统管理</span>
          </template>
          <a-menu-item key="audit-list" @click="navigateTo('/system/audit')">实名认证审核</a-menu-item>
          <a-menu-item key="realname-list" @click="navigateTo('/system/realname')">
            实名用户管理
          </a-menu-item>
          <a-menu-item key="log-list" @click="navigateTo('/system/log')">操作日志</a-menu-item>
          <a-menu-item key="notification-list" @click="navigateTo('/system/notification')">通知管理</a-menu-item>
        </a-sub-menu>
        
        <a-menu-item key="server-monitor" @click="navigateTo('/system/monitor')">
          <dashboard-outlined />
          <span>服务器监控</span>
        </a-menu-item>
      </a-menu>
    </a-layout-sider>
    
    <a-layout class="main-layout">
      <!-- 顶部导航栏 -->
      <a-layout-header class="header">
        <!-- 左侧：折叠按钮 -->
        <div class="header-left">
          <menu-fold-outlined
            v-if="collapsed"
            class="trigger"
            @click="() => (collapsed = !collapsed)"
          />
          <menu-unfold-outlined
            v-else
            class="trigger"
            @click="() => (collapsed = !collapsed)"
          />
        </div>
        
        <!-- 中间：标签页 -->
        <div class="header-center">
          <TagsView />
        </div>
        
        <!-- 右侧：通知和头像 -->
        <div class="header-right">
            <!-- 通知图标 -->
            <a-popover
              v-model:open="notificationPopoverVisible"
              trigger="click"
              placement="bottomRight"
              :overlayStyle="{ width: '380px' }"
              :overlayInnerStyle="{ padding: 0 }"
              overlayClassName="notification-popover-wrapper"
            >
              <template #content>
                <div class="notification-popover">
                  <div class="notification-header">
                    <div class="header-left">
                      <span class="title">通知</span>
                      <a-badge :count="unreadNotifications.length" :numberStyle="{ backgroundColor: '#ff4d4f' }" />
                    </div>
                    <a @click="handleMarkAllAsRead" v-if="unreadNotifications.length > 0" class="mark-all-read">
                      全部已读
                    </a>
                  </div>
                  <div class="notification-list">
                    <div 
                      v-for="notification in unreadNotifications" 
                      :key="notification.id" 
                      class="notification-item"
                      @click="handleViewNotification(notification)"
                    >
                      <div class="notification-content">
                        <div class="notification-title">{{ notification.title }}</div>
                        <div class="notification-message">{{ notification.content }}</div>
                        <div class="notification-time">{{ formatTime(notification.createTime) }}</div>
                      </div>
                    </div>
                    <div v-if="unreadNotifications.length === 0" class="no-notification">
                      <a-empty description="暂无新通知" :image="Empty.PRESENTED_IMAGE_SIMPLE" />
                    </div>
                  </div>
                  <div class="notification-footer">
                    <a @click="navigateTo('/system/notification')">
                      查看全部通知
                      <right-outlined style="margin-left: 4px; font-size: 12px;" />
                    </a>
                  </div>
                </div>
              </template>
              <a-badge :count="notificationCount" :dot="notificationCount > 0">
                <bell-outlined class="icon" />
              </a-badge>
            </a-popover>
            
            <!-- 头像下拉菜单 -->
            <a-dropdown v-model:open="avatarDropdownVisible">
              <a class="avatar-dropdown" @click.prevent>
                <a-avatar :size="32">
                  <template #icon><user-outlined /></template>
                </a-avatar>
                <span class="username">{{ userStore.username }}</span>
              </a>
              <template #overlay>
                <a-menu>
                  <a-menu-item key="profile" @click="showProfileModal">
                    <user-outlined />
                    个人中心
                  </a-menu-item>
                  <a-menu-item key="settings" @click="showSettingsModal">
                    <setting-outlined />
                    系统设置
                  </a-menu-item>
                  <a-menu-divider />
                  <a-menu-item key="logout" @click="handleLogout">
                    <logout-outlined />
                    退出登录
                  </a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
        </div>
      </a-layout-header>
      
      <!-- 主内容区 -->
      <a-layout class="content-layout">
        <a-layout-content class="content">
        <router-view v-slot="{ Component, route }">
          <keep-alive :include="cachedViews">
            <component :is="Component" :key="route.path" />
          </keep-alive>
        </router-view>
      </a-layout-content>
            
      <!-- 底部 -->
      <a-layout-footer class="footer">
        思泮博客后台管理系统 ©2026 Created by SipanBlog
      </a-layout-footer>
    </a-layout>
    </a-layout>
    
    <!-- 个人中心弹窗 -->
    <ProfileModal v-model:open="profileModalVisible" />
    
    <!-- 系统设置弹窗 -->
    <SettingsModal v-model:open="settingsModalVisible" />
  </a-layout>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useTagsViewStore } from '@/stores/tagsView'
import { message } from 'ant-design-vue'
import {
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  HomeOutlined,
  UserOutlined,
  FileTextOutlined,
  SettingOutlined,
  BellOutlined,
  LogoutOutlined,
  RightOutlined,
  PictureOutlined,
  DashboardOutlined,
  BarChartOutlined,
  DatabaseOutlined
} from '@ant-design/icons-vue'
import { Empty } from 'ant-design-vue'
import { getNotificationList, readAllNotifications } from '@/api/system'
import ProfileModal from '@/views/User/ProfileModal.vue'
import SettingsModal from '@/views/System/SettingsModal.vue'
import TagsView from '@/components/TagsView/index.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const tagsViewStore = useTagsViewStore()

const collapsed = ref(false)
const notificationCount = ref(0)
const notificationPopoverVisible = ref(false)
const avatarDropdownVisible = ref(false)
const unreadNotifications = ref([])
const profileModalVisible = ref(false)
const settingsModalVisible = ref(false)

const selectedKeys = computed(() => [route.meta.key || ''])
const openKeys = computed(() => route.meta.parentKey ? [route.meta.parentKey] : [])
const cachedViews = computed(() => tagsViewStore.getCachedViews)

const navigateTo = (path) => {
  router.push(path)
}

const handleLogout = async () => {
  try {
    await userStore.logout()
    router.push('/login')
  } catch (error) {
    console.error('登出失败:', error)
  }
}

// 显示个人中心弹窗
const showProfileModal = () => {
  profileModalVisible.value = true
  avatarDropdownVisible.value = false
}

// 显示系统设置弹窗
const showSettingsModal = () => {
  settingsModalVisible.value = true
  avatarDropdownVisible.value = false
}

// 加载未读通知
const loadUnreadNotifications = async () => {
  try {
    const res = await getNotificationList({ page: 1, size: 5 })
    if (res.code === 200 && res.data) {
      // 过滤出未读通知
      unreadNotifications.value = (res.data || []).filter(n => !n.isRead || n.isRead === 0)
      notificationCount.value = unreadNotifications.value.length
    }
  } catch (error) {
    console.error('加载通知失败:', error)
  }
}

// 全部标记为已读
const handleMarkAllAsRead = async () => {
  try {
    await readAllNotifications()
    message.success('已全部标记为已读')
    loadUnreadNotifications()
  } catch (error) {
    console.error('标记已读失败:', error)
  }
}

// 查看通知详情
const handleViewNotification = (notification) => {
  navigateTo('/system/notification')
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) { // 1 分钟内
    return '刚刚'
  } else if (diff < 3600000) { // 1 小时内
    return Math.floor(diff / 60000) + '分钟前'
  } else if (diff < 86400000) { // 24 小时内
    return Math.floor(diff / 3600000) + '小时前'
  } else if (diff < 604800000) { // 7 天内
    return Math.floor(diff / 86400000) + '天前'
  } else {
    return date.toLocaleDateString('zh-CN')
  }
}

onMounted(() => {
  // 初始化标签页
  tagsViewStore.initViews()
  loadUnreadNotifications()
  // 每 30 秒刷新一次通知
  setInterval(loadUnreadNotifications, 30000)
})
</script>

<style lang="less" scoped>
.layout {
  min-height: 100vh;
}

.main-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}

.header {
  background: #fff;
  padding: 0 16px;
  display: flex;
  align-items: center;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  height: 48px;
  
  .header-left {
    display: flex;
    align-items: center;
    flex-shrink: 0;
    padding-right: 12px;
    border-right: 1px solid #f0f0f0;
    
    .trigger {
      font-size: 18px;
      cursor: pointer;
      transition: color 0.25s ease;
      
      &:hover {
        color: #1890ff;
      }
    }
  }
  
  .header-center {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    padding: 0 16px;
  }
  
  .header-right {
    display: flex;
    align-items: center;
    gap: 16px;
    flex-shrink: 0;
    padding-left: 12px;
    border-left: 1px solid #f0f0f0;
    
    .icon {
      font-size: 16px;
      cursor: pointer;
      transition: color 0.25s ease;
      
      &:hover {
        color: #1890ff;
      }
    }
    
    .avatar-dropdown {
      display: flex;
      align-items: center;
      gap: 8px;
      color: rgba(0, 0, 0, 0.85);
      cursor: pointer;
      
      &:hover {
        color: #1890ff;
      }
      
      .username {
        color: rgba(0, 0, 0, 0.85);
      }
    }
    
    .notification-popover {
      .notification-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 12px 16px;
        border-bottom: 1px solid #f0f0f0;
        
        .header-left {
          display: flex;
          align-items: center;
          gap: 8px;
          
          .title {
            font-weight: 600;
            font-size: 14px;
            color: rgba(0, 0, 0, 0.85);
          }
        }
        
        .mark-all-read {
          color: #1890ff;
          cursor: pointer;
          font-size: 13px;
          transition: all 0.3s ease;
          
          &:hover {
            color: #40a9ff;
          }
        }
      }
      
      .notification-list {
        max-height: 400px;
        overflow-y: auto;
        
        .notification-item {
          padding: 12px 16px;
          cursor: pointer;
          transition: all 0.3s ease;
          border-bottom: 1px solid #f5f5f5;
          
          &:hover {
            background-color: #f5f5f5;
          }
          
          .notification-content {
            .notification-title {
              font-weight: 500;
              font-size: 14px;
              color: rgba(0, 0, 0, 0.85);
              margin-bottom: 6px;
              line-height: 1.5;
            }
            
            .notification-message {
              color: rgba(0, 0, 0, 0.65);
              font-size: 13px;
              line-height: 1.6;
              margin-bottom: 6px;
              overflow: hidden;
              text-overflow: ellipsis;
              display: -webkit-box;
              -webkit-line-clamp: 2;
              -webkit-box-orient: vertical;
            }
            
            .notification-time {
              color: rgba(0, 0, 0, 0.45);
              font-size: 12px;
            }
          }
        }
        
        .no-notification {
          padding: 50px 0;
          text-align: center;
        }
      }
      
      .notification-footer {
        padding: 10px 16px;
        text-align: center;
        border-top: 1px solid #f0f0f0;
        background: #fafafa;
        
        a {
          color: #1890ff;
          cursor: pointer;
          font-size: 13px;
          display: inline-flex;
          align-items: center;
          transition: all 0.3s ease;
          
          &:hover {
            color: #40a9ff;
          }
        }
      }
    }
  }
}

.sider {
  .logo {
    height: 48px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(255, 255, 255, 0.1);
    
    h1 {
      color: white;
      margin: 0;
      font-size: 18px;
      font-weight: 600;
      transition: all 0.3s;
    }
  }
}

.content-layout {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.content {
  flex: 1;
  margin: 16px;
  padding: 24px;
  background: #fff;
  min-height: 0;
  border-radius: 4px;
  overflow-y: auto;
}

.footer {
  text-align: center;
  color: rgba(0, 0, 0, 0.45);
  background: #fff;
  padding: 16px 50px;
  flex-shrink: 0;
}
</style>

<style lang="less">
// 全局样式 - 用于 popover（因为 popover 渲染到 body 下）
.notification-popover-wrapper {
  .notification-popover {
    .notification-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 16px;
      border-bottom: 1px solid #f0f0f0;
      
      .header-left {
        display: flex;
        align-items: center;
        gap: 8px;
        
        .title {
          font-weight: 600;
          font-size: 14px;
          color: rgba(0, 0, 0, 0.85);
        }
      }
      
      .mark-all-read {
        color: #1890ff;
        cursor: pointer;
        font-size: 13px;
        transition: all 0.3s ease;
        
        &:hover {
          color: #40a9ff;
        }
      }
    }
    
    .notification-list {
      max-height: 400px;
      overflow-y: auto;
      
      .notification-item {
        padding: 12px 16px;
        cursor: pointer;
        transition: all 0.3s ease;
        border-bottom: 1px solid #f5f5f5;
        
        &:hover {
          background-color: #f5f5f5;
        }
        
        .notification-content {
          .notification-title {
            font-weight: 500;
            font-size: 14px;
            color: rgba(0, 0, 0, 0.85);
            margin-bottom: 6px;
            line-height: 1.5;
          }
          
          .notification-message {
            color: rgba(0, 0, 0, 0.65);
            font-size: 13px;
            line-height: 1.6;
            margin-bottom: 6px;
            overflow: hidden;
            text-overflow: ellipsis;
            display: -webkit-box;
            -webkit-line-clamp: 2;
            -webkit-box-orient: vertical;
          }
          
          .notification-time {
            color: rgba(0, 0, 0, 0.45);
            font-size: 12px;
          }
        }
      }
      
      .no-notification {
        padding: 50px 0;
        text-align: center;
      }
    }
    
    .notification-footer {
      padding: 10px 16px;
      text-align: center;
      border-top: 1px solid #f0f0f0;
      background: #fafafa;
      
      a {
        color: #1890ff;
        cursor: pointer;
        font-size: 13px;
        display: inline-flex;
        align-items: center;
        transition: all 0.3s ease;
        
        &:hover {
          color: #40a9ff;
        }
      }
    }
  }
}
</style>
