# 思泮博客系统 - 云服务器部署指南

> 📌 提示：如果使用 GitHub Actions 自动部署（推荐方式），请先阅读
> [docs/CI_CD_LOCAL_VM.md](docs/CI_CD_LOCAL_VM.md)（含本地 VMware Ubuntu 全流程 CI/CD）。
> 本文档介绍的是传统手动部署方式。

## 📋 部署前准备

### 1. 云服务器环境要求
- ✅ **Java**: OpenJDK 17（已满足）
- ✅ **数据库**: MySQL 8.0+
- ✅ **操作系统**: Linux（云服务器我才用的Ubuntu24.04）

### 2. 本地开发环境要求
- Maven 3.6+
- JDK 17

---

## 🚀 部署步骤

### 第一步：配置生产环境参数

1. 打开 `src/main/resources/application-prod.properties` 文件

2. 修改以下关键配置：

```properties
# 数据库配置（修改为你的云服务器MySQL信息）
spring.datasource.url=jdbc:mysql://localhost:3306/sipanblogsystem?...
spring.datasource.username=sipan
spring.datasource.password=你的数据库密码

# JWT密钥（使用强随机字符串）
jwt.secret=生成一个至少32位的随机字符串

# AES密钥（使用强随机字符串）
aes.key=生成一个至少32位的随机字符串

# 邮件配置（如果使用邮件功能）
spring.mail.username=your-email@qq.com
spring.mail.password=邮箱授权码

# 文件上传路径（确保目录存在且有写权限）
file.upload.location=/data/sipanblog/upload-files

# 服务器端口（如需修改）
server.port=8080
```

3. **生成安全密钥**（可选但推荐）：

```bash
# 生成JWT密钥
openssl rand -base64 64

# 生成AES密钥
openssl rand -base64 32
```



### 第二步：打包项目

#### 方式一：使用提供的批处理文件（Windows）
```bash
# 在项目根目录运行
package.bat
```

#### 方式二：手动Maven命令
```bash
# 清理并打包（跳过测试）
mvn clean package -DskipTests

# 或者包含测试
mvn clean package
```

打包成功后，会在 `target/` 目录生成：
- `sipanBlogSystem-1.2.0.jar` （可执行JAR包，约70MB）

### 第三步：上传到云服务器

#### 需要上传的文件：
1. `target/sipanBlogSystem-1.2.0.jar` （主程序）
2. `deploy.sh` （启动脚本）
3. `src/main/resources/application-prod.properties` （生产配置）

#### 上传方法：

**Linux/Mac:**
```bash
# 使用 scp 上传
scp target/sipanBlogSystem-1.2.0.jar user@your-server-ip:/opt/sipanblog/
scp deploy.sh user@your-server-ip:/opt/sipanblog/
scp src/main/resources/application-prod.properties user@your-server-ip:/opt/sipanblog/
```

**Windows (使用 WinSCP 或 FileZilla):**
- 连接到服务器后，将上述文件拖拽到 `/opt/sipanblog/` 目录

### 第四步：在云服务器上配置

1. **登录云服务器**
   ```bash
   ssh user@your-server-ip
   ```

2. **创建应用目录**
   ```bash
   sudo mkdir -p /opt/sipanblogapp
   sudo mkdir -p /data/sipanblog/upload-files/avatar
   sudo mkdir -p /data/sipanblog/upload-files/postPhoto
   sudo mkdir -p /data/sipanblog/logs
   ```

3. **上传文件到服务器**（如果还没上传）
   ```bash
   cd /opt/sipanblog
   # 确保文件已上传到此目录
   ls -lh
   # 应该看到:
   # - sipanBlogSystem-1.2.0.jar
   # - deploy.sh
   # - application-prod.properties
   ```

4. **给脚本添加执行权限**
   ```bash
   chmod +x deploy.sh
   ```

5. **确认 Java 版本**
   ```bash
   java -version
   # 应该显示 openjdk version "17.x.x"
   ```

6. **导入数据库**（如果还未导入）
   ```bash
   # 登录 MySQL
   mysql -u root -p
   
   # 创建数据库
   CREATE DATABASE IF NOT EXISTS sipanblogsystem 
   CHARACTER SET utf8mb4 
   COLLATE utf8mb4_unicode_ci;
   
   # 退出 MySQL
   exit;
   
   # 导入 SQL 文件（假设你有初始化SQL文件）
   mysql -u root -p sipanblogsystem < your-database.sql
   ```

### 第五步：启动应用

```bash
cd /opt/sipanblog

# 启动应用
./deploy.sh start

# 查看启动日志
tail -f application.log

# 或者实时查看日志
./deploy.sh follow
```

### 第六步：验证部署

1. **检查应用状态**
   ```bash
   ./deploy.sh status
   ```

2. **访问应用**
   - 后端API: `http://your-server-ip:8080`
   - Swagger文档: `http://your-server-ip:8080/swagger-ui.html`
- PS：云服务器我设置了安全组规则，8080端口不放行，以及云服务器使用了nginx反向代理和静态资源服务器功能，所以直接访问我设计的公网IP+代理名就好
   

---

## 🔧 常用管理命令

