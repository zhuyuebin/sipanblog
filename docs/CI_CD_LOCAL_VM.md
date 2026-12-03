# 本地 VMware Ubuntu + GitHub Actions 全流程 CI/CD 操作手册

> 适用场景：Windows 宿主机用 VMware 跑了一台 Ubuntu 虚拟机模拟局域网服务器，
> 想在这台机器上完整跑通「**推送代码 → 云端构建 → 自动部署 → 健康检查**」的
> GitHub Actions CI/CD 流程，而不是每次手动 `scp` + 重启。
>
> 本手册与仓库里的这些文件配套：
> - `.github/workflows/ci-cd.yml` — 流水线定义（5 个 Job）
> - `deploy/setup-server.sh` — 服务器一次性初始化
> - `deploy/init-database.sh` — 建库 + 导入 `init.sql`
> - `deploy/remote-deploy.sh` — 部署脚本（健康检查失败自动回滚）
> - `deploy/sipanblog.env.example` — 服务器本地机密配置模板
> - `sipanblog.service` / `nginx.conf.example` — systemd / Nginx 配置

---

## 0. 为什么必须用 self-hosted runner

GitHub 托管的 `ubuntu-latest` runner 运行在公网机房，它**无法反向连接**你家里的
私网 IP（VMware NAT 网段 192.168.x.x 对外不可达）。所以：

```
✅ 能放云端做的：拉代码、编译后端、打包前端、跑测试 → 用 GitHub 托管 runner（免费、快）
❌ 不能放云端的：把产物"推"进你的 VM  → 只能靠 VM 里的 agent 主动去云端"拉"
```

这个"agent"就是 **GitHub Actions self-hosted runner**：它装在 Ubuntu 里，
主动向 github.com 建立**出站 HTTPS** 连接，因此不需要公网 IP、不需要路由器端口映射、
也不需要 frp/ngrok 之类的内网穿透。

最终拓扑：

```
┌─────────────────────────── Windows 宿主机 ───────────────────────────┐
│  VMware NAT (VMnet8, 192.168.x.0/24)                                 │
│  ┌─────────────────────── Ubuntu VM（模拟局域网服务器）────────────┐  │
│  │  GitHub Actions self-hosted runner（出站 443 → github.com）    │  │
│  │  JDK17 / MySQL8 / Redis / Nginx                                 │  │
│  │  /opt/sipanblogapp/app.jar   ← 部署目标                        │  │
│  │  /var/www/sipanblog/{blog,admin}                                │  │
│  │  systemd: sipanblog.service      Nginx: 80 → /blog/ /admin/     │  │
│  └─────────────────────────────────────────────────────────────────┘  │
│        浏览器访问 http://VM_IP/blog/   http://VM_IP/admin/            │
└───────────────────────────────────────────────────────────────────────┘
                 ▲ 上传产物 artifact          │ ⑤ 下载 artifact 并部署
                 │                            ▼
┌──────── GitHub（公网）─────────────────────────────────────────────────┐
│  ① 后端构建  ② 后端单测  ③ 前台构建  ④ 后台构建  ⑤ 部署（self-hosted）│
└────────────────────────────────────────────────────────────────────────┘
```

一次 `git push` 之后的完整链路：

| 阶段 | 运行位置 | 做什么 | 产物 |
|------|----------|--------|------|
| ① 后端构建 | GitHub 云端 | `mvn package -DskipTests` | `sipanBlogSystem-1.2.4.jar` |
| ② 后端单测 | GitHub 云端 | 不依赖数据库的单元测试 | 测试报告 |
| ③ 前台构建 | GitHub 云端 | `npm ci && npm run build`（base=/blog/） | `dist/` |
| ④ 后台构建 | GitHub 云端 | `npm ci && npm run build`（base=/admin/） | `dist/` |
| ⑤ 部署 | **局域网 Ubuntu** | 备份→停服→替换→启动→健康检查 | 线上新版本（失败自动回滚） |

---

## 1. 你的环境现状（对照检查）

