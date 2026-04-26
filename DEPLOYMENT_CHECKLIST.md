# 🚀 云服务器部署检查清单

## 📋 部署前准备

### 1. 后端配置检查

- [ ] 修改 `application-prod.properties` 中的文件上传路径
  ```properties
  # 生产环境使用绝对路径
  file.upload.location=/data/sipanblog/upload-files
  ```

- [ ] 确认云存储配置（如果使用）
  ```properties
  file.upload.use-cloud-storage=false  # 或 true
  file.upload.cloud-domain=            # CDN 域名
  ```

- [ ] 打包后端项目
  ```bash
  mvn clean package -DskipTests
  ```

### 2. 前端配置检查

- [ ] 修改 `.env.production` 文件
  ```env
  # 场景1：前后端同域名（推荐）
  VITE_API_BASE_URL=
  
  # 场景2：前后端不同域名
  VITE_API_BASE_URL=https://api.yourdomain.com
  ```

- [ ] 安装依赖并打包
  ```bash
  cd sipan-blog-frontend
  npm install
  npm run build
  ```

---

## 🖥️ 服务器环境准备

### 1. 创建目录结构

```bash
# 创建应用目录
sudo mkdir -p /data/sipanblog
sudo mkdir -p /data/sipanblog/upload-files
sudo mkdir -p /data/sipanblog/logs

# 设置权限
sudo chown -R $USER:$USER /data/sipanblog
chmod -R 755 /data/sipanblog/upload-files
```

### 2. 上传文件到服务器

```bash
# 方法1：使用 scp
scp target/sipanBlogSystem-1.2.0.jar user@your-server:/data/sipanblog/
scp -r sipan-blog-frontend/dist/* user@your-server:/var/www/sipanblog-frontend/

# 方法2：使用 rsync
rsync -avz target/sipanBlogSystem-1.2.0.jar user@your-server:/data/sipanblog/
rsync -avz sipan-blog-frontend/dist/ user@your-server:/var/www/sipanblog-frontend/
```

### 3. 启动后端服务

```bash
# 创建 systemd 服务文件
sudo nano /etc/systemd/system/sipanblog.service
```

**服务内容：**
```ini
[Unit]
Description=Sipan Blog System
After=syslog.target network.target

[Service]
Type=simple
User=www-data
Group=www-data
WorkingDirectory=/data/sipanblog
ExecStart=/usr/bin/java -jar /data/sipanblog/sipanBlogSystem-1.2.0.jar --spring.profiles.active=prod
SuccessExitStatus=143
TimeoutStopSec=10
Restart=on-failure
RestartSec=5

# 日志配置
StandardOutput=append:/data/sipanblog/logs/app.log
StandardError=append:/data/sipanblog/logs/error.log

[Install]
WantedBy=multi-user.target
```

**启动服务：**
```bash
# 重新加载 systemd
sudo systemctl daemon-reload

# 启动服务
sudo systemctl start sipanblog

# 设置开机自启
sudo systemctl enable sipanblog

# 查看状态
sudo systemctl status sipanblog

# 查看日志
sudo tail -f /data/sipanblog/logs/app.log
```

---

## 🌐 Nginx 配置

### 1. 安装 Nginx

```bash
sudo apt update
sudo apt install nginx
```

### 2. 配置 SSL 证书（推荐）

```bash
# 使用 Let's Encrypt 免费证书
sudo apt install certbot python3-certbot-nginx
sudo certbot --nginx -d yourdomain.com -d www.yourdomain.com
```

### 3. 创建 Nginx 配置文件

```bash
sudo nano /etc/nginx/sites-available/sipanblog
```

**配置内容（场景1：前后端同域名）：**
```nginx
server {
    listen 80;
    server_name yourdomain.com www.yourdomain.com;
    
    # HTTP 重定向到 HTTPS
    return 301 https://$server_name$request_uri;
}

server {
    listen 443 ssl http2;
    server_name yourdomain.com www.yourdomain.com;
    
    # SSL 证书配置
    ssl_certificate /etc/letsencrypt/live/yourdomain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/yourdomain.com/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    
    # 前端静态资源
    location / {
        root /var/www/sipanblog-frontend;
        try_files $uri $uri/ /index.html;
        
        # 缓存策略
        location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg)$ {
            expires 30d;
            add_header Cache-Control "public, immutable";
        }
    }
    
    # 后端 API
    location /api/ {
        proxy_pass http://localhost:8080;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection 'upgrade';
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_cache_bypass $http_upgrade;
        
        # 超时配置
        proxy_connect_timeout 60s;
        proxy_send_timeout 60s;
        proxy_read_timeout 60s;
    }
    
    # 文件访问
    location /files/ {
        alias /data/sipanblog/upload-files/;
        
        # 缓存策略
        expires 30d;
        add_header Cache-Control "public, immutable";
        
        # 安全头
        add_header X-Content-Type-Options "nosniff";
        
        # 允许的图片类型
        location ~* \.(jpg|jpeg|png|gif|webp|svg)$ {
            add_header Access-Control-Allow-Origin "*";
        }
    }
    
    # 禁止访问隐藏文件
    location ~ /\. {
        deny all;
    }
}
```

**启用配置：**
```bash
# 创建软链接
sudo ln -s /etc/nginx/sites-available/sipanblog /etc/nginx/sites-enabled/

# 测试配置
sudo nginx -t

# 重载 Nginx
sudo systemctl reload nginx
```

---