```bash
# 启动应用
./deploy.sh start

# 停止应用
./deploy.sh stop

# 重启应用
./deploy.sh restart

# 查看状态
./deploy.sh status

# 查看最近100行日志
./deploy.sh logs

# 查看最近200行日志
./deploy.sh logs 200

# 实时查看日志
./deploy.sh follow
```

---

## ⚙️ 高级配置

### 使用 systemd 管理（推荐用于生产环境）

1. **创建服务文件**
   ```bash
   sudo nano /etc/systemd/system/sipanblog.service
   ```

2. **添加以下内容**
   ```ini
   [Unit]
   Description=Sipan Blog System
   After=syslog.target network.target mysql.service
   
   [Service]
   Type=simple
   User=root
   WorkingDirectory=/opt/sipanblog
   ExecStart=/usr/bin/java -Xms256m -Xmx512m \
             -Dspring.profiles.active=prod \
             -jar /opt/sipanblog/sipanBlogSystem-1.2.0.jar
   SuccessExitStatus=143
   TimeoutStopSec=10
   Restart=on-failure
   RestartSec=5
   
   StandardOutput=append:/data/sipanblog/logs/application.log
   StandardError=append:/data/sipanblog/logs/error.log
   
   [Install]
   WantedBy=multi-user.target
   ```

3. **启用并启动服务**
   ```bash
   # 重新加载 systemd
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

### 配置 Nginx 反向代理（推荐）

1. **安装 Nginx**
   ```bash
   # CentOS
   sudo yum install nginx -y
   
   # Ubuntu
   sudo apt install nginx -y
   ```

2. **配置反向代理**
   ```bash
   sudo nano /etc/nginx/conf.d/sipanblog.conf
   ```

3. **添加配置**
   ```nginx
   server {
       listen 80;
       server_name your-domain.com;  # 改为你的域名或IP
       
       # 后端API代理
       location /api/ {
           proxy_pass http://127.0.0.1:8080/;
           proxy_set_header Host $host;
           proxy_set_header X-Real-IP $remote_addr;
           proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
           proxy_set_header X-Forwarded-Proto $scheme;
           
           # 超时设置
           proxy_connect_timeout 60s;
           proxy_send_timeout 60s;
           proxy_read_timeout 60s;
       }
       
       # 静态文件（头像、文章图片等）
       location /files/ {
           alias /data/sipanblog/upload-files/;
           expires 30d;
           add_header Cache-Control "public, immutable";
       }
       
       # 前端静态资源（如果前端也部署在此）
       location / {
           root /var/www/sipanblog-frontend;
           index index.html;
           try_files $uri $uri/ /index.html;
       }
   }
   ```

4. **启动 Nginx**
   ```bash
   sudo nginx -t  # 测试配置
   sudo systemctl enable nginx
   sudo systemctl start nginx
   ```

---

## 🔍 故障排查

### 1. 应用无法启动

**检查日志：**
```bash
./deploy.sh logs 200
```

**常见问题：**
- 端口被占用：修改 `server.port` 或停止占用端口的进程
- 数据库连接失败：检查数据库配置和MySQL是否运行
- 权限问题：确保对上传目录有写权限

### 2. 数据库连接失败

linux环境的mysql权限有时候会有离谱的bug，所以在正式部署的时候，数据库不要用root，创建一个单独的用户赋权限就好了。

```bash
# 检查MySQL是否运行
sudo systemctl status mysql

# 测试数据库连接
mysql -h localhost -u root -p

# 检查防火墙
sudo firewall-cmd --list-ports
```

### 3. 文件上传失败

```bash
# 检查目录权限
ls -ld /data/sipanblog/upload-files

# 修改权限
sudo chown -R root:root /data/sipanblog/upload-files
sudo chmod -R 755 /data/sipanblog/upload-files
```

### 4. 内存不足

调整 JVM 参数（在 `deploy.sh` 或 systemd 配置中）：
```bash
-Xms512m -Xmx1024m  # 根据服务器内存调整
```

---

## 📝 更新应用

当有新版本需要部署时：

```bash
# 1. 停止当前应用
./deploy.sh stop

# 2. 备份旧版本
mv sipanBlogSystem-1.2.0.jar sipanBlogSystem-1.2.0.jar.bak

# 3. 上传新版本 JAR 文件

# 4. 启动新版本
./deploy.sh start

# 5. 验证新版本运行正常
./deploy.sh status
tail -f application.log

# 6. 如果没问题，可以删除备份
rm sipanBlogSystem-1.2.0.jar.bak
```

---

## 🔐 安全建议

1. **修改默认端口**：不要使用8080，改为其他端口
2. **使用HTTPS**：配置SSL证书，使用Let's Encrypt免费证书
3. **防火墙配置**：只开放必要的端口
4. **定期备份**：备份数据库和上传文件
5. **密钥管理**：使用环境变量或密钥管理服务存储敏感信息
6. **日志监控**：定期检查日志，发现异常及时处理

---

## 📞 技术支持

如遇到问题，请检查：
1. 应用日志：`application.log`
2. 系统日志：`/var/log/messages` 或 `/var/log/syslog`
3. Java版本：确保是OpenJDK 17
4. 数据库连接：确保MySQL正常运行且配置正确

---


