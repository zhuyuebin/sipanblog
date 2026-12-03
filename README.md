# 🌊 思泮博客系统 (SipanBlogSystem)

> **版本**: v1.2.4 | **作者**: 朱玥彬 | **类型**: 本科毕业设计项目

一个基于**前后端分离架构**的现代化博客平台，包含用户前台、后台管理系统和 RESTful API 服务端。系统支持用户注册登录、实名认证、博客发布审核、评论互动、点赞收藏、数据分析、敏感词管理、媒体资源管理等核心功能。

---

## 📋 目录

- [项目演示](#-项目演示)
- [核心特性](#-核心特性)
- [技术栈](#-技术栈)
- [项目结构](#-项目结构)
- [功能模块](#-功能模块)
- [快速开始](#-快速开始)
- [部署指南](#-部署指南)
- [API 文档](#-api-文档)
- [项目文档](#-项目文档)

---

## 🎬 项目演示

### 前台用户端

| 首页 | 文章详情 | 发布文章 |
|------|---------|----------|
| 博客列表、热门推荐 | Markdown 渲染、评论互动 | Vditor 编辑器、标签选择 |

**前台路由**：`/blog/` 下共有 11 个页面：
- `/` — 首页（博客列表 + 侧边栏）
- `/login` / `/register` — 登录 / 注册
- `/post/:id` — 文章详情
- `/post/create` / `/post/edit/:id` — 发布 / 编辑文章
- `/my-posts` — 我的文章
- `/profile` — 个人中心
- `/realname` — 实名认证
- `/latest` / `/hot` — 最新 / 热门文章
- `/search` — 搜索结果

### 后台管理端

| 控制台 | 内容管理 | 系统管理 |
|--------|---------|----------|
| 数据统计面板 | 文章/评论/标签/举报管理 | 用户/角色/权限管理 |

**后台路由**：`/admin/` 下共有 16 个功能页面：
- `dashboard` — 数据控制台
- `user/list`、`user/role`、`user/permission` — 用户/角色/权限管理
- `blog/post`、`blog/tag`、`blog/comment`、`blog/report`、`blog/like` — 博客内容管理
- `media/image`、`media/file` — 多媒体资源管理
- `analysis/comment`、`analysis/reader-interest` — 数据分析
- `system/audit`、`system/log`、`system/notification` — 实名审核/操作日志/通知管理
- `system/sensitive-word` — 敏感词管理
- `system/monitor` — 服务器实时监控

---

## ✨ 核心特性

### 🔐 多角色权限体系
- **注册用户**：浏览博客、评论互动、点赞收藏
- **实名用户**：发布文章、上传文件、完整互动功能
- **管理员**：后台管理、审核审批、系统配置
- 基于 **RBAC** 的细粒度权限控制，支持自定义角色和权限

### 📝 内容审核机制
- 博客文章发布前需经过管理员审核
- 评论敏感词自动过滤和人工审核
- 用户举报处理流程

### 🛡️ 实名认证系统
- 用户提交真实姓名和身份证号
- AES 加密存储敏感身份信息
- 管理员审核认证申请

### 📂 文件上传管理
- 支持头像、文章图片、附件上传
- 元数据入库管理
- 文件在线预览（支持 Office 文件转换）
- 可选云存储扩展（阿里云 OSS / 腾讯云 COS）

### 📬 消息通知系统
- 评论回复通知
- 审核结果通知
- 系统公告推送

### 📊 数据分析功能
- **评论数据分析**：评论趋势、情感分析、词云图
- **读者兴趣迁移分析**：阅读偏好变化追踪
- **控制台统计面板**：PV/UV、文章量、用户量等核心指标

### 🔒 安全设计
- **RSA + AES 双加密**：前端密码 RSA 加密传输，后端敏感数据 AES 加密存储
- **JWT 无状态认证**：Token + Refresh Token 双令牌机制
- **Spring Security**：接口级别的权限控制
- **敏感词过滤**：评论和文章内容的敏感词自动检测
- **操作日志审计**：完整的用户操作日志记录

### 🎨 用户体验
- **Vditor 富文本编辑器**：所见即所得的 Markdown 编辑体验
- **Ant Design Vue**：企业级 UI 组件库，统一的视觉风格
- **响应式布局**：适配不同屏幕尺寸
- **防作弊热度算法**：防止刷榜行为的热度分数计算

---

## 🛠 技术栈

### 后端
| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 17 LTS | 长期支持版本 |
| Spring Boot | 3.5.11 | 核心框架 |
| MyBatis-Plus | 3.5.9 | ORM 框架 + 代码生成器 |
| MySQL | 8.0+ | 关系型数据库 |
| Redis | — | 缓存服务 |
| JWT (jjwt) | 0.12.5 | Token 认证 |
| Spring Security | 内置 | 安全框架 |
| Hutool | 5.8.26 | Java 工具类库 |
| SpringDoc OpenAPI | 2.3.0 | API 文档（Swagger UI） |
| Apache POI | 5.2.5 | Office 文件处理 |
| Lombok | 1.18.30 | 简化 Java 代码 |

### 前台前端 (sipan-blog-frontend)
| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.4.0 | 渐进式 JavaScript 框架 |
| Vite | 5.0.12 | 下一代前端构建工具 |
| Ant Design Vue | 4.1.0 | UI 组件库 |
| Vue Router | 4.2.5 | 路由管理 |
| Pinia | 2.1.7 | 状态管理 |
| Axios | 1.6.5 | HTTP 客户端 |
| Vditor | 3.10.5 | Markdown 编辑器 |
| JSEncrypt | 3.5.4 | RSA 前端加密 |
| highlight.js | 11.11.1 | 代码高亮 |
| markdown-it | 14.0.0 | Markdown 渲染 |

### 后台前端 (sipan-blog-admin)
| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.4.0 | 渐进式 JavaScript 框架 |
| Vite | 5.0.12 | 构建工具 |
| Ant Design Vue | 4.1.0 | UI 组件库 |
| Vue Router | 4.2.5 | 路由管理 |
| Pinia | 2.1.7 | 状态管理 |
| ECharts | 5.4.3 | 数据可视化图表 |
| ECharts WordCloud | 2.1.0 | 词云图 |

---

## 📁 项目结构

```
sipanblog/
├── sipan-blog-frontend/          # 🖥️ 前台用户端 (Vue 3 + Vite)
│   ├── src/
│   │   ├── api/                  # API 接口封装
│   │   ├── components/           # 公共组件（评论列表/树、通知面板等）
│   │   ├── router/               # 路由配置（11个页面路由）
│   │   ├── stores/               # Pinia 状态管理（用户状态）
│   │   ├── views/                # 页面视图
│   │   ├── styles/               # 全局样式
│   │   └── utils/                # 工具函数
│   └── package.json
│
├── sipan-blog-admin/             # ⚙️ 后台管理端 (Vue 3 + Vite)
│   ├── src/
│   │   ├── api/                  # API 接口封装
│   │   ├── components/           # 通用组件（表格/表单/标签视图）
│   │   ├── layouts/              # 布局组件（BasicLayout）
│   │   ├── router/               # 路由配置（16个功能页面）
│   │   ├── stores/               # Pinia 状态管理
│   │   ├── views/                # 页面视图
│   │   │   ├── Analysis/         # 数据分析（评论分析/读者兴趣）
│   │   │   ├── Blog/             # 博客管理（文章/标签/评论/举报/点赞）
│   │   │   ├── Dashboard/        # 控制台
│   │   │   ├── Media/            # 媒体资源（图片/文件）
│   │   │   ├── System/           # 系统管理（审核/日志/通知/敏感词/监控）
│   │   │   └── User/             # 用户管理（列表/角色/权限/个人中心）
│   │   └── utils/                # 工具函数
│   └── package.json
│
├── src/main/java/                # 🔧 后端源码
│   └── com/sipanblog/sipanblogsystem/
│       ├── Component/            # Spring 组件（初始化器/AOP切面）
│       ├── Config/               # 配置类（Security/MyBatis-Plus/文件上传等）
│       ├── Controller/           # 控制器层（18个控制器）
│       ├── DTO/                  # 数据传输对象（23个DTO）
│       ├── Entity/               # 实体类（18个实体）
│       ├── Enum/                 # 枚举类（16个枚举）
│       ├── Exception/            # 异常处理
│       ├── Filter/               # 过滤器（JWT认证过滤器）
│       ├── Mapper/               # 数据访问层（18个Mapper）
│       ├── Service/              # 服务层接口
│       │   └── Impl/             # 服务层实现（10个ServiceImpl）
│       └── Utils/                # 工具类
│
├── src/main/resources/
│   ├── db/                       # 数据库脚本
│   │   └── init.sql              # 初始化建表脚本
│   ├── mapper/                   # MyBatis XML 映射文件
│   ├── application.properties        # 主配置文件
│   ├── application-dev.properties    # 开发环境配置
│   └── application-prod.properties   # 生产环境配置
│
├── upload-files/                 # 📁 本地文件存储目录
│   ├── avatar/                   # 用户头像
│   ├── postPhoto/                # 文章图片
│   └── postFile/                 # 文章附件
│
├── pom.xml                       # Maven 项目配置
├── deploy.sh                     # Linux 一键部署脚本
├── sipanblog.service             # Systemd 服务配置
├── nginx.conf.example            # Nginx 反向代理配置示例
├── DEPLOYMENT.md                 # 详细部署指南
├── DEPLOYMENT_CHECKLIST.md       # 部署检查清单
├── PROJECT_ARCHITECTURE.md       # 项目架构设计文档
└── postman-collection.json       # Postman 接口测试集合
```

---

## 🚀 快速开始

### 环境要求

- **JDK** 17+
- **Maven** 3.6+
- **MySQL** 8.0+
- **Redis** (可选，用于缓存)
- **Node.js** 18+ (前端开发)

### 1. 克隆项目

```bash
git clone git@github.com:zhuyuebin/sipanblog.git
cd sipanblog
```

### 2. 初始化数据库

1. 创建 MySQL 数据库 `sipanblogsystem`
2. 执行初始化脚本 `src/main/resources/db/init.sql`
3. 修改 `application-dev.properties` 中的数据库连接配置

### 3. 启动后端

```bash
# 使用 Maven 启动（开发环境）
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 或者打包后运行
mvn clean package -DskipTests
java -jar target/sipanBlogSystem-1.2.4.jar --spring.profiles.active=dev
```

后端默认启动在 `http://localhost:8080`

### 4. 启动前台前端

```bash
cd sipan-blog-frontend
npm install
npm run dev
```

前台默认启动在 `http://localhost:5173/blog/`

### 5. 启动后台前端

```bash
cd sipan-blog-admin
npm install
npm run dev
```

后台默认启动在 `http://localhost:5174/admin/`

### 6. 访问系统

- **前台用户端**：`http://localhost:5173/blog/`
- **后台管理端**：`http://localhost:5174/admin/`
- **API 文档 (Swagger)**：`http://localhost:8080/swagger-ui.html`

---

## 📦 部署指南

项目支持两种部署方式，任选其一：

### 方式一：GitHub Actions 全流程 CI/CD（推荐）

代码推送到 GitHub 后自动完成「后端 / 双前端构建 → 单元测试 → 部署到服务器 → 健康检查 → 失败自动回滚」。
适用于本地 VMware 模拟的局域网 Ubuntu 服务器（NAT 网络）；将来部署到公网服务器时，
只需把部署 Job 改成 SSH 方式，构建 Job 完全不用动。

- 流水线定义：[.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)（5 个 Job）
- 服务器一键初始化（在 Ubuntu 服务器上、仓库根目录执行）：

  ```bash
  sudo bash deploy/setup-server.sh --db-user sipan --db-password 'YourDbPass123' --init-db
  ```

- 部署落点：`/opt/sipanblogapp/app.jar`（systemd: `sipanblog.service`）
  + `/var/www/sipanblog/{blog,admin}`（Nginx）
- 完整操作手册：[docs/CI_CD_LOCAL_VM.md](docs/CI_CD_LOCAL_VM.md)

> **为什么部署要用 self-hosted runner？** GitHub 托管 runner 在公网机房，
> 无法访问你 VMware 里的私网 IP。把 runner 装在 Ubuntu 里，由它主动向 GitHub
> 建立出站连接，就**不需要公网 IP、端口映射或内网穿透**，详见操作手册第 0 节。

### 方式二：手动打包部署（传统方式）

```bash
# 1. 打包后端
mvn clean package -DskipTests
# 2. 构建两个前端
cd sipan-blog-frontend && npm ci && npm run build && cd ..
cd sipan-blog-admin    && npm ci && npm run build && cd ..
# 3. 手动上传产物并重启服务（细节见 DEPLOYMENT.md、DEPLOYMENT_CHECKLIST.md）
```

### Nginx 反向代理

生产配置模板见 [nginx.conf.example](nginx.conf.example)（由 `deploy/setup-server.sh` 自动安装），关键规则：

```nginx
# 前台（base=/blog/）与后台（base=/admin/）静态资源
location /blog/  { root /var/www/sipanblog; try_files $uri $uri/ /blog/index.html; }
location /admin/ { root /var/www/sipanblog; try_files $uri $uri/ /admin/index.html; }

# API 反向代理（注意 proxy_pass 末尾不要带 /，否则会丢掉 /api 前缀）
location /api/ {
    proxy_pass http://127.0.0.1:8080;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
}

# 用户上传文件
location /files/ { alias /opt/sipanblogapp/upload-files/; }
```

详细手动部署文档请参阅 [DEPLOYMENT.md](DEPLOYMENT.md)。

---

## 📡 API 文档

项目集成 SpringDoc OpenAPI，启动后端后访问：

```
http://localhost:8080/swagger-ui.html
```

### 主要 API 模块

| 模块 | 路径前缀 | 说明 |
|------|---------|------|
| 认证授权 | `/api/auth/**` | 登录、注册、Token 刷新 |
| 博客文章 | `/api/posts/**` | 文章 CRUD、搜索、分页 |
| 博客评论 | `/api/comments/**` | 评论发布、回复、点赞 |
| 点赞管理 | `/api/likes/**` | 文章/评论点赞 |
| 用户管理 | `/api/users/**` | 用户信息、头像上传 |
| 实名认证 | `/api/realname/**` | 实名申请、审核 |
| 文件上传 | `/api/upload/**` | 头像/图片/附件上传 |
| 标签管理 | `/api/tags/**` | 文章标签 |
| 通知消息 | `/api/notifications/**` | 系统通知 |
| 数据统计 | `/api/dashboard/**` | 控制台数据 |
| 数据分析 | `/api/analysis/**` | 评论分析、读者兴趣 |
| 敏感词 | `/api/sensitive-words/**` | 敏感词管理 |
| 服务器监控 | `/api/monitor/**` | CPU/内存/磁盘监控 |

---

## 📚 项目文档

| 文档 | 说明 |
|------|------|
| [PROJECT_ARCHITECTURE.md](PROJECT_ARCHITECTURE.md) | 项目架构详细设计文档 |
| [docs/CI_CD_LOCAL_VM.md](docs/CI_CD_LOCAL_VM.md) | GitHub Actions + 本地 VMware Ubuntu 全流程 CI/CD 操作手册 |
| [docs/LOCAL_DOMAIN_HTTPS.md](docs/LOCAL_DOMAIN_HTTPS.md) | 局域网域名（sipan.local）+ 自签 HTTPS 配置手册 |
| [DEPLOYMENT.md](DEPLOYMENT.md) | 云服务器手动部署指南 |
| [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md) | 部署检查清单 |
| [postman-collection.json](postman-collection.json) | Postman 接口测试集合 |
| [nginx.conf.example](nginx.conf.example) | Nginx 生产配置模板（/blog/ /admin/ /api/ /files/ /health） |
| [风险评分优化总结.md](风险评分优化总结.md) | 风险评分算法优化总结 |

---

## 📄 开源协议

本项目基于 [MIT License](https://opensource.org/licenses/MIT) 开源，仅供学习交流使用，请勿用于商业用途。

## 🙏 致谢

感谢我的毕业设计指导老师在整个项目开发过程中给予的指导和帮助。

---

**思泮博客系统** — 用心记录，分享知识的力量。📝
