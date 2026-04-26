# 思泮博客系统 (SipanBlogSystem) - 项目架构设计文档

> **版本**: v1.2.4  
> **技术栈**: Spring Boot 3.5 + Vue 3 + MySQL 8.0  
> **文档日期**: 2026-04-17

---

## 📋 目录

- [1. 项目概述](#1-项目概述)
- [2. 整体架构设计](#2-整体架构设计)
- [3. 后端架构与实现](#3-后端架构与实现)
- [4. 前端架构与实现](#4-前端架构与实现)
- [5. 数据库设计](#5-数据库设计)
- [6. 接口设计规范](#6-接口设计规范)
- [7. 生产环境部署](#7-生产环境部署)
- [8. Nginx 反向代理配置](#8-nginx-反向代理配置)
- [9. HTTPS 证书配置](#9-https-证书配置)
- [10. 安全设计](#10-安全设计)

---

## 1. 项目概述

### 1.1 项目简介

思泮博客系统是一个基于前后端分离架构的现代化博客平台，包含用户前台、后台管理系统和 RESTful API 服务端。系统支持用户注册登录、实名认证、博客发布审核、评论互动、点赞收藏、媒体资源管理等核心功能。

### 1.2 核心特性

- ✅ **多角色权限体系**: 注册用户、实名用户、管理员三级权限模型
- ✅ **内容审核机制**: 博客文章发布前需经过管理员审核
- ✅ **实名认证系统**: AES 加密存储身份证信息，管理员审核认证
- ✅ **RBAC 权限控制**: 基于角色的访问控制，细粒度权限管理
- ✅ **文件上传管理**: 支持头像、文章图片、附件上传，元数据入库
- ✅ **消息通知系统**: 评论回复、审核结果等实时通知
- ✅ **防作弊机制**: 热度分数算法防止刷榜行为
- ✅ **操作日志审计**: 完整的系统操作日志记录

### 1.3 技术选型

#### 后端技术栈
| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 17 | LTS 长期支持版本 |
| Spring Boot | 3.5.11 | 核心框架 |
| MyBatis-Plus | 3.5.9 | ORM 框架 |
| MySQL | 8.0+ | 关系型数据库 |
| JWT (jjwt) | 0.12.5 | Token 认证 |
| Spring Security | 内置 | 安全框架 |
| Hutool | 5.8.26 | Java 工具类库 |
| SpringDoc OpenAPI | 2.3.0 | API 文档生成 |

#### 前端技术栈
| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.4.0 | 渐进式 JavaScript 框架 |
| Vite | 5.0.12 | 下一代前端构建工具 |
| Ant Design Vue | 4.1.0 | UI 组件库 |
| Vue Router | 4.2.5 | 路由管理 |
| Pinia | 2.1.7 | 状态管理 |
| Axios | 1.6.5 | HTTP 客户端 |
| Markdown-it | 14.0.0 | Markdown 渲染 |
| Vditor | 3.10.5 | Markdown 编辑器（仅前台） |
| JSEncrypt | 3.5.4 | RSA 加密（仅前台） |

---

## 2. 整体架构设计

### 2.1 系统架构图

```
┌─────────────────────────────────────────────────────────────┐
│                        用户层                                 │
│  ┌──────────────────┐         ┌──────────────────┐          │
│  │   前台用户端      │         │   后台管理端      │          │
│  │  (sipan-blog-    │         │  (sipan-blog-    │          │
│  │   frontend)      │         │   admin)         │          │
│  └────────┬─────────┘         └────────┬─────────┘          │
│           │                             │                     │
└───────────┼─────────────────────────────┼────────────────────┘
            │                             │
            ▼                             ▼
┌─────────────────────────────────────────────────────────────┐
│                    Nginx 反向代理层                           │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  /blog/*  → 前台静态资源                              │   │
│  │  /admin/* → 后台静态资源                              │   │
│  │  /api/*   → 后端 API (http://127.0.0.1:8080)        │   │
│  │  /files/* → 用户上传文件                              │   │
│  └──────────────────────────────────────────────────────┘   │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                  Spring Boot 应用层 (8080)                   │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  Controller 层 (REST API)                            │   │
│  │  ├─ AuthController        - 认证授权                 │   │
│  │  ├─ BlogPostController    - 博客文章                 │   │
│  │  ├─ BlogCommentController - 评论管理                 │   │
│  │  ├─ UserController        - 用户管理                 │   │
│  │  ├─ FileUploadController  - 文件上传                 │   │
│  │  ├─ RealnameController    - 实名认证                 │   │
│  │  └─ ...                                              │   │
│  ├──────────────────────────────────────────────────────┤   │
│  │  Service 层 (业务逻辑)                               │   │
│  │  ├─ AuthService           - 认证服务                 │   │
│  │  ├─ BlogPostService       - 文章服务                 │   │
│  │  ├─ UserService           - 用户服务                 │   │
│  │  └─ ...                                              │   │
│  ├──────────────────────────────────────────────────────┤   │
│  │  Mapper 层 (数据访问)                                │   │
│  │  └─ MyBatis-Plus + XML 映射                         │   │
│  └──────────────────────────────────────────────────────┘   │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                      数据存储层                              │
│  ┌──────────────────┐    ┌──────────────────────┐          │
│  │   MySQL 8.0      │    │  文件系统             │          │
│  │  (sipanblog-     │    │  /opt/sipanblogapp/  │          │
│  │   system)        │    │  upload-files/       │          │
│  └──────────────────┘    └──────────────────────┘          │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 项目结构

```
sipanBlogSystem/
├── sipan-blog-frontend/          # 前台用户端 (Vue 3)
│   ├── src/
│   │   ├── api/                  # API 接口封装
│   │   ├── components/           # 公共组件
│   │   ├── router/               # 路由配置
│   │   ├── stores/               # Pinia 状态管理
│   │   ├── views/                # 页面视图
│   │   └── utils/                # 工具函数
│   ├── vite.config.js            # Vite 配置
│   └── package.json
│
├── sipan-blog-admin/             # 后台管理端 (Vue 3)
│   ├── src/
│   │   ├── api/                  # API 接口封装
│   │   ├── layouts/              # 布局组件
│   │   ├── router/               # 路由配置
│   │   ├── stores/               # Pinia 状态管理
│   │   ├── views/                # 页面视图
│   │   └── utils/                # 工具函数
│   ├── vite.config.js            # Vite 配置
│   └── package.json
│
├── src/main/java/                # 后端源码
│   └── com/sipanblog/sipanblogsystem/
│       ├── Component/            # Spring 组件
│       ├── Config/               # 配置类
│       ├── Controller/           # 控制器层 (18个)
│       ├── DTO/                  # 数据传输对象 (23个)
│       ├── Entity/               # 实体类 (18个)
│       ├── Enum/                 # 枚举类 (16个)
│       ├── Exception/            # 异常处理
│       ├── Filter/               # 过滤器
│       ├── Mapper/               # 数据访问层 (18个)
│       ├── Service/              # 服务层 (15个)
│       └── Utils/                # 工具类
│
├── src/main/resources/
│   ├── db/                       # 数据库脚本 (36个SQL文件)
│   ├── mapper/                   # MyBatis XML 映射
│   ├── application.properties    # 主配置文件
│   ├── application-dev.properties    # 开发环境配置
│   └── application-prod.properties   # 生产环境配置
│
├── upload-files/                 # 文件上传目录
│   ├── avatar/                   # 用户头像
│   ├── postPhoto/                # 文章图片
│   └── postFile/                 # 文章附件
│
├── target/                       # Maven 构建输出
├── pom.xml                       # Maven 配置
├── deploy.sh                     # Linux 部署脚本
├── sipanblog.service             # Systemd 服务配置
└── nginx.conf.example            # Nginx 配置示例
```

---

## 3. 后端架构与实现

### 3.1 分层架构

后端采用经典的三层架构模式：

```
Controller 层 (表现层)
    ↓ 接收 HTTP 请求，参数校验，返回响应
Service 层 (业务逻辑层)
    ↓ 业务逻辑处理，事务控制
Mapper 层 (数据访问层)
    ↓ 数据库 CRUD 操作
```

### 3.2 核心模块说明

#### 3.2.1 认证授权模块 (Auth)

**核心类**: `AuthService`, `AuthController`

**功能特性**:
- 用户名/手机号/邮箱多方式登录
- JWT Token 生成与验证
- 密码 RSA 加密传输 + BCrypt 哈希存储
- 登录失败次数限制
- Token 刷新机制

**关键流程**:
```
前端 RSA 加密密码 → 后端解密 → BCrypt 验证 → 查询 sys_auth_index 
→ 根据 user_type 路由到对应详情表 → 生成 JWT Token
```

#### 3.2.2 用户管理模块 (User)

**核心类**: `UserService`, `UserController`

**用户类型体系**:
- **注册用户** (`user_type=1`): 基础用户，可浏览、评论
- **实名用户** (`user_type=2`): 完成实名认证，可发布文章
- **管理员** (`user_type=3`): 后台管理权限

**数据表关联**:
```
sys_auth_index (统一认证表)
    ├─ user_type=1 → usr_register (注册用户详情)
    ├─ user_type=2 → usr_realname (实名用户详情)
    └─ user_type=3 → usr_admin (管理员详情)
```

#### 3.2.3 博客文章模块 (Blog Post)

**核心类**: `BlogPostService`, `BlogPostController`

**文章状态流转**:
```
草稿(0) → 待审核(1) → 已发布(2)
                ↓
            已拒绝(3)
                ↓
            下架(4)
```

**核心功能**:
- Markdown 内容存储
- 标签关联 (`blog_post_tag_rel`)
- 浏览量、点赞数、评论数统计
- 置顶功能
- 热度分数计算（防作弊算法）

**热度分数算法**:

```java
hotScore = (viewCount * 0.3 + likeCount * 0.5 + commentCount * 0.2) 
           * timeDecayFactor
```

#### 3.2.4 评论系统模块 (Comment)

**核心类**: `BlogCommentService`, `BlogCommentController`

**特性**:
- 树形评论结构（支持回复）
- 评论状态管理（正常、隐藏、删除）
- 评论举报功能 (`blog_comment_report`)
- 软删除机制

**数据结构**:
```json
{
  "id": "uuid",
  "post_id": "文章ID",
  "parent_id": "父评论ID (null为根评论)",
  "user_id": "评论者ID",
  "content": "评论内容",
  "status": 1, // 0-隐藏, 1-正常, 2-删除
  "children": [...] // 子评论列表
}
```

#### 3.2.5 文件上传模块 (File Upload)

**核心类**: `FileUploadController`, `MediaResourceController`

**支持的上传类型**:
- 头像 (`avatar/`)
- 文章图片 (`postPhoto/`)
- 文章附件 (`postFile/`)

**文件命名规则**:
```
{username}/{year}/{month}/{day}/{uuid}.{ext}
示例: zhuyuebin/2026/04/17/5256d26091074ffaaa1572e2a2e7cf78.xlsx
```

**元数据入库**:
所有上传文件均在 `sys_resource` 表中记录元数据：
- 文件名、路径、大小、MIME 类型
- 上传者、上传时间
- 业务关联 ID

**云存储支持**:
通过配置 `file.upload.use-cloud-storage=true` 可切换至云存储（阿里云 OSS、腾讯云 COS 等）。

#### 3.2.6 实名认证模块 (Realname)

**核心类**: `RealnameService`, `RealnameAuditService`

**认证流程**:
```
用户提交实名信息 → AES 加密身份证号 → 存入 usr_realname 
→ 状态设为"审核中"(0) → 管理员审核 → 通过(1)/拒绝(2)
```

**安全措施**:
- 身份证号 AES-256 加密存储
- 唯一性校验（一人一证）
- 管理员审核操作日志记录

#### 3.2.7 权限管理模块 (RBAC)

**核心类**: `PermissionService`, `RoleService`

**权限模型**:
```
用户 ←→ 角色 ←→ 权限
(sys_user_role_rel)  (sys_role_permission_rel)
```

**权限类型**:
- 菜单权限 (`type=1`)
- 按钮/操作权限 (`type=2`)
- 接口权限 (`type=3`)

**数据范围**:
- 全部数据 (`data_scope=1`)
- 本部门数据 (`data_scope=2`)
- 仅自己数据 (`data_scope=3`)

#### 3.2.8 消息通知模块 (Notification)

**核心类**: `NotificationService`, `NotificationController`

**通知类型**:
- 评论回复通知
- 文章审核结果通知
- 系统公告

**存储**: `sys_notification` 表，支持已读/未读状态管理

#### 3.2.9 操作日志模块 (OperLog)

**核心类**: `OperLogService`, `OperLogController`

**记录内容**:
- 操作用户、操作时间、操作 IP
- 操作模块、操作方法
- 请求参数、响应结果
- 执行时长、异常信息

**表结构**: `sys_oper_log`

### 3.3 核心技术实现

#### 3.3.1 JWT 认证机制

**Token 结构**:
```json
{
  "userId": "uuid",
  "username": "zhangsan",
  "userType": 2,
  "roles": ["USER", "REALNAME"],
  "exp": 1713340800,
  "iat": 1713333600
}
```

**配置参数**:
- 有效期: 7200 秒 (2 小时)
- 刷新令牌有效期: 604800 秒 (7 天)
- 密钥: 至少 32 位随机字符串

#### 3.3.2 密码加密方案

**双重加密**:

1. **传输层**: 前端使用 RSA 公钥加密密码
2. **存储层**: 后端使用 BCrypt 哈希存储

**RSA 密钥管理**:

- 私钥配置在 `application.properties`
- 公钥通过 `/api/auth/public-key` 接口提供给前端

#### 3.3.3 MyBatis-Plus 自动填充

**配置类**: `MetaObjectHandler`

**自动填充字段**:
- `create_time`: 创建时间
- `update_time`: 更新时间
- `deleted`: 逻辑删除标记
- `version`: 乐观锁版本号

#### 3.3.4 全局异常处理

**异常类**: `GlobalExceptionHandler`

**统一响应格式**:
```json
{
  "code": 200,
  "message": "success",
  "data": {...},
  "timestamp": 1713340800000
}
```

**错误码规范**:
- `200`: 成功
- `400`: 请求参数错误
- `401`: 未认证
- `403`: 无权限
- `404`: 资源不存在
- `500`: 服务器内部错误

#### 3.3.5 跨域配置 (CORS)

**配置类**: `CorsConfig`

**允许的来源**:
- 开发环境: `http://localhost:3000`, `http://localhost:5173`
- 生产环境: 配置的域名

---

## 4. 前端架构与实现

### 4.1 前台用户端 (sipan-blog-frontend)

#### 4.1.1 项目结构

```
sipan-blog-frontend/src/
├── api/                    # API 接口封装
│   ├── auth.js            # 认证接口
│   ├── blog.js            # 博客接口
│   ├── comment.js         # 评论接口
│   ├── notification.js    # 通知接口
│   ├── realname.js        # 实名接口
│   ├── resource.js        # 资源接口
│   └── user.js            # 用户接口
│
├── components/             # 公共组件
│   ├── CommentList.vue    # 评论列表
│   ├── CommentTreeItem.vue # 评论树节点
│   ├── NotificationPanel.vue # 通知面板
│   ├── SystemSettings.vue  # 系统设置
│   └── TagSelectorModal.vue # 标签选择器
│
├── router/                 # 路由配置
│   └── index.js
│
├── stores/                 # Pinia 状态管理
│   └── user.js            # 用户状态
│
├── views/                  # 页面视图
│   ├── Home.vue           # 首页
│   ├── HotPosts.vue       # 热门文章
│   ├── LatestPosts.vue    # 最新文章
│   ├── Login.vue          # 登录页
│   ├── Register.vue       # 注册页
│   ├── PostDetail.vue     # 文章详情
│   ├── PostEditor.vue     # 文章编辑器
│   ├── MyPosts.vue        # 我的文章
│   ├── Profile.vue        # 个人中心
│   ├── Realname.vue       # 实名认证
│   └── SearchResults.vue  # 搜索结果
│
├── utils/                  # 工具函数
│   ├── request.js         # Axios 封装
│   ├── rsa.js             # RSA 加密
│   └── avatar.js          # 头像处理
│
└── styles/                 # 全局样式
    └── index.less
```

#### 4.1.2 核心功能实现

**1. 路由守卫**
```javascript
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  if (to.meta.requiresAuth && !userStore.token) {
    next('/login')
  } else {
    next()
  }
})
```

**2. 请求拦截器**
```javascript
// 自动添加 Token
request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 统一错误处理
request.interceptors.response.use(
  response => response.data,
  error => {
    if (error.response?.status === 401) {
      // Token 过期，跳转登录
      userStore.logout()
      router.push('/login')
    }
    return Promise.reject(error)
  }
)
```

**3. Markdown 编辑器集成**
```vue
<template>
  <div id="vditor"></div>
</template>

<script setup>
import Vditor from 'vditor'
import 'vditor/dist/index.css'

onMounted(() => {
  new Vditor('vditor', {
    height: 500,
    mode: 'ir', // 即时渲染模式
    cache: { enable: false },
    upload: {
      url: '/api/upload/image',
      success: (editor, msg) => {
        // 插入图片
      }
    }
  })
})
</script>
```

**4. 评论树形结构**
```vue
<CommentTreeItem 
  v-for="comment in comments" 
  :key="comment.id"
  :comment="comment"
  @reply="handleReply"
/>
```

#### 4.1.3 构建配置

**Vite 配置要点**:
- `base: '/blog/'`: 部署到子目录
- 代码分割优化:
  - `vue-vendor`: Vue 核心库
  - `antd-vendor`: Ant Design 组件
  - `markdown-vendor`: Markdown 相关
  - `utils-vendor`: 工具库
- 开发代理: `/api` → `http://127.0.0.1:8080`

---

### 4.2 后台管理端 (sipan-blog-admin)

#### 4.2.1 项目结构

```
sipan-blog-admin/src/
├── api/                    # API 接口封装
│   ├── auth.js            # 认证接口
│   ├── blog.js            # 博客管理
│   ├── dashboard.js       # 仪表盘
│   ├── media.js           # 媒体资源
│   ├── permission.js      # 权限管理
│   ├── role.js            # 角色管理
│   ├── system.js          # 系统设置
│   └── user.js            # 用户管理
│
├── components/             # 公共组件
│   ├── Form/              # 表单组件
│   └── Table/             # 表格组件
│
├── layouts/                # 布局组件
│   └── BasicLayout.vue    # 基础布局（侧边栏+顶栏）
│
├── router/                 # 路由配置
│   └── index.js
│
├── stores/                 # Pinia 状态管理
│   └── user.js            # 用户状态
│
├── views/                  # 页面视图
│   ├── Dashboard/         # 仪表盘
│   │   └── Index.vue
│   ├── User/              # 用户管理
│   │   ├── UserList.vue   # 用户列表
│   │   ├── RealnameAudit.vue # 实名审核
│   │   └── ...
│   ├── Blog/              # 博客管理
│   │   ├── PostList.vue   # 文章列表
│   │   ├── PostAudit.vue  # 文章审核
│   │   ├── CommentList.vue # 评论管理
│   │   ├── TagList.vue    # 标签管理
│   │   └── ReportList.vue # 举报管理
│   ├── Media/             # 媒体管理
│   │   ├── ResourceList.vue # 资源列表
│   │   └── UploadManager.vue # 上传管理
│   ├── System/            # 系统管理
│   │   ├── RoleList.vue   # 角色管理
│   │   ├── PermissionList.vue # 权限管理
│   │   ├── OperLog.vue    # 操作日志
│   │   └── Settings.vue   # 系统设置
│   └── Login.vue          # 登录页
│
├── utils/                  # 工具函数
│   └── request.js         # Axios 封装
│
└── styles/                 # 全局样式
    └── index.less
```

#### 4.2.2 核心功能实现

**1. 动态路由加载**
```javascript
// 根据用户权限动态生成路由
const routes = permissionList.map(item => ({
  path: item.route,
  name: item.permissionCode,
  component: () => import(`@/views/${item.component}.vue`),
  meta: {
    title: item.permissionName,
    icon: item.icon
  }
}))
```

**2. 仪表盘数据统计**
```javascript
// 获取统计数据
const stats = await dashboardApi.getStats()
// 使用 ECharts 渲染图表
const chart = echarts.init(chartRef.value)
chart.setOption({
  series: [{
    type: 'line',
    data: stats.viewTrend
  }]
})
```

**3. 文章审核流程**
```vue
<a-table :dataSource="posts" :columns="columns">
  <template #bodyCell="{ column, record }">
    <template v-if="column.key === 'action'">
      <a-button @click="handleAudit(record, 2)">通过</a-button>
      <a-button @click="handleAudit(record, 3)">拒绝</a-button>
    </template>
  </template>
</a-table>
```

**4. 批量操作**
```javascript
const handleBatchDelete = async () => {
  const selectedKeys = tableState.selectedRowKeys
  await blogApi.batchDelete(selectedKeys)
  message.success('删除成功')
  refreshTable()
}
```

#### 4.2.3 构建配置

**Vite 配置要点**:
- `base: '/admin/'`: 部署到子目录
- 代码分割:
  - `ant-design-vue`: UI 组件库
  - `vue-vendor`: Vue 核心库
- 开发代理: `/api` → `http://127.0.0.1:8080`

---

## 5. 数据库设计

### 5.1 数据库概览

**数据库名**: `sipanblogsystem`  
**字符集**: `utf8mb4`  
**排序规则**: `utf8mb4_unicode_ci`  
**引擎**: InnoDB

### 5.2 数据表详细清单

#### 5.2.1 用户认证相关表

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `sys_auth_index` | 统一用户认证索引表 | `id`, `username`, `phone`, `email`, `HashPassword`, `user_type`, `biz_user_id`, `status` |
| `usr_register` | 注册用户详情表 | `id`, `nickname`, `email`, `phone`, `bio` |
| `usr_realname` | 实名用户详情表 | `id`, `nickname`, `real_name`, `id_card`(AES加密), `certification_status` |
| `usr_admin` | 管理员详情表 | `id`, `admin_name`, `avatar`, `role_code`, `data_scope` |

**关联关系**:
```sql
sys_auth_index.id = usr_register.id (当 user_type=1)
sys_auth_index.id = usr_realname.id (当 user_type=2)
sys_auth_index.id = usr_admin.id (当 user_type=3)
```

#### 5.2.2 权限管理相关表

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `sys_role` | 角色表 | `id`, `role_code`, `role_name`, `description` |
| `sys_permission` | 权限表 | `id`, `permission_code`, `permission_name`, `type`, `parent_id`, `route` |
| `sys_user_role_rel` | 用户角色关联表 | `id`, `user_id`, `role_id` |
| `sys_role_permission_rel` | 角色权限关联表 | `id`, `role_id`, `permission_id` |

#### 5.2.3 博客内容相关表

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `blog_post` | 博客文章表 | `id`, `post_no`, `user_id`, `title`, `content`, `status`, `view_count`, `like_count`, `comment_count`, `is_top` |
| `blog_tag` | 标签表 | `id`, `tag_name`, `tag_code`, `description` |
| `blog_post_tag_rel` | 文章标签关联表 | `id`, `post_id`, `tag_id` |
| `blog_comment` | 评论表 | `id`, `post_id`, `parent_id`, `user_id`, `content`, `status` |
| `blog_comment_report` | 评论举报表 | `id`, `comment_id`, `reporter_id`, `reason`, `status` |
| `blog_like_record` | 点赞记录表 | `id`, `user_id`, `target_id`, `target_type`, `deleted` |
| `blog_access_log` | 访问日志表 | `id`, `post_id`, `user_id`, `ip`, `access_time` |

#### 5.2.4 系统功能相关表

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `sys_resource` | 资源文件表 | `id`, `file_name`, `file_path`, `file_size`, `mime_type`, `uploader_id`, `upload_time` |
| `sys_notification` | 消息通知表 | `id`, `user_id`, `title`, `content`, `type`, `is_read` |
| `sys_oper_log` | 操作日志表 | `id`, `username`, `module`, `method`, `params`, `result`, `ip`, `operate_time` |

### 5.3 核心表结构详解

#### 5.3.1 sys_auth_index (统一认证表)

```sql
CREATE TABLE `sys_auth_index` (
  `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
  `username` VARCHAR(50) DEFAULT NULL COMMENT '用户名',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像',
  `HashPassword` VARCHAR(256) NOT NULL COMMENT 'BCrypt 加密密码',
  `user_type` TINYINT NOT NULL COMMENT '1-注册, 2-实名, 3-管理员',
  `biz_user_id` CHAR(36) NOT NULL COMMENT '对应详情表的ID',
  `status` TINYINT DEFAULT 1 COMMENT '0-封禁, 1-正常',
  `last_login_time` DATETIME DEFAULT NULL,
  `last_login_ip` VARCHAR(50) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  `version` INT DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_email` (`email`),
  KEY `idx_biz_user` (`user_type`, `biz_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**设计亮点**:
- 单一入口统一管理所有用户类型
- 唯一索引保证登录凭证不重复
- 联合索引优化用户类型查询

#### 5.3.2 blog_post (博客文章表)

```sql
CREATE TABLE `blog_post` (
  `id` CHAR(36) NOT NULL,
  `post_no` VARCHAR(64) NOT NULL COMMENT '业务编号',
  `user_id` CHAR(36) NOT NULL COMMENT '作者ID',
  `title` VARCHAR(200) NOT NULL,
  `summary` VARCHAR(500) DEFAULT NULL,
  `content` LONGTEXT NOT NULL,
  `cover_image` VARCHAR(255) DEFAULT NULL,
  `view_count` BIGINT DEFAULT 0,
  `like_count` BIGINT DEFAULT 0,
  `comment_count` BIGINT DEFAULT 0,
  `status` TINYINT DEFAULT 1 COMMENT '0-草稿, 1-待审核, 2-已发布, 3-已拒绝, 4-下架',
  `is_top` TINYINT DEFAULT 0,
  `can_comment` TINYINT DEFAULT 1,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `publish_time` DATETIME DEFAULT NULL,
  `deleted` TINYINT DEFAULT 0,
  `version` INT DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_no` (`post_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**索引优化**:
- `uk_post_no`: 业务编号唯一，用于 URL 友好访问
- `idx_user_id`: 快速查询用户的文章
- `idx_status`: 审核状态筛选
- `idx_create_time`: 时间排序

#### 5.3.3 usr_realname (实名用户表)

```sql
CREATE TABLE `usr_realname` (
  `id` CHAR(36) NOT NULL,
  `nickname` VARCHAR(50) DEFAULT NULL,
  `email` VARCHAR(100) DEFAULT NULL,
  `phone` VARCHAR(20) NOT NULL,
  `real_name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
  `id_card` VARCHAR(64) NOT NULL COMMENT '身份证号 (AES加密)',
  `certification_status` TINYINT DEFAULT 1 COMMENT '0-审核中, 1-已通过, 2-拒绝',
  `certification_time` DATETIME DEFAULT NULL,
  `bio` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  `version` INT DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_id_card` (`id_card`),
  KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**安全设计**:
- 身份证号 AES-256 加密存储
- 唯一索引防止重复认证
- 审核状态追踪

### 5.4 软删除机制

所有表均采用逻辑删除：
- 字段: `deleted` (TINYINT, 默认 0)
- 0: 未删除
- 1: 已删除

MyBatis-Plus 自动过滤已删除记录。

### 5.5 乐观锁机制

所有表均包含 `version` 字段：
- 更新时自动递增
- 防止并发修改冲突

---

## 6. 接口设计规范

### 6.1 RESTful API 规范

#### 6.1.1 URL 命名规范

```
GET    /api/blog/posts          # 获取文章列表
GET    /api/blog/posts/{id}     # 获取文章详情
POST   /api/blog/posts          # 创建文章
PUT    /api/blog/posts/{id}     # 更新文章
DELETE /api/blog/posts/{id}     # 删除文章
```

#### 6.1.2 统一响应格式

**成功响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": "uuid",
    "title": "文章标题"
  },
  "timestamp": 1713340800000
}
```

**失败响应**:
```json
{
  "code": 400,
  "message": "参数错误: 标题不能为空",
  "data": null,
  "timestamp": 1713340800000
}
```

**分页响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [...],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  },
  "timestamp": 1713340800000
}
```

### 6.2 核心接口清单

#### 6.2.1 认证接口 (Auth)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/auth/login` | POST | 用户登录 |
| `/api/auth/register` | POST | 用户注册 |
| `/api/auth/logout` | POST | 退出登录 |
| `/api/auth/refresh` | POST | 刷新 Token |
| `/api/auth/public-key` | GET | 获取 RSA 公钥 |
| `/api/auth/userinfo` | GET | 获取当前用户信息 |

#### 6.2.2 博客接口 (Blog)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/blog/posts` | GET | 获取文章列表 |
| `/api/blog/posts/{id}` | GET | 获取文章详情 |
| `/api/blog/posts` | POST | 创建文章 |
| `/api/blog/posts/{id}` | PUT | 更新文章 |
| `/api/blog/posts/{id}` | DELETE | 删除文章 |
| `/api/blog/posts/{id}/audit` | POST | 审核文章 |
| `/api/blog/tags` | GET | 获取标签列表 |
| `/api/blog/hot` | GET | 获取热门文章 |
| `/api/blog/latest` | GET | 获取最新文章 |

#### 6.2.3 评论接口 (Comment)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/blog/comments` | GET | 获取评论列表 |
| `/api/blog/comments` | POST | 发表评论 |
| `/api/blog/comments/{id}` | DELETE | 删除评论 |
| `/api/blog/comments/{id}/report` | POST | 举报评论 |

#### 6.2.4 用户接口 (User)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/user/profile` | GET | 获取个人资料 |
| `/api/user/profile` | PUT | 更新个人资料 |
| `/api/user/avatar` | POST | 上传头像 |
| `/api/user/password` | PUT | 修改密码 |
| `/api/user/my-posts` | GET | 获取我的文章 |

#### 6.2.5 文件上传接口 (Upload)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/upload/avatar` | POST | 上传头像 |
| `/api/upload/image` | POST | 上传图片 |
| `/api/upload/file` | POST | 上传附件 |

#### 6.2.6 管理接口 (Admin)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/admin/users` | GET | 用户列表 |
| `/api/admin/realname/audit` | POST | 实名审核 |
| `/api/admin/posts/audit` | POST | 文章审核 |
| `/api/admin/roles` | GET | 角色列表 |
| `/api/admin/permissions` | GET | 权限列表 |
| `/api/admin/logs` | GET | 操作日志 |

### 6.3 接口鉴权

**JWT Token 传递**:
```http
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**权限注解**:
```java
@PreAuthorize("hasRole('ADMIN')")  // 需要管理员角色
@PreAuthorize("hasPermission('blog:audit')")  // 需要特定权限
```

---

## 7. 生产环境部署

### 7.1 环境要求

#### 7.1.1 服务器配置

| 组件 | 最低配置 | 推荐配置 |
|------|----------|----------|
| CPU | 2 核 | 4 核 |
| 内存 | 4 GB | 8 GB |
| 硬盘 | 50 GB | 100 GB SSD |
| 操作系统 | Ubuntu 24.04 LTS | Ubuntu 24.04 LTS |

#### 7.1.2 软件依赖

- **Java**: OpenJDK 17
- **MySQL**: 8.0+
- **Nginx**: 1.20+
- **Node.js**: 18+ (仅构建时需要)

### 7.2 部署步骤

#### 7.2.1 后端部署

**1. 安装 Java 环境**
```bash
sudo apt update
sudo apt install openjdk-17-jdk -y
java -version  # 验证安装
```

**2. 安装 MySQL**
```bash
sudo apt install mysql-server -y
sudo systemctl enable mysql
sudo systemctl start mysql

# 初始化数据库
mysql -u root -p
CREATE DATABASE sipanblogsystem CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'sipan'@'localhost' IDENTIFIED BY 'your-password';
GRANT ALL PRIVILEGES ON sipanblogsystem.* TO 'sipan'@'localhost';
FLUSH PRIVILEGES;
exit;

# 导入数据库结构
mysql -u sipan -p sipanblogsystem < init.sql
```

**3. 创建应用目录**
```bash
sudo mkdir -p /opt/sipanblogapp
sudo mkdir -p /opt/sipanblogapp/logs
sudo mkdir -p /data/sipanblog/upload-files/{avatar,postPhoto,postFile}
sudo chown -R root:root /opt/sipanblogapp
sudo chown -R root:root /data/sipanblog
```

**4. 上传应用文件**
```bash
# 本地打包
mvn clean package -DskipTests

# 上传到服务器
scp target/sipanBlogSystem-1.2.4.jar user@server:/opt/sipanblogapp/
scp application-prod.properties user@server:/opt/sipanblogapp/
scp deploy.sh user@server:/opt/sipanblogapp/
scp sipanblog.service user@server:/tmp/
```

**5. 配置生产环境**
```bash
cd /opt/sipanblogapp

# 编辑配置文件
vim application-prod.properties
# 修改以下关键配置:
# - spring.datasource.password
# - jwt.secret
# - aes.key
# - file.upload.location=/data/sipanblog/upload-files
```

**6. 使用 Systemd 管理服务**
```bash
# 移动服务文件
sudo mv /tmp/sipanblog.service /etc/systemd/system/

# 重载配置
sudo systemctl daemon-reload

# 启用开机自启
sudo systemctl enable sipanblog

# 启动服务
sudo systemctl start sipanblog

# 查看状态
sudo systemctl status sipanblog

# 查看日志
sudo journalctl -u sipanblog -f
```

#### 7.2.2 前端部署

**1. 构建前台应用**
```bash
cd sipan-blog-frontend

# 安装依赖
npm install

# 配置生产环境变量
cat > .env.production << EOF
VITE_API_BASE_URL=https://your-domain.com/api
VITE_FILE_BASE_URL=https://your-domain.com/files
EOF

# 构建
npm run build
```

**2. 构建后台应用**
```bash
cd sipan-blog-admin

# 安装依赖
npm install

# 配置生产环境变量
cat > .env.production << EOF
VITE_API_BASE_URL=https://your-domain.com/api
VITE_FILE_BASE_URL=https://your-domain.com/files
EOF

# 构建
npm run build
```

**3. 部署到 Nginx**
```bash
# 创建目录
sudo mkdir -p /var/www/sipanblog-frontend
sudo mkdir -p /var/www/sipanblog-admin

# 复制构建产物
cp -r sipan-blog-frontend/dist/* /var/www/sipanblog-frontend/
cp -r sipan-blog-admin/dist/* /var/www/sipanblog-admin/

# 设置权限
sudo chown -R www-data:www-data /var/www/sipanblog-*
```

### 7.3 部署脚本

#### 7.3.1 deploy.sh

```bash
#!/bin/bash
# 思泮博客系统部署脚本

APP_NAME="sipanBlogSystem"
APP_JAR="/opt/sipanblogapp/${APP_NAME}-1.2.4.jar"
APP_DIR="/opt/sipanblogapp"
LOG_FILE="${APP_DIR}/logs/application.log"

start() {
    echo "Starting ${APP_NAME}..."
    nohup java -Xms256m -Xmx512m \
        -Dspring.profiles.active=prod \
        -jar ${APP_JAR} > ${LOG_FILE} 2>&1 &
    echo "${APP_NAME} started."
}

stop() {
    echo "Stopping ${APP_NAME}..."
    PID=$(ps -ef | grep ${APP_JAR} | grep -v grep | awk '{print $2}')
    if [ -n "$PID" ]; then
        kill -15 $PID
        echo "${APP_NAME} stopped."
    else
        echo "${APP_NAME} is not running."
    fi
}

restart() {
    stop
    sleep 3
    start
}

status() {
    PID=$(ps -ef | grep ${APP_JAR} | grep -v grep | awk '{print $2}')
    if [ -n "$PID" ]; then
        echo "${APP_NAME} is running (PID: $PID)"
    else
        echo "${APP_NAME} is not running."
    fi
}

case "$1" in
    start)
        start
        ;;
    stop)
        stop
        ;;
    restart)
        restart
        ;;
    status)
        status
        ;;
    logs)
        tail -f ${LOG_FILE}
        ;;
    *)
        echo "Usage: $0 {start|stop|restart|status|logs}"
        exit 1
        ;;
esac
```

---

## 8. Nginx 反向代理配置

### 8.1 完整配置文件

```nginx
# /etc/nginx/conf.d/sipanblog.conf

# HTTP 服务器
server {
    listen 80;
    server_name your-domain.com;  # 修改为你的域名
    
    charset utf-8;
    access_log /var/log/nginx/sipanblog_access.log;
    error_log /var/log/nginx/sipanblog_error.log;
    
    client_max_body_size 10m;
    
    # ==================== 后端 API 代理 ====================
    location /api/ {
        proxy_pass http://127.0.0.1:8080/;
        
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        proxy_connect_timeout 60s;
        proxy_send_timeout 60s;
        proxy_read_timeout 60s;
        
        proxy_buffering on;
        proxy_buffer_size 4k;
        proxy_buffers 8 4k;
    }
    
    # Swagger 文档
    location /swagger-ui/ {
        proxy_pass http://127.0.0.1:8080/swagger-ui/;
        proxy_set_header Host $host;
    }
    
    location /v3/api-docs {
        proxy_pass http://127.0.0.1:8080/v3/api-docs;
        proxy_set_header Host $host;
    }
    
    # ==================== 静态文件服务 ====================
    location /files/ {
        alias /data/sipanblog/upload-files/;
        
        expires 30d;
        add_header Cache-Control "public, immutable";
        add_header Access-Control-Allow-Origin "*";
        
        autoindex off;
        
        location ~* \.(jpg|jpeg|png|gif|ico|svg|webp)$ {
            expires 90d;
            add_header Cache-Control "public, max-age=7776000";
        }
    }
    
    # ==================== 前台应用 (/blog/) ====================
    location /blog/ {
        alias /var/www/sipanblog-frontend/;
        index index.html;
        
        # Vue Router History 模式支持
        try_files $uri $uri/ /blog/index.html;
        
        location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2|ttf|eot)$ {
            expires 30d;
            add_header Cache-Control "public, immutable";
        }
        
        location ~* \.html$ {
            expires -1;
            add_header Cache-Control "no-cache, no-store, must-revalidate";
        }
    }
    
    # ==================== 后台应用 (/admin/) ====================
    location /admin/ {
        alias /var/www/sipanblog-admin/;
        index index.html;
        
        # Vue Router History 模式支持
        try_files $uri $uri/ /admin/index.html;
        
        location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2|ttf|eot)$ {
            expires 30d;
            add_header Cache-Control "public, immutable";
        }
        
        location ~* \.html$ {
            expires -1;
            add_header Cache-Control "no-cache, no-store, must-revalidate";
        }
    }
    
    # 健康检查
    location /health {
        proxy_pass http://127.0.0.1:8080/actuator/health;
        access_log off;
    }
}
```

### 8.2 配置说明

#### 8.2.1 关键配置项

**1. API 代理**
```nginx
location /api/ {
    proxy_pass http://127.0.0.1:8080/;
    # 注意: 末尾的 / 很重要，确保路径正确转发
}
```

**2. 静态文件服务**
```nginx
location /files/ {
    alias /data/sipanblog/upload-files/;
    # 使用 alias 而非 root，路径会替换 /files/ 部分
}
```

**3. Vue Router History 模式**
```nginx
location /blog/ {
    try_files $uri $uri/ /blog/index.html;
    # 找不到文件时回退到 index.html，由 Vue Router 处理路由
}
```

#### 8.2.2 缓存策略

| 资源类型 | 缓存时间 | 说明 |
|----------|----------|------|
| 图片 | 90 天 | 头像、文章图片 |
| JS/CSS/字体 | 30 天 | 前端静态资源 |
| HTML | 不缓存 | 确保最新版本 |

### 8.3 启用配置

```bash
# 测试配置
sudo nginx -t

# 重载配置
sudo systemctl reload nginx

# 查看状态
sudo systemctl status nginx
```

---

## 9. HTTPS 证书配置

### 9.1 使用 Let's Encrypt 免费证书

#### 9.1.1 安装 Certbot

```bash
# Ubuntu
sudo apt install certbot python3-certbot-nginx -y
```

#### 9.1.2 申请证书

```bash
# 自动配置 Nginx
sudo certbot --nginx -d your-domain.com

# 或仅获取证书
sudo certbot certonly --nginx -d your-domain.com
```

证书文件位置:
- 公钥: `/etc/letsencrypt/live/your-domain.com/fullchain.pem`
- 私钥: `/etc/letsencrypt/live/your-domain.com/privkey.pem`

#### 9.1.3 配置 HTTPS

```nginx
server {
    listen 443 ssl http2;
    server_name your-domain.com;
    
    # SSL 证书
    ssl_certificate /etc/letsencrypt/live/your-domain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/your-domain.com/privkey.pem;
    
    # SSL 优化配置
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    ssl_prefer_server_ciphers on;
    ssl_session_cache shared:SSL:10m;
    ssl_session_timeout 10m;
    
    # HSTS (强制 HTTPS)
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
    
    # 其他配置与 HTTP 相同
    # ... (复制上面的 location 配置)
}

# HTTP 重定向到 HTTPS
server {
    listen 80;
    server_name your-domain.com;
    return 301 https://$server_name$request_uri;
}
```

### 9.2 临时 HTTPS 证书 (开发/测试)

#### 9.2.1 生成自签名证书

```bash
# 生成私钥
openssl genrsa -out server.key 2048

# 生成证书签名请求
openssl req -new -key server.key -out server.csr \
    -subj "/C=CN/ST=Beijing/L=Beijing/O=SipanBlog/CN=localhost"

# 生成自签名证书 (有效期 365 天)
openssl x509 -req -days 365 -in server.csr -signkey server.key -out server.crt
```

#### 9.2.2 配置 Nginx 使用自签名证书

```nginx
server {
    listen 443 ssl;
    server_name localhost;
    
    ssl_certificate /path/to/server.crt;
    ssl_certificate_key /path/to/server.key;
    
    # 其他配置...
}
```

**注意**: 浏览器会显示安全警告，需要手动信任证书。

### 9.3 自动续期

Let's Encrypt 证书有效期 90 天，需要定期续期：

```bash
# 测试续期
sudo certbot renew --dry-run

# 设置定时任务 (自动续期)
sudo crontab -e
# 添加以下内容 (每月 1 号凌晨 3 点检查续期)
0 3 1 * * certbot renew --quiet && systemctl reload nginx
```

---

## 10. 安全设计

### 10.1 认证安全

#### 10.1.1 密码加密

**双重加密机制**:
1. **传输层**: RSA 公钥加密
   ```javascript
   // 前端
   import JSEncrypt from 'jsencrypt'
   const encrypt = new JSEncrypt()
   encrypt.setPublicKey(publicKey)
   const encryptedPassword = encrypt.encrypt(password)
   ```

2. **存储层**: BCrypt 哈希
   ```java
   // 后端
   String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());
   boolean matches = BCrypt.checkpw(inputPassword, hashedPassword);
   ```

#### 10.1.2 JWT Token 安全

**安全措施**:
- Token 有效期短 (2 小时)
- 刷新令牌机制 (7 天)
- Token 黑名单 (登出时加入)
- HTTPS 传输

### 10.2 数据安全

#### 10.2.1 敏感数据加密

**身份证号加密**:
```java
// AES-256 加密
String encryptedIdCard = AESUtil.encrypt(idCard, aesKey);

// 解密
String decryptedIdCard = AESUtil.decrypt(encryptedIdCard, aesKey);
```

**密钥管理**:
- AES 密钥通过环境变量注入
- 不在代码中硬编码
- 生产环境使用密钥管理服务

#### 10.2.2 SQL 注入防护

- 使用 MyBatis 参数化查询
- 禁止拼接 SQL
- 输入验证和过滤

### 10.3 XSS 防护

**前端**:
- Vue 自动转义输出
- Markdown 内容使用 DOMPurify 过滤

**后端**:
- 输入验证
- 输出编码

### 10.4 CSRF 防护

- JWT Token 存储在 LocalStorage
- 自定义请求头 `Authorization: Bearer xxx`
- CORS 配置限制来源

### 10.5 文件上传安全

**安全措施**:
1. 文件类型白名单
2. 文件大小限制 (5MB)
3. 文件名 UUID 化
4. 存储路径隔离
5. 病毒扫描 (可选)

**配置**:
```properties
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=10MB
```

### 10.6 访问控制

#### 10.6.1 RBAC 权限模型

```
用户 → 角色 → 权限
```

**权限粒度**:
- 菜单级
- 按钮级
- 接口级

#### 10.6.2 数据权限

- 全部数据
- 本部门数据
- 仅自己数据

### 10.7 日志审计

**记录内容**:
- 用户操作日志
- 登录日志
- 异常日志

**日志保留**:
- 操作日志: 180 天
- 登录日志: 90 天

---

## 附录

### A. 常用命令速查

#### 后端管理
```bash
# 启动
sudo systemctl start sipanblog

# 停止
sudo systemctl stop sipanblog

# 重启
sudo systemctl restart sipanblog

# 查看状态
sudo systemctl status sipanblog

# 查看日志
sudo journalctl -u sipanblog -f
```

#### Nginx 管理
```bash
# 测试配置
sudo nginx -t

# 重载配置
sudo systemctl reload nginx

# 重启
sudo systemctl restart nginx

# 查看日志
tail -f /var/log/nginx/sipanblog_error.log
```

#### 数据库管理
```bash
# 登录
mysql -u sipan -p sipanblogsystem

# 备份
mysqldump -u sipan -p sipanblogsystem > backup_$(date +%Y%m%d).sql

# 恢复
mysql -u sipan -p sipanblogsystem < backup_20260417.sql
```

### B. 常见问题排查

#### 1. 应用无法启动
```bash
# 检查 Java 版本
java -version

# 检查端口占用
sudo lsof -i :8080

# 查看详细日志
sudo journalctl -u sipanblog -n 100
```

#### 2. 数据库连接失败
```bash
# 检查 MySQL 状态
sudo systemctl status mysql

# 测试连接
mysql -h localhost -u sipan -p

# 检查防火墙
sudo ufw status
```

#### 3. 文件上传失败
```bash
# 检查目录权限
ls -ld /data/sipanblog/upload-files

# 修改权限
sudo chown -R root:root /data/sipanblog/upload-files
sudo chmod -R 755 /data/sipanblog/upload-files
```

#### 4. Nginx 502 错误
```bash
# 检查后端是否运行
sudo systemctl status sipanblog

# 检查 Nginx 配置
sudo nginx -t

# 查看错误日志
tail -f /var/log/nginx/sipanblog_error.log
```

### C. 性能优化建议

#### 后端优化
1. **JVM 调优**
   ```bash
   -Xms512m -Xmx1024m
   -XX:+UseG1GC
   -XX:MaxGCPauseMillis=200
   ```

2. **数据库优化**
   - 添加合适的索引
   - 启用查询缓存
   - 定期清理日志

3. **连接池配置**
   ```properties
   spring.datasource.hikari.maximum-pool-size=20
   spring.datasource.hikari.minimum-idle=5
   ```

#### 前端优化
1. **代码分割**: 已配置 Vite 手动分块
2. **懒加载**: 路由级别组件懒加载
3. **CDN 加速**: 静态资源使用 CDN
4. **Gzip 压缩**: Nginx 启用 Gzip

#### Nginx 优化
```nginx
# 启用 Gzip
gzip on;
gzip_types text/plain text/css application/json application/javascript;
gzip_min_length 1000;

# 开启缓存
proxy_cache_path /var/cache/nginx levels=1:2 keys_zone=my_cache:10m;
```

---

## 总结

思泮博客系统采用现代化的前后端分离架构，具备完善的用户认证、权限管理、内容审核、文件上传等功能模块。系统注重安全性和可扩展性，采用多重加密、RBAC 权限控制、操作日志审计等安全机制。

**核心优势**:
- ✅ 清晰的分层架构，易于维护和扩展
- ✅ 完善的安全机制，保障数据和用户安全
- ✅ 灵活的部署方案，支持本地和云端部署
- ✅ 详细的文档和脚本，降低运维成本

**适用场景**:
- 个人博客平台
- 企业内部知识库
- 社区论坛系统
- 内容管理系统 (CMS)

---

**文档版本**: v1.0  
**最后更新**: 2026-04-17  
**维护者**: 思泮博客系统开发团队