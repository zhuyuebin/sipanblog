# 思泮博客系统 - 前端

## 📖 项目简介

思泮博客系统是一个面向用户的博客平台，提供温暖、圆润的用户体验。前端采用 Vue 3 + Ant Design Vue Pro 设计风格，支持 Markdown 和富文本编辑。

## ✨ 功能特性

### 已实现功能

- ✅ **首页**：展示博文列表、搜索功能、用户登录/注册入口
- ✅ **登录页面**：互动式登录，支持记住我免密登录功能
- ✅ **注册页面**：互动式注册流程，丰富的视觉元素
- ✅ **实名认证**：实名认证申请界面，未认证用户限制发博文
- ✅ **博文编辑**：支持 Markdown 和富文本两种编辑模式
- ✅ **消息通知**：与后端通知系统对接，实时显示未读消息
- ✅ **个人中心**：查看个人信息、我的文章等
- ✅ **文章详情**：Markdown 渲染展示

### 设计特色

- 🎨 温暖的渐变色彩搭配
- 🔵 圆润的组件样式（按钮、卡片、输入框等）
- ✨ 漂浮装饰元素（星星、云朵、爱心等）
- 🎯 生动的动画效果（弹跳、浮动等）
- 💕 童心友好的交互提示

## 🛠️ 技术栈

- **框架**: Vue 3.4+
- **UI 库**: Ant Design Vue 4.1+
- **状态管理**: Pinia 2.1+
- **路由**: Vue Router 4.2+
- **HTTP 请求**: Axios 1.6+
- **Markdown 编辑器**: Vditor 3.10+
- **构建工具**: Vite 5.0+

## 📦 安装与运行

### 环境要求

- Node.js 16+
- npm 8+

### 快速开始

#### 方法一：使用启动脚本（推荐）

```bash
# Windows 用户直接双击运行
start.bat
```

#### 方法二：手动执行命令

```bash
# 进入项目目录
cd sipan-blog-frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 访问 http://localhost:3000
```

### 生产构建

```bash
# 构建生产版本
npm run build

# 预览构建结果
npm run preview
```

## 📁 项目结构

```
sipan-blog-frontend/
├── src/
│   ├── api/              # API 接口文件
│   │   ├── auth.js       # 认证相关接口
│   │   ├── blog.js       # 博客相关接口
│   │   ├── notification.js # 通知相关接口
│   │   └── realname.js   # 实名认证接口
│   ├── components/       # 公共组件
│   │   └── NotificationPanel.vue # 通知面板组件
│   ├── router/          # 路由配置
│   │   └── index.js
│   ├── stores/          # 状态管理
│   │   └── user.js      # 用户状态
│   ├── styles/          # 全局样式
│   │   └── index.less
│   ├── utils/           # 工具函数
│   │   └── request.js   # HTTP 请求封装
│   ├── views/           # 页面组件
│   │   ├── Home.vue     # 首页
│   │   ├── Login.vue    # 登录页
│   │   ├── Register.vue # 注册页
│   │   ├── Realname.vue # 实名认证页
│   │   ├── PostEditor.vue # 博文编辑器
│   │   ├── PostDetail.vue # 文章详情
│   │   └── Profile.vue  # 个人中心
│   ├── App.vue          # 根组件
│   └── main.js          # 入口文件
├── index.html           # HTML 模板
├── package.json         # 项目依赖
├── vite.config.js       # Vite 配置
└── start.bat            # Windows 启动脚本
```

## 🔧 配置说明

### 代理配置

项目已配置 API 代理，开发环境下所有 `/api` 开头的请求会转发到后端服务器：

```javascript
// vite.config.js
server: {
  port: 3000,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',  // 后端服务地址
      changeOrigin: true,
    },
  },
}
```

确保后端服务在 `http://localhost:8080` 运行。

## 🎨 设计规范

### 颜色主题

- **主色调**: 紫色渐变 (#667eea → #764ba2)
- **辅助色**: 粉色渐变 (#ff9a9e → #fad0c4)
- **青色渐变**: (#a8edea → #fed6e3)

### 圆角规范

- 按钮：20px
- 卡片：16px
- 输入框：12px
- 弹窗：16px

### 阴影效果

- 温暖阴影：`0 4px 16px rgba(102, 126, 234, 0.15)`
- 卡片阴影：`0 4px 12px rgba(0, 0, 0, 0.08)`

## 🔐 功能说明

### 实名认证机制

- 未登录用户无法访问需要认证的页面
- 未通过实名认证的用户不能发布、编辑文章
- 路由守卫自动拦截并跳转到实名认证页面
- 实名认证状态：待审核 (PENDING)、已通过 (APPROVED)、未通过 (REJECTED)

### 记住我功能

- 登录时勾选"记住我"会自动保存账号信息
- 下次打开登录页面自动填充账号
- 存储在 localStorage 中

### Markdown 编辑器

- 支持实时预览
- 支持代码高亮
- 支持多种主题切换
- 自动缓存草稿
- 支持表情、表格、流程图等

## 🚀 后续优化建议

1. **移动端适配**: 进一步完善响应式布局
2. **图片上传**: 添加图片拖拽上传功能
3. **评论系统**: 实现文章评论功能
4. **点赞收藏**: 完善文章互动功能
5. **主题切换**: 支持明暗主题切换
6. **SEO 优化**: 添加 meta 标签优化搜索引擎

## 📝 注意事项

1. 首次运行前请确保已安装 Node.js 和 npm
2. 运行前请先启动后端服务（端口 8080）
3. 如遇跨域问题，请检查后端 CORS 配置
4. 建议定期清理浏览器缓存

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request 来帮助改进项目！

## 📄 版权信息

© 2026 思泮博客 - 让分享更有价值 💕
