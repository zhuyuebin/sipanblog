# 局域网域名 + HTTPS（sipan.local）配置手册

> 目标：Windows 宿主机浏览器输入 `https://sipan.local/blog/` 就能访问 VMware 里的
> Ubuntu 服务器，地址栏显示**安全锁**，不用再记 `192.168.86.129` 这种 IP。
>
> 配套文件：
> - [deploy/setup-https.sh](../deploy/setup-https.sh) —— 一键脚本（DNS 记录 + 证书 + Nginx）
> - [deploy/nginx-https.conf.template](../deploy/nginx-https.conf.template) —— HTTPS Nginx 模板
> - [deploy/setup-server.sh](../deploy/setup-server.sh) —— 服务器基础初始化（先跑这个）

---

## 0. 整体原理（先看懂再动手）

```
Windows 浏览器
   │  ① 解析 sipan.local：走 NRPT 规则 → 直接问 192.168.86.129:53（VM 上的 dnsmasq）
   │  ② 访问 https://192.168.86.129:443，SNI=sipan.local
   ▼
Ubuntu VM
   ├─ dnsmasq：address=/sipan.local/192.168.86.129
   ├─ Nginx：443 使用「本地自签 CA 签发的证书」
   │        SAN = sipan.local / *.sipan.local / 192.168.86.129 / 127.0.0.1
   └─ 本地自签 CA（sipan-CA.crt）→ 导入 Windows「受信任的根证书颁发机构」
        之后浏览器才认这个证书，否则会显示"不安全"
```

关键点：
- **证书必须和域名匹配**：用 IP 访问也行（SAN 里带了 IP），但推荐用域名；
- **浏览器信任的是 CA，不是服务器证书**：把 CA 导入 Windows 一次，后面换域名/重签证书都受信任（只要还是这个 CA 签发）；
- **DNS 只影响解析**：只要 Windows 能把 `sipan.local` 解析到 `192.168.86.129`（dnsmasq 或 hosts 都行），HTTPS 就能用。

---

## 1. 在 Ubuntu VM 上一键配置

```bash
cd ~/sipanblog
git pull origin feat/ci-cd          # 拿到 deploy/setup-https.sh 等文件

# 默认：域名 sipan.local，IP 自动探测（也可以用 --ip 192.168.86.129 指定）
sudo bash deploy/setup-https.sh --domain sipan.local
```

脚本会依次完成并打印结果：

1. 生成本地 CA（10 年有效）和服务器证书（397 天，含 SAN）；
2. 渲染 [Nginx HTTPS 配置](../deploy/nginx-https.conf.template) 并安装，`80 → 443` 跳转；
3. 写 `/etc/dnsmasq.d/sipanblog.conf`：`sipan.local → 192.168.86.129`，重启 dnsmasq；
4. 如果启用了 ufw，自动放行 `53/udp`、`80/tcp`、`443/tcp`；
5. 本机自检 HTTPS 证书链，并打印 Windows 侧要执行的命令。

> 换域名/换 IP 时重跑脚本即可：脚本会自动判断证书 SAN 里有没有新域名，没有就自动重签
> （CA 不变，Windows 不用重新导入 CA）。强制重来：加 `--force-cert`。

---

## 2. Windows 宿主机侧（管理员 PowerShell，只需做一次）

### 2.1 下载并信任本地 CA

证书文件在 VM 的 `/etc/nginx/ssl/sipan-local/sipan-CA.crt`：

```powershell
# 方式 A：scp 下载（Windows 自带 OpenSSH）
cd $env:USERPROFILE\Downloads
scp zhuyuebin@192.168.86.129:/etc/nginx/ssl/sipan-local/sipan-CA.crt .

# 方式 B：先让 DNS 生效，再浏览器打开 http://sipan.local/sipan-ca.crt 下载（HTTP 端口专门放行了这个文件）

# 导入到「受信任的根证书颁发机构」——必须是【管理员】PowerShell
Import-Certificate -FilePath .\sipan-CA.crt -CertStoreLocation Cert:\LocalMachine\Root
```

验证已导入：

```powershell
Get-ChildItem Cert:\LocalMachine\Root | Where-Object { $_.Subject -like '*SipanBlog*' } |
  Format-List Subject, Thumbprint, NotAfter
```

> 为什么必须导入：自签证书的默认状态是"不受信任"，浏览器会报 `NET::ERR_CERT_AUTHORITY_INVALID`。
> 导入 CA 后，浏览器遇到由它签发的 `sipan.local` 证书就会直接显示安全锁。
>
> Chrome / Edge 使用 Windows 证书存储，导入后**重启浏览器**生效。
> Firefox 默认用自己的证书库，需要手动 `设置 → 隐私与安全 → 证书 → 查看证书 → 导入`，
> 或者打开 `about:config` 把 `security.enterprise_roots.enabled` 设为 `true`。

### 2.2 让 `.sipan.local` 走 VM 的 dnsmasq（不影响其他域名）

