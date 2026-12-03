#!/usr/bin/env bash
# ============================================================================
# 思泮博客系统 - 局域网 Ubuntu 服务器一次性初始化脚本
# ----------------------------------------------------------------------------
# 适用场景：VMware 模拟的局域网 Ubuntu（NAT 网络），已安装 JDK 17 / MySQL 8 /
#           Redis / Nginx，并已在该机器上注册了 GitHub Actions self-hosted runner。
#
# 这个脚本会做（全部幂等，可重复执行）：
#   1. 检查 Java 17 / MySQL / Redis / Nginx / runner 状态
#   2. 创建应用专用低权限用户 sipan
#   3. 创建 /opt/sipanblogapp 与 /var/www/sipanblog 目录并授权给 runner 用户
#   4. 生成 /etc/sipanblog/sipanblog.env（含随机 JWT/AES 密钥，不进 Git）
#   5. 安装 systemd 服务 sipanblog.service
#   6. 给 runner 用户配置精确的最小 sudo 权限（只允许启停 sipanblog）
#   7. 安装 Nginx 站点配置并重载
#   8. 可选：初始化数据库并导入 init.sql（--init-db）
#
# 用法（在仓库根目录执行）：
#   # 完整初始化（含建库导数据）
#   sudo bash deploy/setup-server.sh \
#        --db-password 'YourDbPass123' --init-db
#
#   # 只装运行环境，数据库手动处理
#   sudo bash deploy/setup-server.sh --db-password 'YourDbPass123'
#
#   # 查看全部参数
#   sudo bash deploy/setup-server.sh --help
# ============================================================================
set -euo pipefail

APP_USER="sipan"
APP_GROUP="sipan"
APP_DIR="/opt/sipanblogapp"
WEB_ROOT="/var/www/sipanblog"
ENV_DIR="/etc/sipanblog"
ENV_FILE="$ENV_DIR/sipanblog.env"
SERVICE="sipanblog"

DB_NAME="sipanblogsystem"
DB_USER="sipan"
DB_PASSWORD=""
INIT_DB=0
FORCE_ENV=0
SKIP_NGINX=0
SKIP_RUNNER_RESTART=0
RUNNER_USER_ARG=""

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_DIR="$(dirname "$SCRIPT_DIR")"
SERVER_IP="$(hostname -I 2>/dev/null | awk '{print $1}')"

die()  { printf '\033[1;31m✘ %s\033[0m\n' "$*" >&2; exit 1; }
ok()   { printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
warn() { printf '\033[1;33m⚠ %s\033[0m\n' "$*"; }
info() { printf '\n\033[1;34m▶ %s\033[0m\n' "$*"; }

usage() {
  cat <<'EOF'
用法: sudo bash deploy/setup-server.sh [选项]

选项:
  --db-user <用户名>     应用数据库账号（默认 sipan）
  --db-password <密码>   应用数据库账号的密码（必填；不是 MySQL root 密码）。
                         脚本会用 sudo mysql 自动创建/重置该账号并授权，
                         同时把密码写入 /etc/sipanblog/sipanblog.env
  --db-name <库名>       数据库名（默认 sipanblogsystem）
  --init-db              创建数据库/账号并导入 src/main/resources/db/init.sql
  --runner-user <用户名> 指定 GitHub Actions self-hosted runner 的运行用户
                         （默认自动从 systemd 服务中探测）
  --force-env            覆盖已存在的 /etc/sipanblog/sipanblog.env
  --skip-nginx           跳过 Nginx 配置安装
  --skip-runner-restart  不重启 runner 服务（组权限更新后需要重启 runner 才生效）
  -h, --help             显示本帮助
EOF
  exit 0
}

while [ $# -gt 0 ]; do
  case "$1" in
    --db-user)      DB_USER="${2:-}"; shift 2 ;;
    --db-password)  DB_PASSWORD="${2:-}"; shift 2 ;;
    --db-name)      DB_NAME="${2:-}"; shift 2 ;;
    --init-db)      INIT_DB=1; shift ;;
    --runner-user)  RUNNER_USER_ARG="${2:-}"; shift 2 ;;
    --force-env)    FORCE_ENV=1; shift ;;
    --skip-nginx)   SKIP_NGINX=1; shift ;;
    --skip-runner-restart) SKIP_RUNNER_RESTART=1; shift ;;
    -h|--help)      usage ;;
    *) die "未知参数: $1（--help 查看用法）" ;;
  esac
done

# ---------------------------------------------------------------------------
# 1. 基础检查
# ---------------------------------------------------------------------------
[ "$(id -u)" -eq 0 ] || die "请用 sudo 运行：sudo bash deploy/setup-server.sh ..."