| 项目 | 现状 | 处理 |
|------|------|------|
| 网络模式 | VMware NAT | ✅ VM 能出网，Windows 也能直接连 VM |
| JDK 17 | 已装 | ✅ 无需处理 |
| Nginx | 已装 | ✅ 由脚本安装站点配置 |
| Redis | 已装 | ✅ 应用可选缓存；停着也能启动 |
| MySQL 8 | 已装、有账号 | ⚠️ 未导入 `init.sql` → 用 `--init-db` 补上 |
| runner | 已装 | ✅ 只需确认在线且标签是默认的 |
| 仓库 | Public | ⚠️ 有安全注意事项，见第 4 节 |

---

## 2. VM 端一次性初始化（约 10 分钟）

> 以下命令都在 **Ubuntu 虚拟机里** 执行（可用 Windows Terminal `ssh 用户名@VM_IP`，
> 也可以直接在 VMware 窗口里操作）。

### 2.1 先确认 runner 在线、VM 能出网

```bash
# 1) 能访问 GitHub（有输出 301/302/200 即可）
curl -I -s https://github.com | head -n1

# 2) runner 服务在运行
systemctl list-units 'actions.runner.*'

# 3) 看 runner 是哪个用户跑的（后面脚本会自动探测，这里先心里有数）
systemctl show -p User --value \
  "$(systemctl list-units --type=service --all --no-legend 'actions.runner.*.service' | awk '{print $1}' | head -n1)"

# 4) 记下 VM 的 IP（Windows 浏览器要用）
hostname -I
```