```powershell
# 管理员 PowerShell：把 .sipan.local 的 DNS 查询交给 VM
Add-DnsClientNrptRule -Namespace ".sipan.local" -NameServers "192.168.86.129"

# 验证解析
Resolve-DnsName sipan.local        # 期望返回 192.168.86.129
```

> NRPT（名称解析策略表）只对 `.sipan.local` 生效，不会影响你上网用的其他 DNS，比直接改
> 网卡 DNS 更安全。撤销规则：`Get-DnsClientNrptRule | Remove-DnsClientNrptRule`。

**如果 `.local` 解析不稳定**（见第 3 节），改用 hosts 文件兜底：

```powershell
# 管理员权限编辑 C:\Windows\System32\drivers\etc\hosts，加一行：
192.168.86.129  sipan.local
```

### 2.3 验收

```powershell
# 1) DNS
Resolve-DnsName sipan.local

# 2) HTTP 跳转（应返回 301）
Invoke-WebRequest -Uri "http://sipan.local/blog/" -MaximumRedirection 0 -ErrorAction SilentlyContinue |
  Select-Object StatusCode, @{n='Location';e={$_.Headers.Location}}

# 3) HTTPS 证书（用本地 CA 校验，不忽略错误）
Invoke-WebRequest -Uri "https://sipan.local/health" -UseBasicParsing -ErrorAction SilentlyContinue |
  Select-Object StatusCode, Content

# 4) 打开浏览器
Start-Process "https://sipan.local/blog/"
```

浏览器里应该看到：
- 地址栏左侧**安全锁**，点开显示证书颁发者为 `SipanBlog Local Dev CA`；
- `https://sipan.local/blog/` 前台首页（**前提是已经部署过前端**，没部署会 403）；
- `https://sipan.local/admin/` 后台登录页；
- `https://sipan.local/health` 返回 `OK`（**前提是后端已启动**，没启动是 502）。

---

## 3. 关于 `.local` 的坑（重要）

`.local` 是 **mDNS 保留域名**（RFC 6762），设计上是给"零配置局域网发现"用的，
Windows 10/11 对 `.local` 有内置 mDNS 解析逻辑，**可能绕开你配置的 DNS**，
出现"有时能解析、有时不行"的情况。三个应对方案：

| 方案 | 做法 | 推荐度 |
|------|------|--------|
| A. hosts 文件兜底 | Windows hosts 加 `192.168.86.129 sipan.local` | ⭐⭐⭐ 最稳 |
| B. 换用 `.test` 域名 | `sudo bash deploy/setup-https.sh --domain sipan.test --force-cert`，Windows 侧 NRPT/hosts 同步改 | ⭐⭐⭐ 更规范 |
| C. 直接用 IP | `https://192.168.86.129/blog/`（证书 SAN 里有 IP，一样受信任） | ⭐⭐ 临时 |

> `.test`、`.example`、`.invalid` 是 RFC 2606 保留给测试的域名，不会和公网冲突，也不会被
> mDNS 抢解析，做本地开发其实比 `.local` 更合适；`home.arpa` 是 RFC 8375 给家庭网络用的。
> 如果你只是想练手 DNS + HTTPS，用 `sipan.test` 体验最顺。

换域名示例：

```bash
# VM 上
sudo bash deploy/setup-https.sh --domain sipan.test --force-cert
```

```powershell
# Windows 上（管理员）：先删旧规则再加新的
Get-DnsClientNrptRule | Remove-DnsClientNrptRule
Add-DnsClientNrptRule -Namespace ".sipan.test" -NameServers "192.168.86.129"
Resolve-DnsName sipan.test
Start-Process "https://sipan.test/blog/"
```

---

## 4. 证书细节

| 项目 | 值 |
|------|-----|
| 证书目录 | `/etc/nginx/ssl/sipan-local/` |
| 本地 CA | `sipan-CA.crt`（公钥，可分发）、`sipan-CA.key`（私钥，600，勿外传） |
| 服务器证书 | `server.crt`、`server.key`（600） |
| CA 有效期 | 10 年 |
| 服务器证书有效期 | 397 天（Chrome 对公开 CA 的 398 天上限，本地 CA 也留余量） |
| SAN | `sipan.local`、`*.sipan.local`、`192.168.86.129`、`127.0.0.1` |
| 换证书 | `sudo bash deploy/setup-https.sh --force-cert`（会同时重签服务器证书） |

手动检查证书内容：

```bash
sudo openssl x509 -in /etc/nginx/ssl/sipan-local/server.crt -noout -subject -dates -ext subjectAltName
sudo openssl verify -CAfile /etc/nginx/ssl/sipan-local/sipan-CA.crt /etc/nginx/ssl/sipan-local/server.crt
```

**为什么没开 HSTS**：本地开发如果证书出问题，HSTS 会让浏览器一直强制 https 且无法点"继续访问"，
很难回退。模板里保留了注释开关，正式环境再打开。

**为什么不建议用 IP 当访问入口**：可以用（SAN 有 IP），但 IP 变了证书就要重签，域名更省事。