if [ -f /etc/os-release ]; then
  . /etc/os-release
  case "${ID:-}" in
    ubuntu|debian) ok "操作系统: ${PRETTY_NAME:-$ID}" ;;
    *) warn "当前系统 ${PRETTY_NAME:-$ID} 非 Ubuntu/Debian，脚本按 Debian 系处理" ;;
  esac
fi

for c in java nginx mysql curl openssl; do
  command -v "$c" >/dev/null 2>&1 || die "缺少命令 $c，请先安装（apt install -y ...）"
done

JAVA_MAJOR="$(java -version 2>&1 | head -n1 | sed -E 's/.*version "([0-9]+).*/\1/')"
[ -n "$JAVA_MAJOR" ] && [ "$JAVA_MAJOR" -ge 17 ] || die "需要 JDK 17+（当前: ${JAVA_MAJOR:-未知}）"
ok "JDK 版本: $JAVA_MAJOR"

systemctl is-active --quiet mysql 2>/dev/null || warn "MySQL 服务未运行：sudo systemctl start mysql"
# Ubuntu 用 apt 装的 MySQL 8 默认 root 走 auth_socket：sudo mysql 免密即可。
# 这里提前验证 root 访问方式，避免后面建库时才报错。
if mysql -N -B -e "SELECT 1" >/dev/null 2>&1; then
  ok "MySQL root 可免密登录（auth_socket），不需要 MySQL root 密码"
else
  warn "无法免密登录 MySQL root（root 可能设置过密码）。"
  warn "若 root 有密码，请改用：MYSQL_ROOT_PASSWORD='root密码' sudo -E bash deploy/setup-server.sh ..."
fi
systemctl is-active --quiet nginx 2>/dev/null || warn "Nginx 服务未运行：sudo systemctl start nginx"
if command -v redis-cli >/dev/null 2>&1; then
  if [ "$(redis-cli ping 2>/dev/null || true)" = "PONG" ]; then
    ok "Redis 运行正常（推荐功能：热门/推荐缓存）"
  else
    warn "Redis 未运行。应用可以启动，但推荐/热门缓存相关功能会报错，建议: sudo systemctl start redis-server"
  fi
else
  warn "未安装 Redis，推荐/热门缓存相关功能会受影响（可选）"
fi

# ---------------------------------------------------------------------------
# 2. 探测 self-hosted runner 的运行用户
# ---------------------------------------------------------------------------
RUNNER_UNIT=""
DETECTED_RUNNER_USER=""
RUNNER_UNIT="$(systemctl list-units --type=service --all --no-legend 'actions.runner.*.service' 2>/dev/null | awk '{print $1}' | head -n1 || true)"
if [ -n "$RUNNER_UNIT" ]; then
  DETECTED_RUNNER_USER="$(systemctl show -p User --value "$RUNNER_UNIT" 2>/dev/null || true)"
  ok "检测到 self-hosted runner: $RUNNER_UNIT（运行用户: ${DETECTED_RUNNER_USER:-未知}）"
else
  warn "未检测到 GitHub Actions self-hosted runner 服务（actions.runner.*）"
fi

RUNNER_USER=""
if [ -n "$RUNNER_USER_ARG" ]; then
  RUNNER_USER="$RUNNER_USER_ARG"
elif [ -n "$DETECTED_RUNNER_USER" ]; then
  RUNNER_USER="$DETECTED_RUNNER_USER"
elif [ -n "${SUDO_USER:-}" ] && [ "${SUDO_USER:-}" != "root" ]; then
  RUNNER_USER="$SUDO_USER"
fi

if [ -z "$RUNNER_USER" ]; then
  die "无法确定 runner 用户。请先安装 runner，或使用 --runner-user <用户名> 指定。\
runner 安装文档: https://docs.github.com/actions/hosting-your-own-runners"
fi
id -u "$RUNNER_USER" >/dev/null 2>&1 || die "用户 $RUNNER_USER 不存在"
if [ "$RUNNER_USER" = "root" ]; then
  warn "runner 以 root 运行（不推荐，公开仓库尤其危险）；本脚本将跳过 sudo 配置"
fi
ok "runner 用户: $RUNNER_USER"
[ -n "$SERVER_IP" ] && info "服务器 IP: $SERVER_IP（Windows 浏览器访问 http://$SERVER_IP/blog/）"

# ---------------------------------------------------------------------------
# 3. 创建应用专用用户与目录
# ---------------------------------------------------------------------------
info "创建应用用户 $APP_USER / 组 $APP_GROUP"
getent group "$APP_GROUP" >/dev/null || groupadd --system "$APP_GROUP"
getent passwd "$APP_USER" >/dev/null || useradd --system \
  --gid "$APP_GROUP" --home-dir "$APP_DIR" --no-create-home \
  --shell /usr/sbin/nologin "$APP_USER"
