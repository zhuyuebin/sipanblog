#!/usr/bin/env bash
# ============================================================================
# 思泮博客系统 - 局域网域名 + 自签 HTTPS 一键配置
# ----------------------------------------------------------------------------
# 适用场景：VMware NAT 局域网 Ubuntu，想让 Windows 宿主机用
#           https://sipan.local/blog/ 这样的域名访问站点。
#
# 这个脚本做三件事（可重复执行，幂等）：
#   1. dnsmasq 增加一条记录：<domain> → 本机局域网 IP（供局域网内解析）
#   2. openssl 生成本地 CA + 服务器证书
#      （SAN 包含：域名、*.域名、局域网 IP、127.0.0.1，后面换域名会自动重签）
#   3. 渲染 Nginx HTTPS 站点配置：80 跳 443，/blog/ /admin/ /api/ /files/ /health 全部走 HTTPS
#
# 用法（在仓库根目录、Ubuntu 上执行）：
#   sudo bash deploy/setup-https.sh                          # 默认 sipan.local + 自动探测 IP
#   sudo bash deploy/setup-https.sh --domain sipan.test      # 建议：.test 比 .local 更稳（见文档）
#   sudo bash deploy/setup-https.sh --ip 192.168.86.129      # 手动指定 IP
#   sudo bash deploy/setup-https.sh --skip-dns               # 不配 dnsmasq，改用 Windows hosts
#   sudo bash deploy/setup-https.sh --force-cert             # 强制重新生成证书
#
# Windows 宿主机还需要做 2 步（脚本结束会打印现成命令）：
#   1. 把 sipan-CA.crt 导入「受信任的根证书颁发机构」
#   2. 把 .sipan.local 的 DNS 解析指向这台 VM（NRPT 规则，或 hosts 文件）
# 完整手册：docs/LOCAL_DOMAIN_HTTPS.md
# ============================================================================
set -euo pipefail

DOMAIN="sipan.local"
IP=""
SKIP_DNS=0
FORCE_CERT=0

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_DIR="$(dirname "$SCRIPT_DIR")"
CERT_DIR="/etc/nginx/ssl/sipan-local"
NGINX_SITE="/etc/nginx/sites-available/sipanblog"
DNSMASQ_CONF="/etc/dnsmasq.d/sipanblog.conf"

die()  { printf '\033[1;31m✘ %s\033[0m\n' "$*" >&2; exit 1; }
ok()   { printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
warn() { printf '\033[1;33m⚠ %s\033[0m\n' "$*"; }
info() { printf '\n\033[1;34m▶ %s\033[0m\n' "$*"; }

usage() {
  cat <<'EOF'
用法: sudo bash deploy/setup-https.sh [选项]

选项:
  --domain <域名>   局域网域名（默认 sipan.local；推荐 sipan.test 避开 mDNS 保留域名）
  --ip <IPv4>       服务器局域网 IP（默认自动用 hostname -I 探测）
  --skip-dns        不配置 dnsmasq（改用 Windows hosts 文件解析）
  --force-cert      强制重新生成 CA 和服务器证书
  -h, --help        显示本帮助
EOF
  exit 0
}

while [ $# -gt 0 ]; do
  case "$1" in
    --domain)     DOMAIN="${2:-}"; shift 2 ;;
    --ip)         IP="${2:-}"; shift 2 ;;
    --skip-dns)   SKIP_DNS=1; shift ;;
    --force-cert) FORCE_CERT=1; shift ;;
    -h|--help)    usage ;;
    *) die "未知参数: $1（--help 查看用法）" ;;
  esac
done

# ---------------------------------------------------------------------------
# 0. 基础检查
# ---------------------------------------------------------------------------
[ "$(id -u)" -eq 0 ] || die "请用 sudo 运行：sudo bash deploy/setup-https.sh ..."
for c in nginx openssl curl; do
  command -v "$c" >/dev/null 2>&1 || die "缺少命令 $c，请先安装"
done

if [ -z "$IP" ]; then
  IP="$(hostname -I 2>/dev/null | tr ' ' '\n' | grep -vE '^(127\.|$)' | head -n1 || true)"
