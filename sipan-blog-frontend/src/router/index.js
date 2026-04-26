import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
  },
  {
    path: '/realname',
    name: 'Realname',
    component: () => import('@/views/Realname.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/post/create',
    name: 'PostCreate',
    component: () => import('@/views/PostEditor.vue'),
    meta: { requiresAuth: true, requiresRealname: true },
  },
  {
    path: '/post/edit/:id',
    name: 'PostEdit',
    component: () => import('@/views/PostEditor.vue'),
    meta: { requiresAuth: true, requiresRealname: true },
  },
  {
    path: '/post/:id',
    name: 'PostDetail',
    component: () => import('@/views/PostDetail.vue'),
  },
  {
    path: '/my-posts',
    name: 'MyPosts',
    component: () => import('@/views/MyPosts.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/Profile.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/latest',
    name: 'LatestPosts',
    component: () => import('@/views/LatestPosts.vue'),
  },
  {
    path: '/hot',
    name: 'HotPosts',
    component: () => import('@/views/HotPosts.vue'),
  },
  {
    path: '/search',
    name: 'SearchResults',
    component: () => import('@/views/SearchResults.vue'),
  },
]

const router = createRouter({
  history: createWebHistory('/blog/'),
  routes,
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()

  // 需要认证的路由
  if (to.meta.requiresAuth && !userStore.isLoggedIn()) {
    next({ name: 'Login', query: { redirect: to.fullPath } })
    return
  }

  // 需要实名认证的路由
  // 注意：只有当用户已登录但 userInfo 存在时才检查实名状态
  // 如果 userInfo 为 null（比如刷新页面），允许通过，由页面组件自行处理
  if (to.meta.requiresRealname && userStore.isLoggedIn()) {
    // 如果 userInfo 还未加载，先允许通过，由页面组件负责加载
    if (!userStore.userInfo) {
      console.warn('用户信息未加载，允许访问，由页面组件负责加载')
      next()
      return
    }
    
    // 已加载用户信息但未实名认证
    if (!userStore.isRealnameVerified()) {
      next({ name: 'Realname', query: { redirect: to.fullPath } })
      return
    }
  }

  next()
})

export default router