再到 GitHub 仓库页面：**Settings → Actions → Runners**，确认能看到一个
**Idle** 状态的 runner。如果不在线，先执行 `sudo systemctl restart actions.runner.*`，
或参考 [附录 A](#附录-a重装--更新-self-hosted-runner) 重新注册。

### 2.2 克隆仓库并执行初始化脚本

```bash
# 如果 VM 上还没有 git
sudo apt update && sudo apt install -y git curl

# 克隆仓库（public 仓库可直接 HTTPS 克隆）
git clone https://github.com/zhuyuebin/sipanblog.git ~/sipanblog
cd ~/sipanblog

# 一条命令完成：应用用户/目录/环境变量/systemd/sudoers/Nginx/数据库
# 把 'YourDbPass123' 换成你要给 MySQL 应用账号设置的密码（只用字母数字更省事）
sudo bash deploy/setup-server.sh \
  --db-user sipan \
  --db-password 'YourDbPass123' \
  --init-db
```

脚本会依次完成（每一步都有 ✔ 输出）：

1. 检查 JDK17 / MySQL / Redis / Nginx，探测 runner 运行用户；
2. 创建低权限系统用户 `sipan`（应用以它运行，不用 root）；
3. 创建 `/opt/sipanblogapp/{app.jar,upload-files,logs,releases}` 和
   `/var/www/sipanblog/{blog,admin}`，属主设为「runner 用户 : sipan」；
4. 生成 `/etc/sipanblog/sipanblog.env`：里面是数据库密码 + **随机生成的 JWT/AES 密钥**
   （这个文件只存在服务器上，不进 Git、也不进 GitHub Secrets）；
5. 安装 `sipanblog.service`（固定运行 `/opt/sipanblogapp/app.jar`，版本与 jar 文件名解耦）；
6. 给 runner 用户写 `/etc/sudoers.d/sipanblog-deploy`：**只允许**免密
   `systemctl start/stop/restart sipanblog`，其他命令仍需密码；
7. 安装 `nginx.conf.example` 到 `/etc/nginx/sites-available/sipanblog` 并重载；
8. 创建数据库 `sipanblogsystem`、应用账号，导入 `init.sql`
   （含 admin 账号、角色权限、敏感词初始数据）。

> 如果 MySQL 的 root 设了密码（不是 Ubuntu 默认的 auth_socket 免密），用：
> ```bash
> MYSQL_ROOT_PASSWORD='你的root密码' sudo -E bash deploy/setup-server.sh --db-password 'YourDbPass123' --init-db
> ```

> ⚠️ 关于你已有的 MySQL 账号：`--db-user` 指定的账号如果**已存在**，脚本会执行
> `ALTER USER ... IDENTIFIED BY '<--db-password>'`，把这个账号的密码重置成你传入的值
> （这样服务器环境变量文件和数据库密码才能保持一致）。如果不想改它原来的密码，
> 就把 `--db-password` 填成它当前的真实密码，或者跳过 `--init-db`、自己手动建库导数据
> （参考 `deploy/init-database.sh` 里的 SQL）。

> ❓ **MySQL 从来就没设置过密码 / 不知道 root 密码，怎么办？**
>
> 完全不用提前设置。Ubuntu 用 `apt install mysql-server` 装的 MySQL 8 默认用
> `auth_socket` 认证 root：只要你是用 `sudo` 执行的，`sudo mysql` 就能直接进，
> **不需要任何 MySQL root 密码**。脚本正是用这个方式建库、建账号、导数据的。
>
> 运行前可以先花 5 秒确认（能打印出用户表就说明没问题）：
>
> ```bash
> sudo mysql -e "SELECT user, host, plugin FROM mysql.user;"
> ```
>
> 你要传给 `--db-password` 的是**应用账号（默认 sipan）的密码**，现在临时定一个即可，
> 脚本会自动 `CREATE USER`/`ALTER USER` 并写进 `/etc/sipanblog/sipanblog.env`，
> 不是 MySQL root 密码。不想自己想密码就用随机生成的：
>
> ```bash
> DB_PASS="$(openssl rand -hex 16)"
> echo "本次应用数据库密码（也保存在 /etc/sipanblog/sipanblog.env 的 DB_PASSWORD 里）：$DB_PASS"
> sudo bash deploy/setup-server.sh --db-user sipan --db-password "$DB_PASS" --init-db
> ```
>
> 万一 `sudo mysql` 报 `Access denied`（说明 root 设过密码），再改用：
> `MYSQL_ROOT_PASSWORD='root密码' sudo -E bash deploy/setup-server.sh ...`。

### 2.3 初始化后立刻自检

```bash
# 服务是否注册成功（第一次部署前 inactive 是正常的）
systemctl status sipanblog --no-pager

# Nginx 配置是否合法
sudo nginx -t

# 目录与配置是否就绪
ls -lh /opt/sipanblogapp/
ls -lh /var/www/sipanblog/
sudo ls -l /etc/sipanblog/
sudo cat /etc/sudoers.d/sipanblog-deploy

# 数据库是否导入成功（应看到 19 张表）
sudo mysql -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='sipanblogsystem';"

# 用应用账号测试连接（能返回 1 就 OK）
mysql -h127.0.0.1 -usipan -p'YourDbPass123' -N -B -e "SELECT 1" sipanblogsystem
```

如果 VM 开了 ufw 防火墙，放行 80 端口：

```bash
sudo ufw allow 80/tcp     # 8080 不用放行：后端只监听 127.0.0.1，由 Nginx 转发
sudo ufw status
```

> **建议**：给 VM 配固定 IP（VMware 的 NAT DHCP 租约可能会变，变了以后浏览器地址要跟着改），
> 或者在 VMware「虚拟网络编辑器 → NAT 设置」里为这台 VM 保留固定地址。

---

## 3. GitHub 仓库侧配置（5 分钟，只需一次）

### 3.1 检查 Actions 是否可用

打开仓库 **Settings → Actions → General**：

- **Actions permissions**：允许使用 Actions（默认即可）；
- **Workflow permissions**：保持 **Read repository contents** 即可（本流水线不需要写仓库）。

### 3.2 公开仓库 + self-hosted runner 的安全设置（重要）

仓库是 **Public**，而 self-hosted runner 是真实运行在你 VM 里的机器，
如果别人 fork 后提 PR 自动跑到你的 runner 上，就可能在你机器上执行任意代码。做法：

**Settings → Actions → General → Fork pull request workflows**：

- 选择 **Require approval for all outside collaborators**（推荐；最省心的可选
  "Require approval for first-time contributors" 默认策略，但不够严格）；
- 更彻底：不需要外部 PR 时，可以只在 master 上启用 push 流程（本仓库流水线已做限制）。

同时本仓库流水线本身也做了两层保护：

1. **部署 Job 只在** `push` 到 `master` 或 **手动 workflow_dispatch** 时执行，
   PR（包括 fork 的 PR）只会构建、不会部署；
2. 部署不依赖任何 GitHub Secrets，数据库密码保留在服务器本地。

### 3.3（可选）配置前端 API 地址变量

**Settings → Secrets and variables → Actions → Variables → New repository variable**：

- 变量名：`VITE_API_BASE_URL`
- **留空不建**（推荐）：前端构建时该值为空，前端按"同源"处理，
  `http://VM_IP/api/…`、`http://VM_IP/files/…` 都经 Nginx 反向代理访问后端；
- 若想显式指定，填 `http://<VM_IP>`（注意前端在浏览器里访问的地址必须可达）。

### 3.4 确认 runner 标签

**Settings → Actions → Runners** → 点开 runner 查看 **Labels**。
默认注册会自带 `self-hosted`、`linux`、`x64` 三个标签，
流水线中 `runs-on: [self-hosted, linux, x64]` 就能命中。

> 如果 runner 注册时用了自定义标签（例如 `sipan-vm`），把 workflow 里的
> `runs-on` 改成 `[self-hosted, linux, x64, sipan-vm]` 即可（改完要重新 push 一次）。

### 3.5 不需要配置任何 Secret

数据库密码、JWT/AES 密钥全部留在 `/etc/sipanblog/sipanblog.env`，
GitHub 上不需要存任何生产机密。

---

## 4. 第一次跑通流水线

### 4.1 先把流水线文件推到 GitHub

`workflow_dispatch` 手动触发按钮只有在 workflow 文件进入默认分支（master）后才会出现，
所以先提交推送一次：

```bash
git add .github deploy docs sipanblog.service nginx.conf.example \
        src/main/java/com/sipanblog/sipanblogsystem/Config/SecurityConfig.java README.md
git commit -m "ci: 添加 GitHub Actions 全流程 CI/CD 流水线与局域网 VM 部署脚本"
git push origin master
```

这次 push 会**自动触发一次完整流水线**（包含部署）。

### 4.2 或者手动触发（推荐第一次用这个观察）

GitHub 仓库页面 → **Actions** → 左侧「**CI/CD 流水线**」→ **Run workflow**：

- Branch 选 `master`；
- `deploy` 选 `true`（选 false 就只构建不部署）；
- 点 **Run workflow**。

### 4.3 逐个 Job 验收

| Job | 成功标准 | 失败时先看 |
|-----|----------|-----------|
| ① 后端构建 | Maven 输出 `BUILD SUCCESS`，产出 artifact `backend-jar` | Maven 报错行；依赖下载超时可重跑 |
| ② 后端单元测试 | `Tests run: … Failures: 0` | 测试类改动导致编译失败 |
| ③ 前台前端构建 | `vite build` 成功，产物 `frontend-dist` | `npm ci` 报错 / Node 版本 |
| ④ 后台前端构建 | 同上 | 同上 |
| ⑤ 部署到局域网 Ubuntu | 日志最后出现 `部署完成 🎉`，健康检查通过 | runner 是否在线、sudo 权限、服务日志 |

部署日志的关键片段应该是：

```
[20xx-xx-xx xx:xx:xx] 停止服务 sipanblog
[20xx-xx-xx xx:xx:xx] 更新后端 JAR → /opt/sipanblogapp/app.jar
[20xx-xx-xx xx:xx:xx] 更新前端静态文件
[20xx-xx-xx xx:xx:xx] 启动服务 sipanblog
[20xx-xx-xx xx:xx:xx] 健康检查：http://127.0.0.1:8080/health
✔ 后端进程已就绪
✔ MySQL 连接正常
[20xx-xx-xx xx:xx:xx] 部署完成 🎉
```

### 4.4 浏览器验收

Windows 浏览器打开（把 IP 换成 `hostname -I` 的结果）：

| 地址 | 预期 |
|------|------|
| `http://VM_IP/blog/` | 前台首页，能看到文章列表 |
| `http://VM_IP/admin/` | 后台登录页，账号 `admin` / 密码 `Admin@123456`（**首次登录后立刻改密码**）|
| `http://VM_IP/health` | 页面显示 `OK` |
| `http://VM_IP/swagger-ui/index.html` | 接口文档 |

再顺手验证一下上传图片（前台发文章 → 上传图片），图片地址应走 `http://VM_IP/files/...`，
说明 Nginx 的 `/files/` 和 `upload-files` 权限都正确。

---

## 5. 日常开发流程（代码怎么上去）

```bash
# 1. 本地改代码 → 推到普通分支/PR：只会跑 ①②③④ 构建，不会部署
git checkout -b feature/xxx
git push origin feature/xxx

# 2. 合并到 master（或直接 push master）：自动跑到 ⑤ 部署
git checkout master
git merge feature/xxx
git push origin master
```

- 打开 **Actions** 页面能看到每次提交的完整运行记录；
- 部署失败会**自动回滚**到上一个版本（`deploy/remote-deploy.sh` 里实现）；
- 不想部署、只验证构建：手动触发时把 `deploy` 选 `false`。

### 5.1 回滚到历史版本

部署脚本每次都会把旧版本备份到 `/opt/sipanblogapp/releases/<时间戳>/`，只保留最近 3 份：

```bash
# VM 里查看历史版本
ls -lt /opt/sipanblogapp/releases/

# 手动回滚后端 + 前端
TS=20261203-081500        # 换成要回滚到的时间戳
sudo systemctl stop sipanblog
sudo cp /opt/sipanblogapp/releases/$TS/app.jar /opt/sipanblogapp/app.jar
sudo rm -rf /var/www/sipanblog/blog  /var/www/sipanblog/admin
sudo cp -a /opt/sipanblogapp/releases/$TS/blog  /var/www/sipanblog/blog
sudo cp -a /opt/sipanblogapp/releases/$TS/admin /var/www/sipanblog/admin
sudo systemctl start sipanblog
curl http://127.0.0.1:8080/health

# 或者最省事：在 GitHub 上对上一次成功的 commit 重新 Run workflow（deploy=true）
```

---

## 6. 故障排查速查表

| 现象 | 原因/处理 |
|------|-----------|
| ⑤ Job 一直 **Queued/Waiting** | runner 不在线或标签不匹配。`systemctl status actions.runner.*`；Settings → Runners 看是否 Idle；核对 workflow 的 `runs-on` |
| `sudo: a password is required` | 初始化脚本没跑或 runner 用户不对。重跑 `sudo bash deploy/setup-server.sh`；检查 `/etc/sudoers.d/sipanblog-deploy`；改过用户后要 `systemctl restart actions.runner.*` |
| `Permission denied` 写 `/opt/sipanblogapp` | runner 用户不在 `sipan` 组或目录属主不对。重新跑 setup 脚本（会重新 chown/chmod），然后重启 runner 服务 |
| 健康检查失败、日志里 `UnsupportedClassVersionError` | 服务器 Java 版本低于 17。`sudo apt install -y openjdk-17-jdk`，并确认 `/usr/bin/java -version` |
| 健康检查失败、日志里 `Communications link failure` | MySQL 没启动 / 密码错 / 没导库。`sudo systemctl status mysql`；`sudo bash deploy/init-database.sh --user sipan --password '...'`；看 `/opt/sipanblogapp/logs/application.log` |
| `/health` 返回 401 | `SecurityConfig` 里没放行 `/health`（本仓库已修复并提交；若是旧代码先拉最新） |
| 后台/前台页面白屏、资源 404 | 看 `/var/www/sipanblog/blog/index.html` 是否存在；`sudo nginx -t && sudo systemctl reload nginx`；浏览器 Ctrl+F5 强刷 |
| 图片上传成功但显示不出来 | 前端构建时 `VITE_API_BASE_URL` 应为空（同源）；检查 `/files/` 目录权限和 Nginx alias |
| Windows 打不开 `http://VM_IP/blog/` | 先在 VM 里 `curl -I http://127.0.0.1/blog/` 排除应用问题；再查 `sudo ufw status`、VM IP 是否变了、是否和 Windows 在同一 VMware 网络 |
| ⑤ 下载 artifact 很慢/超时 | 国内访问 GitHub 制品存储可能慢；重跑一般会好；长期方案是给 runner 配代理，或把构建也放 self-hosted（不推荐，失去云端构建优势） |
| runner 提示需要重新登录/离线 | `sudo systemctl restart actions.runner.*`；仍不行则重新生成 token 重新注册（附录 A） |

---

## 7. 安全与最佳实践（Public 仓库尤其要看）

1. **这台 VM 只放测试数据**。self-hosted runner 执行的是仓库里的代码，公开仓库下
   任何可能被合并的代码都有机会在 VM 上执行，不要在这台机器上放个人密码/生产数据。
2. **Fork PR 必须审批**（第 3.2 节），并且部署 Job 只响应 `push master` / 手动触发。
3. **生产机密不进 GitHub**：数据库密码、JWT/AES 密钥只在
   `/etc/sipanblog/sipanblog.env`（权限 640，属主 root）。
4. **最小权限**：应用跑在 `sipan` 系统用户下；runner 的免密 sudo 只包含 3 条
   `systemctl start/stop/restart sipanblog`。
5. **数据库不用 root 跑应用**：`init-database.sh` 已创建独立账号并只授权本库。
6. **定期更新 runner**：runner 默认会自动更新；也可在 GitHub 上删除重装。
7. 如果哪天要把这套流程用到公网云服务器：把部署 Job 改成
   `runs-on: ubuntu-latest` + `ssh`/`scp`（用 GitHub Secrets 存 SSH 私钥），
   其余构建 Job 完全不用改。

---

## 8. 可以继续扩展的"加分项"

- **GitHub Release / Tag 发布**：打 tag 时自动生成 Release 并附 JAR；
- **Docker 镜像**：后端写 Dockerfile，构建后推送到 GHCR（`ghcr.io`），VM 上 `docker compose up -d`；
- **完整集成测试**：在云端用 `services: mysql:8` + `services: redis:7` 起依赖，跑全量
  `@SpringBootTest`（目前流水线只跑了不依赖数据库的单元测试，保证稳定性）；
- **通知**：部署结果推送到钉钉/企业微信/邮件（`workflow` 最后加一个 `if: failure()` 的 step）；
- **数据库自动备份**：VM 上加 cron `mysqldump` + 保留 7 天；
- **HTTPS**：给 VM 绑一个域名/自签证书，体验完整生产形态。

---

## 附录 A：重装 / 更新 self-hosted runner

如果 runner 离线且重启服务无效，在 GitHub：**Settings → Actions → Runners → New self-hosted runner**
按页面给出的命令操作（页面会自动生成带 token 的命令），注意最后两步：

```bash
# 在 runner 目录里（示例，版本/URL 以 GitHub 页面为准）
./config.sh --url https://github.com/zhuyuebin/sipanblog --token <页面给的token> \
            --labels self-hosted,linux,x64 --name sipan-vm --unattended --replace
sudo ./svc.sh install <runner用户>
sudo ./svc.sh start
```

注册完成后回到 **Settings → Actions → Runners** 确认状态为 **Idle**。

## 附录 B：本仓库相关文件一览

| 文件 | 作用 |
|------|------|
| `.github/workflows/ci-cd.yml` | 5 个 Job：后端构建/单测、前台构建、后台构建、部署 |
| `deploy/setup-server.sh` | VM 一次性初始化（幂等，可重复执行） |
| `deploy/init-database.sh` | 建库、建应用账号、导入 `init.sql` |
| `deploy/remote-deploy.sh` | 部署 + 健康检查 + 失败自动回滚（CI 调用） |
| `deploy/sipanblog.env.example` | 服务器本地机密配置模板 |
| `deploy/setup-https.sh` | 局域网域名 + 自签 HTTPS 一键配置（dnsmasq + 证书 + Nginx） |
| `deploy/nginx-https.conf.template` | HTTPS Nginx 配置模板 |
| `docs/LOCAL_DOMAIN_HTTPS.md` | 域名 + HTTPS 配置手册（含 Windows 证书信任/NRPT） |
| `sipanblog.service` | systemd 服务（固定 `app.jar`，环境变量走 env 文件） |
| `nginx.conf.example` | Nginx HTTP 基础配置（/blog/、/admin/、/api/、/files/、/health） |
| `src/.../Config/SecurityConfig.java` | 放行 `/health` 供部署健康检查 |

## 附录 C：给站点配局域网域名和 HTTPS

流水线跑通、网站能用 IP 访问之后，如果想让 Windows 浏览器通过
`https://sipan.local/blog/` 访问（dnsmasq 解析 + 本地自签证书 + Nginx 443），
见 [docs/LOCAL_DOMAIN_HTTPS.md](LOCAL_DOMAIN_HTTPS.md)。一句话版本：

```bash
# VM 上执行
sudo bash deploy/setup-https.sh --domain sipan.local
```

然后按脚本输出在 Windows（管理员 PowerShell）导入 CA 证书、加一条 NRPT 解析规则即可。