## ✅ 功能测试

### 1. 基础功能测试

- [ ] 访问网站首页是否正常
- [ ] 用户注册/登录是否正常
- [ ] 文章列表加载是否正常

### 2. 图片上传测试

- [ ] 进入文章编辑页面
- [ ] 点击 Markdown 编辑器的图片上传按钮
- [ ] 选择一张图片上传
- [ ] 检查控制台是否有错误
- [ ] 检查图片是否在编辑器中显示
- [ ] 检查图片是否在预览区显示

### 3. 图片显示测试

- [ ] 保存文章
- [ ] 查看文章详情页
- [ ] 检查图片是否正常显示
- [ ] 在不同浏览器中测试（Chrome、Firefox、Safari）
- [ ] 在移动端测试

### 4. 性能测试

```bash
# 使用 curl 测试响应时间
curl -w "@curl-format.txt" -o /dev/null -s https://yourdomain.com/

# 使用 Lighthouse 测试性能
# 在 Chrome DevTools 中运行 Lighthouse
```

---

## 🔍 问题排查

### 1. 图片上传失败

**检查后端日志：**
```bash
sudo tail -f /data/sipanblog/logs/app.log
sudo tail -f /data/sipanblog/logs/error.log
```

**常见错误：**
- 403 Forbidden：JWT Token 无效或过期
- 500 Internal Server Error：文件路径权限问题
- 413 Request Entity Too Large：文件大小超过限制

**解决方案：**
```bash
# 检查文件权限
ls -la /data/sipanblog/upload-files/
sudo chown -R www-data:www-data /data/sipanblog/upload-files/
sudo chmod -R 755 /data/sipanblog/upload-files/
```

### 2. 图片无法显示

**检查 Nginx 配置：**
```bash
# 测试配置
sudo nginx -t

# 查看错误日志
sudo tail -f /var/log/nginx/error.log
```

**检查文件是否存在：**
```bash
ls -la /data/sipanblog/upload-files/postPhoto/
```

**检查浏览器控制台：**
- 打开 Chrome DevTools (F12)
- 查看 Network 标签页
- 检查图片请求的状态码

### 3. CORS 跨域错误

**错误信息：**
```
Access to image at 'https://api.yourdomain.com/files/xxx.jpg' 
from origin 'https://www.yourdomain.com' has been blocked by CORS policy
```

**解决方案：**
在 Nginx 配置中添加 CORS 头：
```nginx
location /files/ {
    alias /data/sipanblog/upload-files/;
    add_header Access-Control-Allow-Origin "https://www.yourdomain.com";
    add_header Access-Control-Allow-Methods "GET, OPTIONS";
}
```

---

## 📊 监控和维护

### 1. 日志轮转

创建日志轮转配置：
```bash
sudo nano /etc/logrotate.d/sipanblog
```

**配置内容：**
```
/data/sipanblog/logs/*.log {
    daily
    rotate 30
    compress
    delaycompress
    missingok
    notifempty
    create 0644 www-data www-data
    postrotate
        systemctl reload sipanblog > /dev/null 2>&1 || true
    endscript
}
```

### 2. 磁盘空间监控

```bash
# 检查磁盘使用情况
df -h

# 检查上传目录大小
du -sh /data/sipanblog/upload-files/

# 定期清理旧文件（可选）
find /data/sipanblog/upload-files/ -type f -mtime +365 -delete
```

### 3. 备份策略

```bash
# 创建备份脚本
nano /data/sipanblog/backup.sh
```

**备份脚本内容：**
```bash
#!/bin/bash
BACKUP_DIR="/backup/sipanblog"
DATE=$(date +%Y%m%d_%H%M%S)

# 创建备份目录
mkdir -p $BACKUP_DIR

# 备份上传文件
tar -czf $BACKUP_DIR/upload-files_$DATE.tar.gz /data/sipanblog/upload-files/

# 备份数据库
mysqldump -u root -p sipanblogsystem > $BACKUP_DIR/database_$DATE.sql

# 删除 30 天前的备份
find $BACKUP_DIR -type f -mtime +30 -delete

echo "Backup completed: $DATE"
```

**设置定时任务：**
```bash
crontab -e

# 每天凌晨 2 点执行备份
0 2 * * * /bin/bash /data/sipanblog/backup.sh >> /data/sipanblog/logs/backup.log 2>&1
```

---

## 🎯 性能优化建议

### 1. 启用 Gzip 压缩

在 Nginx 配置中添加：
```nginx
gzip on;
gzip_vary on;
gzip_min_length 1024;
gzip_proxied any;
gzip_types text/plain text/css text/xml text/javascript application/x-javascript application/xml+rss application/json application/javascript;
gzip_comp_level 6;
```

### 2. 启用浏览器缓存

```nginx
location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2)$ {
    expires 30d;
    add_header Cache-Control "public, immutable";
}
```

### 3. 使用 CDN

- 阿里云 CDN
- 腾讯云 CDN
- Cloudflare

### 4. 图片优化

- 使用 WebP 格式
- 压缩图片质量
- 实现懒加载

---

## 📞 技术支持

如遇到问题，请提供以下信息：

1. **错误截图**
2. **浏览器控制台日志**
3. **后端日志**（`/data/sipanblog/logs/error.log`）
4. **Nginx 错误日志**（`/var/log/nginx/error.log`）
5. **系统信息**
   ```bash
   uname -a
   java -version
   nginx -v
   ```

---

**最后更新：** 2026-04-16