fi
[ -n "$IP" ] || die "无法自动探测局域网 IP，请用 --ip <IP> 指定"
[[ "$IP" =~ ^[0-9]{1,3}(\.[0-9]{1,3}){3}$ ]] || die "IP 格式不合法: $IP"
[[ "$DOMAIN" =~ ^[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?$ ]] || die "域名格式不合法: $DOMAIN"

SSH_USER="${SUDO_USER:-$(id -un)}"
info "域名: $DOMAIN  服务器 IP: $IP  （示例运维用户: $SSH_USER）"

if [[ "$DOMAIN" == *.local ]]; then
  warn ".local 是 mDNS 保留域名（RFC 6762），Windows 偶尔会优先走 mDNS 导致解析不稳定。"
  warn "如果遇到解析问题：改用 --domain sipan.test，或在 Windows hosts 文件里加一条静态记录（见输出末尾）。"
fi

# ---------------------------------------------------------------------------
# 1. 证书（本地 CA + 服务器证书）
# ---------------------------------------------------------------------------
info "准备本地 CA 与服务器证书：$CERT_DIR"
mkdir -p "$CERT_DIR"
chmod 755 "$CERT_DIR"

NEED_SERVER_CERT=0
if [ ! -f "$CERT_DIR/server.crt" ] || [ ! -f "$CERT_DIR/server.key" ]; then
  NEED_SERVER_CERT=1
elif [ "$FORCE_CERT" -eq 1 ]; then
  NEED_SERVER_CERT=1
  warn "按 --force-cert 强制重新生成"
else
  SAN_TEXT="$(openssl x509 -in "$CERT_DIR/server.crt" -noout -text 2>/dev/null || true)"
  if ! grep -q "DNS:$DOMAIN" <<<"$SAN_TEXT" || ! grep -q "IP Address:$IP" <<<"$SAN_TEXT"; then
    NEED_SERVER_CERT=1
    warn "现有证书不包含 $DOMAIN / $IP，自动重新签发（CA 保持不变，Windows 无需重装 CA）"
  fi
fi

if [ "$NEED_SERVER_CERT" -eq 1 ]; then
  # CA 已存在且不是强制重建时复用 CA，这样 Windows 里导入过的 CA 证书继续有效
  if [ ! -f "$CERT_DIR/sipan-CA.key" ] || [ ! -f "$CERT_DIR/sipan-CA.crt" ] || [ "$FORCE_CERT" -eq 1 ]; then
    openssl genrsa -out "$CERT_DIR/sipan-CA.key" 4096 >/dev/null 2>&1
    openssl req -x509 -new -nodes -sha256 -days 3650 \
      -key "$CERT_DIR/sipan-CA.key" \
      -out "$CERT_DIR/sipan-CA.crt" \
      -subj "/C=CN/O=SipanBlog Local/CN=SipanBlog Local Dev CA"
    ok "已生成本地 CA（10 年有效）"
  fi

  openssl genrsa -out "$CERT_DIR/server.key" 2048 >/dev/null 2>&1
  openssl req -new -key "$CERT_DIR/server.key" \
    -out "$CERT_DIR/server.csr" \
    -subj "/C=CN/O=SipanBlog Local/CN=$DOMAIN"

  cat > "$CERT_DIR/server.ext" <<EOF
authorityKeyIdentifier=keyid,issuer
basicConstraints=CA:FALSE
keyUsage=digitalSignature, keyEncipherment
extendedKeyUsage=serverAuth
subjectAltName=@alt_names

[alt_names]
DNS.1=$DOMAIN
DNS.2=*.$DOMAIN
IP.1=$IP
IP.2=127.0.0.1
EOF

  openssl x509 -req -in "$CERT_DIR/server.csr" \
    -CA "$CERT_DIR/sipan-CA.crt" -CAkey "$CERT_DIR/sipan-CA.key" -CAcreateserial \
    -out "$CERT_DIR/server.crt" -days 397 -sha256 -extfile "$CERT_DIR/server.ext" 2>/dev/null
  rm -f "$CERT_DIR/server.csr"
  ok "已签发服务器证书（397 天；SAN: $DOMAIN, *.$DOMAIN, $IP, 127.0.0.1）"
else
  ok "已存在有效证书，直接复用（重新生成用 --force-cert）"
fi

chmod 600 "$CERT_DIR"/*.key 2>/dev/null || true
chmod 644 "$CERT_DIR"/*.crt 2>/dev/null || true
openssl verify -CAfile "$CERT_DIR/sipan-CA.crt" "$CERT_DIR/server.crt" >/dev/null \
  && ok "证书链校验通过" || die "证书校验失败，请检查 $CERT_DIR"
CA_FP="$(openssl x509 -in "$CERT_DIR/sipan-CA.crt" -noout -fingerprint -sha256 | cut -d= -f2)"
echo "  CA SHA-256 指纹: $CA_FP"

# ---------------------------------------------------------------------------
# 2. 渲染并安装 Nginx HTTPS 配置
# ---------------------------------------------------------------------------
info "渲染 Nginx HTTPS 配置"
TEMPLATE="$REPO_DIR/deploy/nginx-https.conf.template"
[ -f "$TEMPLATE" ] || die "找不到模板: $TEMPLATE"

BACKUP=""
if [ -f "$NGINX_SITE" ]; then
  BACKUP="/tmp/sipanblog-nginx-$(date +%s).bak"
  cp -a "$NGINX_SITE" "$BACKUP"
fi

sed -e "s|@DOMAIN@|$DOMAIN|g" -e "s|@IP@|$IP|g" "$TEMPLATE" > /tmp/sipanblog-https.conf
install -m 644 /tmp/sipanblog-https.conf "$NGINX_SITE"
rm -f /tmp/sipanblog-https.conf
ln -sf "$NGINX_SITE" /etc/nginx/sites-enabled/sipanblog
rm -f /etc/nginx/sites-enabled/default

if ! nginx -t; then
  if [ -n "$BACKUP" ]; then
    cp -a "$BACKUP" "$NGINX_SITE"
    warn "已恢复原来的 Nginx 配置: $NGINX_SITE"
  fi
  die "Nginx 配置校验失败（上方有具体报错），未生效"
fi
systemctl reload nginx 2>/dev/null || systemctl restart nginx
ok "Nginx 已启用 HTTPS：https://$DOMAIN/"

# ---------------------------------------------------------------------------
# 3. dnsmasq：域名 → 本机局域网 IP
# ---------------------------------------------------------------------------
if [ "$SKIP_DNS" -eq 1 ]; then
  warn "已按 --skip-dns 跳过 dnsmasq；请在 Windows hosts 里加：$IP  $DOMAIN"
elif command -v dnsmasq >/dev/null 2>&1; then
  info "配置 dnsmasq：$DOMAIN → $IP"
  cat > "$DNSMASQ_CONF" <<EOF
# 思泮博客本地域名解析（由 deploy/setup-https.sh 生成于 $(date '+%F %T')）
address=/$DOMAIN/$IP
EOF
  if ! dnsmasq --test >/dev/null 2>&1; then
    rm -f "$DNSMASQ_CONF"
    die "dnsmasq 配置校验失败，已移除本次写入"
  fi
  systemctl restart dnsmasq 2>/dev/null || systemctl restart dnsmasq.service 2>/dev/null || true
  if systemctl is-active --quiet dnsmasq 2>/dev/null; then
    ok "dnsmasq 已重载"
  else
    warn "dnsmasq 未在运行，请检查: systemctl status dnsmasq"
  fi

  if command -v dig >/dev/null 2>&1; then
    ANS="$(dig +short @"$IP" "$DOMAIN" 2>/dev/null | head -n1 || true)"
    if [ "$ANS" = "$IP" ]; then
      ok "DNS 验证通过：从 $IP:53 查询 $DOMAIN → $ANS（局域网可解析）"
    else
      warn "从 $IP:53 查询 $DOMAIN 失败（结果: ${ANS:-空}）"
      warn "常见原因：dnsmasq 只监听了 127.0.0.1。检查 /etc/dnsmasq.conf 里的 listen-address/interface，"
      warn "例如加: listen-address=127.0.0.1,$IP 和 bind-interfaces，然后 systemctl restart dnsmasq"
      warn "临时替代方案：Windows hosts 文件加一行  $IP  $DOMAIN"
    fi
  else
    warn "未安装 dig，跳过 DNS 验证（sudo apt install -y dnsutils 后再执行本脚本）"
  fi
else
  warn "未检测到 dnsmasq，跳过 DNS 配置；请在 Windows hosts 加：$IP  $DOMAIN"
fi

# ---------------------------------------------------------------------------
# 4. 防火墙（如启用 ufw）
# ---------------------------------------------------------------------------
if command -v ufw >/dev/null 2>&1 && ufw status 2>/dev/null | grep -q "Status: active"; then
  ufw allow 80/tcp >/dev/null 2>&1 || true
  ufw allow 443/tcp >/dev/null 2>&1 || true
  ufw allow 53/udp >/dev/null 2>&1 || true
  ok "ufw 已放行 80/tcp、443/tcp、53/udp"
fi

# ---------------------------------------------------------------------------
# 5. 本机自检
# ---------------------------------------------------------------------------
info "HTTPS 自检（在服务器本机发起）"
HTTPS_CODE="$(curl -k -s -o /dev/null -w '%{http_code}' --resolve "$DOMAIN:443:$IP" "https://$DOMAIN/health" || echo 000)"
HTTP_CODE="$(curl -s -o /dev/null -w '%{http_code}' --resolve "$DOMAIN:80:$IP" "http://$DOMAIN/blog/" || echo 000)"
echo "  https://$DOMAIN/health → HTTP $HTTPS_CODE   （200 = 后端已部署；502 = Nginx 正常但后端还没部署）"
echo "  http://$DOMAIN/blog/   → HTTP $HTTP_CODE   （301 = 已正确跳转 HTTPS）"
if curl -s --cacert "$CERT_DIR/sipan-CA.crt" -o /dev/null --resolve "$DOMAIN:443:$IP" "https://$DOMAIN/health"; then
  ok "用本地 CA 校验 HTTPS 证书通过（说明证书链配置正确）"
else
  warn "用本地 CA 校验 HTTPS 失败，请检查: nginx -t && systemctl status nginx"
fi

# ---------------------------------------------------------------------------
# 6. 输出 Windows 宿主机侧操作
# ---------------------------------------------------------------------------
cat <<EOF

================================================================================
✅ 域名 + HTTPS 配置完成
--------------------------------------------------------------------------------
域名        : $DOMAIN
服务器 IP   : $IP
证书目录    : $CERT_DIR
              sipan-CA.crt  ← 需导入 Windows「受信任的根证书颁发机构」
              server.crt / server.key
Nginx 配置  : $NGINX_SITE（80 跳 443）
dnsmasq     : $DNSMASQ_CONF
--------------------------------------------------------------------------------
Windows 宿主机还要做 2 步（管理员 PowerShell）：

  1) 下载并导入本地 CA（只做一次，之后所有签发给 $DOMAIN 的证书都受信任）
     # 方式 A：在 Windows PowerShell 里 scp 下载
     scp $SSH_USER@$IP:$CERT_DIR/sipan-CA.crt .
     # 方式 B：DNS 生效后，浏览器打开 http://$DOMAIN/sipan-ca.crt 下载
     Import-Certificate -FilePath .\\sipan-CA.crt -CertStoreLocation Cert:\\LocalMachine\\Root

  2) 让 .$DOMAIN 的 DNS 查询走这台 VM 的 dnsmasq（不影响其他域名）
     Add-DnsClientNrptRule -Namespace ".$DOMAIN" -NameServers "$IP"

     验证：Resolve-DnsName $DOMAIN     # 应返回 $IP
           Start-Process "https://$DOMAIN/blog/"

  如果 .local 在 Windows 上解析不稳定（mDNS 保留域名），两个办法：
     a) 直接加 hosts（最稳）：用管理员权限编辑
        C:\\Windows\\System32\\drivers\\etc\\hosts
        加一行：$IP  $DOMAIN
     b) 换域名：sudo bash deploy/setup-https.sh --domain sipan.test --force-cert
        Windows 侧把上面 NRPT/hosts 里的域名同步换成 sipan.test

  撤销 NRPT 规则：Get-DnsClientNrptRule | Remove-DnsClientNrptRule
--------------------------------------------------------------------------------
常见状态说明：
  - 浏览器出现证书警告：CA 还没导入，或导入到了「当前用户」而不是「本地计算机」
  - /blog/ 403、/health 502：后端/前端还没部署，跑一次 GitHub Actions 流水线即可
  - 443 连不上：nginx 未重载或 VM 防火墙挡了 443
================================================================================
EOF