ok "用户与组就绪"

info "创建目录结构"
mkdir -p "$APP_DIR"/logs "$APP_DIR"/releases \
         "$APP_DIR"/upload-files/avatar "$APP_DIR"/upload-files/postPhoto "$APP_DIR"/upload-files/postFile
mkdir -p "$WEB_ROOT"/blog "$WEB_ROOT"/admin
mkdir -p "$ENV_DIR"

chown -R "$RUNNER_USER":"$APP_GROUP" "$APP_DIR" "$WEB_ROOT"
find "$APP_DIR" "$WEB_ROOT" -type d -exec chmod 2775 {} +
find "$APP_DIR" "$WEB_ROOT" -type f -exec chmod 664 {} +
ok "目录已创建：$APP_DIR、$WEB_ROOT"

# runner 用户加入应用组（部署脚本需要写上传目录/静态目录）
if [ "$RUNNER_USER" != "root" ]; then
  usermod -aG "$APP_GROUP" "$RUNNER_USER"
  ok "已将 $RUNNER_USER 加入 $APP_GROUP 组（需重启 runner 生效）"
fi

# ---------------------------------------------------------------------------
# 4. 生成环境变量文件（含机密）
# ---------------------------------------------------------------------------
info "配置环境变量文件 $ENV_FILE"
if [ -f "$ENV_FILE" ] && [ "$FORCE_ENV" -eq 0 ]; then
  warn "已存在，跳过生成（如需覆盖请加 --force-env，或手动 sudo nano $ENV_FILE）"
else
  [ -n "$DB_PASSWORD" ] || die "--db-password 必填：它既是数据库密码，也要写进 $ENV_FILE"
  # EnvironmentFile 对空格/特殊字符敏感，提前提醒
  if ! [[ "$DB_PASSWORD" =~ ^[A-Za-z0-9_.@%+:=,-]+$ ]]; then
    warn "数据库密码含空格或特殊字符，写入 EnvironmentFile 后可能解析异常，建议改用字母数字组合"
  fi
  JWT_SECRET="$(openssl rand -hex 48)"
  AES_KEY="$(openssl rand -hex 32)"
  umask 077
  cat > "$ENV_FILE" <<EOF
# 由 deploy/setup-server.sh 自动生成于 $(date '+%F %T')
# 这个文件是本机机密，不要提交到 Git / GitHub
DB_HOST=127.0.0.1
DB_PORT=3306
DB_USERNAME=$DB_USER
DB_PASSWORD=$DB_PASSWORD
JWT_SECRET=$JWT_SECRET
AES_KEY=$AES_KEY
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_PASSWORD=
MAIL_HOST=smtp.qq.com
MAIL_USERNAME=
MAIL_PASSWORD=
SERVER_PORT=8080
LOGGING_LEVEL_COM_SIPANBLOG_SIPANBLOGSYSTEM=INFO
EOF
  chown root:"$APP_GROUP" "$ENV_FILE"
  chmod 640 "$ENV_FILE"
  ok "已生成 $ENV_FILE（权限 640，密钥已随机生成）"
fi

# ---------------------------------------------------------------------------
# 5. 安装 systemd 服务
# ---------------------------------------------------------------------------
info "安装 systemd 服务 $SERVICE.service"
[ -f "$REPO_DIR/sipanblog.service" ] || die "找不到 $REPO_DIR/sipanblog.service"
install -m 644 "$REPO_DIR/sipanblog.service" "/etc/systemd/system/$SERVICE.service"
systemctl daemon-reload
systemctl enable "$SERVICE" >/dev/null 2>&1
ok "服务已安装并设为开机自启"

# ---------------------------------------------------------------------------
# 6. 给 runner 用户配置最小 sudo 权限（只允许启停本应用服务）
# ---------------------------------------------------------------------------
if [ "$RUNNER_USER" != "root" ]; then
  info "配置 sudo 权限 /etc/sudoers.d/sipanblog-deploy"
  SYSTEMCTL="$(command -v systemctl)"
  SUDOERS="/etc/sudoers.d/sipanblog-deploy"
  cat > "$SUDOERS" <<EOF
# 由 deploy/setup-server.sh 生成
# 允许 GitHub Actions runner 用户（$RUNNER_USER）免密启停思泮博客服务，用于自动部署
$RUNNER_USER ALL=(root) NOPASSWD: $SYSTEMCTL start $SERVICE, $SYSTEMCTL stop $SERVICE, $SYSTEMCTL restart $SERVICE
EOF
  chmod 440 "$SUDOERS"
  if command -v visudo >/dev/null 2>&1; then
    visudo -cf "$SUDOERS" >/dev/null || die "sudoers 文件校验失败，已中止"
  fi
  ok "sudo 权限已配置"
