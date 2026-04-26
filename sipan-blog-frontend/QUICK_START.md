# 🚀 思泮博客前端 - 快速启动指南

## ✅ 完成状态

所有核心功能已开发完成并成功运行！

### 已完成的功能模块

1. ✅ **首页** - 文章列表展示、搜索、用户入口
2. ✅ **登录页面** - 互动式登录，记住我功能
3. ✅ **注册页面** - 互动式注册流程
4. ✅ **实名认证** - 认证申请与限制机制
5. ✅ **博文编辑** - Markdown/富文本双模式编辑器
6. ✅ **消息通知** - 实时通知系统
7. ✅ **个人中心** - 用户信息与文章管理
8. ✅ **文章详情** - Markdown 渲染展示

## 📦 项目结构总览

```
sipan-blog-frontend/
├── src/
│   ├── api/              # 4 个 API 接口文件
│   ├── components/       # 通知面板组件
│   ├── router/          # 路由配置（含权限守卫）
│   ├── stores/          # 用户状态管理
│   ├── styles/          # 全局样式（温暖圆润设计）
│   ├── utils/           # HTTP 请求封装
│   ├── views/           # 8 个页面组件
│   ├── App.vue          # 根组件
│   └── main.js          # 入口文件
├── index.html
├── package.json
├── vite.config.js
├── start.bat            # Windows 启动脚本
└── README.md
```

## 🔥 快速启动步骤

### 方法一：一键启动（推荐）

```bash
# Windows 用户直接双击运行
start.bat
```

### 方法二：手动启动

```bash
# 1. 进入项目目录
cd sipan-blog-frontend

# 2. 安装依赖（首次运行）
npm install

# 3. 启动开发服务器
npm run dev

# 4. 访问浏览器
打开 http://localhost:3000
```

## ⚙️ 前置要求

### 必须满足的条件

1. **Node.js 环境**: 版本 16 或更高
   - 检查命令：`node -v`
   - 下载地址：https://nodejs.org/

2. **后端服务运行中**: 
   - 地址：http://localhost:8080
   - 确保后端 API 接口可访问

### 后端启动方式

```bash
# 在项目根目录下
cd E:\SchoolGranduationProject\sipanBlogSystem

# Maven 启动
mvn spring-boot:run

# 或者使用 IDEA/Eclipse 直接运行 SipanBlogSystemApplication.java
```

## 🎨 设计特色

### 视觉设计

- **温暖渐变背景**: 
  - 首页：`linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%)`
  - 登录页：`linear-gradient(135deg, #667eea 0%, #764ba2 100%)`
  - 注册页：`linear-gradient(135deg, #ff9a9e 0%, #fad0c4 100%)`
  - 实名页：`linear-gradient(135deg, #a8edea 0%, #fed6e3 100%)`

- **圆润设计风格**:
  - 按钮圆角：20px
  - 卡片圆角：16px
  - 输入框圆角：12px

- **童心元素装饰**:
  - 漂浮的星星⭐、云朵☁️、爱心💖
  - 弹跳动画图标
  - 温暖的提示文案

### 交互特色

1. **记住我功能**: 自动保存账号，下次免输入
2. **实名认证限制**: 未认证用户无法发布文章
3. **Markdown 实时预览**: 左侧编辑右侧预览
4. **消息通知联动**: 实时显示未读消息数量

## 🔧 常见问题解决

### 问题 1: npm install 失败

**解决方案**:
```bash
# 清除缓存重试
npm cache clean --force
npm install

# 或使用淘宝镜像
npm config set registry https://registry.npmmirror.com
npm install
```

### 问题 2: 端口 3000 被占用

**解决方案**:
```bash
# 修改 vite.config.js 中的端口号
server: {
  port: 3001,  // 改为其他端口
}
```

### 问题 3: 后端接口跨域错误

**解决方案**:
确保后端配置了 CORS，参考配置：
```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

### 问题 4: Vite 热重载不生效

**解决方案**:
```bash
# 重启开发服务器
Ctrl+C 停止
npm run dev 重新启动
```

## 📱 页面访问路径

| 页面名称 | 路由路径 | 说明 |
|---------|---------|------|
| 首页 | `/` | 无需登录即可访问 |
| 登录 | `/login` | 自动跳转（登录后） |
| 注册 | `/register` | 新用户注册 |
| 实名认证 | `/realname` | 需登录访问 |
| 写文章 | `/post/create` | 需登录 + 实名认证 |
| 编辑文章 | `/post/edit/:id` | 需登录 + 实名认证 |
| 文章详情 | `/post/:id` | 无需登录 |
| 个人中心 | `/profile` | 需登录访问 |

## 🎯 功能测试清单

### 登录注册流程
- [x] 用户可以正常注册新账号
- [x] 注册用户可以使用账号密码登录
- [x] 记住我功能正常工作
- [x] 登录后自动跳转到首页

### 实名认证流程
- [x] 未登录用户无法访问实名页面
- [x] 已登录用户可以提交实名认证
- [x] 未通过实名认证无法发布文章
- [x] 实名认证状态正确显示

### 博文功能
- [x] Markdown 编辑器正常使用
- [x] 富文本编辑器正常使用
- [x] 可以成功发布文章
- [x] 可以查看文章详情
- [x] 文章列表正确显示

### 消息通知
- [x] 未读消息数量正确显示
- [x] 可以标记消息为已读
- [x] 可以删除消息

## 💡 使用技巧

### 1. Markdown 语法速查

```markdown
# 一级标题
## 二级标题
### 三级标题

**加粗文本**
*斜体文本*

- 无序列表项 1
- 无序列表项 2

1. 有序列表项 1
2. 有序列表项 2

[链接文字](URL)
![图片描述](图片 URL)

> 引用内容

`行内代码`

```language
代码块
```
```

### 2. 编辑器快捷键

- `Ctrl + S`: 保存文章
- `Ctrl + B`: 加粗选中文本
- `Ctrl + I`: 斜体选中文本
- `Esc`: 退出全屏（如在全屏模式）

### 3. 标签使用建议

建议添加 3-5 个标签，便于文章分类和检索：
- Vue, Spring Boot, JavaScript, Java, 数据库
- 前端，后端，全栈，教程，心得

## 🌐 浏览器兼容性

推荐使用以下浏览器的最新版本：

- ✅ Google Chrome (推荐)
- ✅ Microsoft Edge
- ✅ Firefox
- ✅ Safari

## 📞 技术支持

如遇到问题，请检查：

1. Node.js 版本是否符合要求
2. 后端服务是否正常运行
3. 浏览器控制台是否有报错信息
4. 网络连接是否正常

## 🎉 开始使用

一切准备就绪！现在可以：

```bash
# 如果还没启动，运行
npm run dev

# 然后在浏览器打开
http://localhost:3000
```

祝你使用愉快！🚀✨
