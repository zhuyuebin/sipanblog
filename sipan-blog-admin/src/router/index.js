import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/redirect/:path(.*)',
    name: 'Redirect',
    component: () => import('@/views/Redirect.vue')
  },
  {
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard/index.vue'),
        meta: { key: 'dashboard', parentKey: '', title: '控制台' }
      },
      // 用户管理
      {
        path: 'user/list',
        name: 'UserList',
        component: () => import('@/views/User/UserList.vue'),
        meta: { key: 'user-list', parentKey: 'user', title: '用户列表' }
      },
      {
        path: 'user/role',
        name: 'RoleList',
        component: () => import('@/views/User/RoleList.vue'),
        meta: { key: 'role-list', parentKey: 'user', title: '角色管理' }
      },
      {
        path: 'user/permission',
        name: 'PermissionList',
        component: () => import('@/views/User/PermissionList.vue'),
        meta: { key: 'permission-list', parentKey: 'user', title: '权限管理' }
      },
      {
        path: 'user/profile',
        name: 'UserProfile',
        component: () => import('@/views/User/Profile.vue'),
        meta: { key: 'user-profile', parentKey: '', title: '个人中心' }
      },
      // 博客管理
      {
        path: 'blog/post',
        name: 'BlogPost',
        component: () => import('@/views/Blog/PostList.vue'),
        meta: { key: 'post-list', parentKey: 'blog', title: '文章列表' }
      },
      {
        path: 'blog/tag',
        name: 'BlogTag',
        component: () => import('@/views/Blog/TagList.vue'),
        meta: { key: 'tag-list', parentKey: 'blog', title: '标签管理' }
      },
      {
        path: 'blog/comment',
        name: 'BlogComment',
        component: () => import('@/views/Blog/CommentList.vue'),
        meta: { key: 'comment-list', parentKey: 'blog', title: '评论管理' }
      },
      {
        path: 'blog/report',
        name: 'BlogReport',
        component: () => import('@/views/Blog/ReportList.vue'),
        meta: { key: 'report-list', parentKey: 'blog', title: '举报管理' }
      },
      {
        path: 'blog/like',
        name: 'BlogLike',
        component: () => import('@/views/Blog/LikeList.vue'),
        meta: { key: 'like-list', parentKey: 'blog', title: '点赞管理' }
      },
      // 多媒体资源管理
      {
        path: 'media/image',
        name: 'MediaImage',
        component: () => import('@/views/Media/ImageList.vue'),
        meta: { key: 'image-list', parentKey: 'media', title: '图片资源' }
      },
      {
        path: 'media/file',
        name: 'MediaFile',
        component: () => import('@/views/Media/FileList.vue'),
        meta: { key: 'file-list', parentKey: 'media', title: '文件资源' }
      },
      // 数据分析
      {
        path: 'analysis/comment',
        name: 'CommentAnalysis',
        component: () => import('@/views/Analysis/CommentAnalysis.vue'),
        meta: { key: 'comment-analysis', parentKey: 'analysis', title: '评论数据分析' }
      },
      {
        path: 'analysis/reader-interest',
        name: 'ReaderInterestAnalysis',
        component: () => import('@/views/Analysis/ReaderInterestAnalysis.vue'),
        meta: { key: 'reader-interest-analysis', parentKey: 'analysis', title: '读者兴趣迁移分析' }
      },
      // 系统管理
      {
        path: 'system/audit',
        name: 'RealnameAudit',
        component: () => import('@/views/System/AuditList.vue'),
        meta: { key: 'audit-list', parentKey: 'system', title: '实名认证审核' }
      },
      {
        path: 'system/realname',
        name: 'RealnameList',
        component: () => import('@/views/System/RealnameList.vue'),
        meta: { key: 'realname-list', parentKey: 'system', title: '实名用户管理' }
      },
      {
        path: 'system/log',
        name: 'OperLog',
        component: () => import('@/views/System/LogList.vue'),
        meta: { key: 'log-list', parentKey: 'system', title: '操作日志' }
      },
      {
        path: 'system/notification',
        name: 'Notification',
        component: () => import('@/views/System/NotificationList.vue'),
        meta: { key: 'notification-list', parentKey: 'system', title: '通知管理' }
      },
      {
        path: 'system/sensitive-word',
        name: 'SensitiveWordList',
        component: () => import('@/views/System/SensitiveWordList.vue'),
        meta: { key: 'sensitive-word-list', parentKey: 'dictionary', title: '评论敏感词管理' }
      },
      {
        path: 'system/monitor',
        name: 'ServerMonitor',
        component: () => import('@/views/System/ServerMonitor.vue'),
        meta: { key: 'server-monitor', parentKey: '', title: '服务器监控' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/Exception/404.vue')
  }
]

const router = createRouter({
  history: createWebHistory('/admin/'),
  routes
})

// 路由守卫
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 思泮博客` : '思泮博客后台管理系统'
  
  // 判断是否已登录
  if (userStore.isLoggedIn) {
    if (to.path === '/login') {
      // 已登录则跳转到首页
      next('/')
    } else {
      // 检查是否有用户信息，没有则获取
      if (!userStore.userInfo) {
        try {
          // 调用接口获取用户信息
          const { getCurrentUser } = await import('@/api/auth')
          const res = await getCurrentUser()
          if (res.code === 200) {
            userStore.setUserInfo(res.data)
            
            // 【联合校验】检查用户是否有权限访问后台（需要同时满足 userType 和 role 条件）
            if (!userStore.canAccessAdminPanel) {
              // 没有权限，不允许访问后台
              console.warn('用户没有后台管理权限，拒绝访问:', res.data.username, 
                          'userType:', res.data.userType, 'roles:', res.data.roles)
              userStore.logout()
              next('/login')
              return
            }
          }
          next()
        } catch (error) {
          console.error('获取用户信息失败:', error)
          userStore.logout()
          next('/login')
        }
      } else {
        // 已有用户信息，检查角色权限
        // 【联合校验】需要同时满足 userType=3 且有 ADMIN 角色
        if (!userStore.canAccessAdminPanel) {
          // 没有权限，不允许访问后台
          console.warn('用户没有后台管理权限，拒绝访问:', userStore.username,
                      'userType:', userStore.userType, 'roles:', userStore.roles)
          userStore.logout()
          next('/login')
          return
        }
        
        next()
      }
    }
  } else {
    // 未登录
    if (to.path === '/login') {
      next()
    } else {
      next('/login')
    }
  }
})

export default router