fi

# ---------------------------------------------------------------------------
# 7. 安装 Nginx 站点配置
# ---------------------------------------------------------------------------
if [ "$SKIP_NGINX" -eq 0 ]; then
  info "安装 Nginx 站点配置"
  if grep -q 'ssl_certificate' /etc/nginx/sites-available/sipanblog 2>/dev/null; then
    # 已经通过 deploy/setup-https.sh 启用了 HTTPS，别用 HTTP 配置把它覆盖掉
    ok "检测到 Nginx 已启用 HTTPS 配置，跳过覆盖（如需重装 HTTP 配置请先删除该文件）"
  else
    [ -f "$REPO_DIR/nginx.conf.example" ] || die "找不到 $REPO_DIR/nginx.conf.example"
    install -m 644 "$REPO_DIR/nginx.conf.example" /etc/nginx/sites-available/sipanblog
    ln -sf /etc/nginx/sites-available/sipanblog /etc/nginx/sites-enabled/sipanblog
    rm -f /etc/nginx/sites-enabled/default
    nginx -t || die "nginx 配置校验失败，请检查 /etc/nginx/sites-available/sipanblog"
    systemctl enable nginx >/dev/null 2>&1 || true
    systemctl reload nginx 2>/dev/null || systemctl restart nginx
    ok "Nginx 已配置并重载"
  fi
else
  warn "已按 --skip-nginx 跳过 Nginx 配置"
fi

# ---------------------------------------------------------------------------
# 8. 初始化数据库（可选）
# ---------------------------------------------------------------------------
if [ "$INIT_DB" -eq 1 ]; then
  info "初始化 MySQL 数据库"
  DB_NAME="$DB_NAME" DB_USER="$DB_USER" DB_PASSWORD="$DB_PASSWORD" \
    bash "$SCRIPT_DIR/init-database.sh" \
      --database "$DB_NAME" --user "$DB_USER" --password "$DB_PASSWORD"
else
  warn "未加 --init-db，数据库未初始化。可稍后手动执行："
  echo "    sudo bash deploy/init-database.sh --user $DB_USER --password '你的密码'"
fi

# ---------------------------------------------------------------------------
# 9. 首次启动 & 重启 runner 让组权限生效
# ---------------------------------------------------------------------------
if [ -f "$APP_DIR/app.jar" ]; then
  info "检测到已有 app.jar，重启服务"
  systemctl restart "$SERVICE" || warn "服务启动失败，请查看 journalctl -u $SERVICE -n 100"
else
  warn "还没有 $APP_DIR/app.jar：第一次由 GitHub Actions 流水线部署后服务才会真正启动"
fi

if [ -n "$RUNNER_UNIT" ] && [ "$SKIP_RUNNER_RESTART" -eq 0 ] && [ -z "${GITHUB_ACTIONS:-}" ]; then
  info "重启 runner 服务以应用新的组成员权限"
  systemctl restart "$RUNNER_UNIT" && ok "runner 已重启" || warn "runner 重启失败，请手动检查"
fi

# ---------------------------------------------------------------------------
# 10. 完成提示
# ---------------------------------------------------------------------------
cat <<EOF

================================================================================
✅ 服务器初始化完成
--------------------------------------------------------------------------------
应用目录 : $APP_DIR
静态目录 : $WEB_ROOT/blog/ 、 $WEB_ROOT/admin/
配置文件 : $ENV_FILE （数据库密码、JWT/AES 密钥都在这里，勿外传）
systemd  : $SERVICE.service（开机自启，日志 $APP_DIR/logs/application.log）
Nginx    : /etc/nginx/sites-available/sipanblog（80 端口，/blog/ /admin/ /api/ /files/）
访问地址 : http://${SERVER_IP:-<服务器IP>}/blog/
管理后台 : http://${SERVER_IP:-<服务器IP>}/admin/
--------------------------------------------------------------------------------
下一步：
  1. 在 GitHub 仓库 → Actions 里手动运行一次 "CI/CD 流水线"（deploy=true）
  2. 成功后浏览器打开上面的地址验证
  3. 完整操作手册见 docs/CI_CD_LOCAL_VM.md
--------------------------------------------------------------------------------
可选：配置局域网域名 + HTTPS（dnsmasq + 本地自签证书）
    sudo bash deploy/setup-https.sh --domain sipan.local
  之后 Windows 浏览器可用 https://sipan.local/blog/ 访问，
  详细步骤（含 Windows 证书信任/NRPT 配置）见 docs/LOCAL_DOMAIN_HTTPS.md
================================================================================
EOF