---

## 5. 与 CI/CD 流水线的关系

- **部署流水线不用改**：`.github/workflows/ci-cd.yml` 的健康检查是
  `http://127.0.0.1:8080/health`（服务器本机直连后端），不经过 Nginx/HTTPS；
- **前端构建变量保持为空**：`VITE_API_BASE_URL` 不要配（或配 `https://sipan.local`）。为空时前端按"同源"
  请求 `https://sipan.local/api/...`，与 HTTPS 完美配合；如果之前在 GitHub 仓库里把它配成了
  `http://192.168.86.129`，HTTPS 页面里会因**混合内容**被浏览器拦截，必须清掉；
- **Nginx 配置不在流水线里**：`deploy/setup-https.sh` 是手动执行的一次性配置。以后重跑
  `deploy/setup-server.sh` 时会检测到已启用 HTTPS 配置，**不会**把 HTTPS 覆盖回 HTTP；
- 日常改代码 → push master → 流水线只替换 `app.jar` 和前端静态文件，HTTPS/DNS 配置保持不变。

---

## 6. 故障排查

| 现象 | 排查方向 |
|------|----------|
| `https://sipan.local` 打不开、连接超时 | VM 上 `ss -ltnp \| grep 443`（Nginx 是否监听）；`sudo ufw status` 是否放行 443；`sudo nginx -t` |
| 浏览器报 `ERR_CERT_AUTHORITY_INVALID` | CA 没导入、导入到了「当前用户」而不是「本地计算机」、或浏览器没重启；Firefox 需单独导入 |
| 浏览器报 `ERR_CERT_COMMON_NAME_INVALID` | 访问的域名不在证书 SAN 里：确认用的是 `sipan.local` 而不是别的名字；换过域名/IP 后要 `--force-cert` 重签 |
| 能 ping 通 IP 但域名解析不了 | 用 `Resolve-DnsName sipan.local -Server 192.168.86.129` 直接问 dnsmasq；不通说明 dnsmasq 没监听局域网 IP（检查 `/etc/dnsmasq.conf` 的 `listen-address` / `interface`）；通了说明 NRPT 规则没生效 |
| `.local` 时好时坏 | 见第 3 节，换 `.test` 或在 hosts 写死 |
| `https://sipan.local/blog/` 返回 403 | 前端还没部署（`/var/www/sipanblog/blog/` 是空目录）→ 跑一次流水线 |
| `https://sipan.local/health` 返回 502 | Nginx 正常、后端没启动 → `sudo systemctl status sipanblog`，看 `/opt/sipanblogapp/logs/application.log` |
| 图片/接口请求被浏览器拦截 | 检查 GitHub 仓库变量 `VITE_API_BASE_URL` 是否被配成了 `http://...`（HTTPS 页面不能请求 HTTP） |
| 想撤销全部配置 | `sudo rm /etc/dnsmasq.d/sipanblog.conf && sudo systemctl restart dnsmasq`；Nginx 换回 HTTP：`sudo cp nginx.conf.example /etc/nginx/sites-available/sipanblog && sudo nginx -t && sudo systemctl reload nginx`；Windows 删 NRPT 规则 |

---

## 7. 进阶：用 mkcert 代替自签 CA（可选）

`mkcert` 会自动生成一个"本地根 CA"并帮你装进系统信任库，比手动 openssl + 导入更省心
（适合本机开发、不想在 Windows 上手动导证书的人）：

```bash
# Ubuntu 上
sudo apt install -y mkcert libnss3-tools
mkcert -install                                   # 生成本机 CA
mkcert sipan.local "*.sipan.local" 192.168.86.129 # 签发服务器证书

# 把 mkcert 的根 CA 装到 Windows：
# 在 Windows 上装 mkcert（choco install mkcert / scoop install mkcert），
# 然后执行 mkcert -install 会导入它自己的根 CA；
# 或者把 Ubuntu 上 `mkcert -CAROOT` 目录里的 rootCA.pem 拷到 Windows 手动导入。
```

不过 mkcert 在 Ubuntu 装的 CA 和 Windows 装的是**两个不同的 CA**，跨机器信任还是要手动导入
`rootCA.pem`。所以本项目的脚本选择"自己生成 CA + 手动导入一次"，流程更透明、不依赖额外工具。

---

## 8. 文件一览

| 文件 | 作用 |
|------|------|
| [deploy/setup-https.sh](../deploy/setup-https.sh) | 一键：dnsmasq 记录 + 证书 + Nginx HTTPS |
| [deploy/nginx-https.conf.template](../deploy/nginx-https.conf.template) | HTTPS Nginx 配置模板（`@DOMAIN@` / `@IP@` 占位符） |
| [deploy/setup-server.sh](../deploy/setup-server.sh) | 服务器基础初始化（已加 HTTPS 配置保护） |
| [nginx.conf.example](../nginx.conf.example) | HTTP 基础配置（不带 HTTPS 时使用） |
