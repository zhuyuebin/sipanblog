#!/usr/bin/env bash
# ============================================================================
# 思泮博客系统 - 服务器端部署脚本（由 GitHub Actions 的 self-hosted runner 调用）
# ----------------------------------------------------------------------------
# 用法（在 runner 的仓库工作目录下执行，参数均来自 CI 下载的构建产物）：
#   bash deploy/remote-deploy.sh <jar 文件> <前台 dist 目录> <后台 dist 目录>
#
# 流程：备份旧版本 → 停服务 → 替换 JAR → 替换前端静态文件 → 启动服务
#       → 健康检查（后端 /health + 数据库相关接口）→ 失败自动回滚
#
# 约定（由 deploy/setup-server.sh 一次性创建）：
#   /opt/sipanblogapp/app.jar           当前运行的后端 JAR（固定文件名，与版本号解耦）
#   /opt/sipanblogapp/releases/<时间戳> 最近 3 个历史版本，用于回滚/审计
#   /opt/sipanblogapp/logs/             应用日志
#   /var/www/sipanblog/blog/            前台构建产物（Nginx /blog/）
#   /var/www/sipanblog/admin/           后台构建产物（Nginx /admin/）
#   systemd 服务名：sipanblog
# ============================================================================
set -euo pipefail

APP_DIR="${APP_DIR:-/opt/sipanblogapp}"
WEB_ROOT="${WEB_ROOT:-/var/www/sipanblog}"
SERVICE="${SERVICE:-sipanblog}"
HEALTH_URL="${HEALTH_URL:-http://127.0.0.1:8080/health}"
# 该接口是 permitAll 的公开列表接口，返回 200 说明后端已连上 MySQL
DB_CHECK_URL="${DB_CHECK_URL:-http://127.0.0.1:8080/api/blog/posts?pageNum=1&pageSize=1}"
KEEP_RELEASES="${KEEP_RELEASES:-3}"

JAR_SRC="${1:-}"
FE_SRC="${2:-}"
ADMIN_SRC="${3:-}"

log()  { printf '\n\033[1;34m[%s]\033[0m %s\n' "$(date '+%F %T')" "$*"; }
ok()   { printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
warn() { printf '\033[1;33m⚠ %s\033[0m\n' "$*"; }
fail() { printf '\033[1;31m✘ %s\033[0m\n' "$*"; exit 1; }

# ---------------------------------------------------------------------------
# 0. 参数与环境校验
# ---------------------------------------------------------------------------
if [ -z "$JAR_SRC" ] || [ -z "$FE_SRC" ] || [ -z "$ADMIN_SRC" ]; then
  fail "用法: bash deploy/remote-deploy.sh <jar 文件> <前台 dist 目录> <后台 dist 目录>"
fi
[ -f "$JAR_SRC" ]              || fail "找不到后端 JAR: $JAR_SRC"
[ -f "$FE_SRC/index.html" ]    || fail "前台构建产物不完整（缺 index.html）: $FE_SRC"
[ -f "$ADMIN_SRC/index.html" ] || fail "后台构建产物不完整（缺 index.html）: $ADMIN_SRC"
command -v curl >/dev/null     || fail "服务器缺少 curl，请先安装：sudo apt install -y curl"
command -v java >/dev/null     || fail "服务器缺少 Java，请先安装：sudo apt install -y openjdk-17-jdk"

TS="$(date +%Y%m%d-%H%M%S)"
REL_DIR="$APP_DIR/releases/$TS"
DEPLOY_DONE=0

mkdir -p "$APP_DIR/releases" "$APP_DIR/logs" "$APP_DIR/upload-files" "$WEB_ROOT"

# ---------------------------------------------------------------------------
# 1. 备份当前版本（用于自动回滚 / 手动回滚）
# ---------------------------------------------------------------------------
log "备份当前版本到 $REL_DIR"
mkdir -p "$REL_DIR"
[ -f "$APP_DIR/app.jar" ] && cp -a "$APP_DIR/app.jar" "$REL_DIR/app.jar" || true
[ -d "$WEB_ROOT/blog" ]   && cp -a "$WEB_ROOT/blog"  "$REL_DIR/blog"  || true
[ -d "$WEB_ROOT/admin" ]  && cp -a "$WEB_ROOT/admin" "$REL_DIR/admin" || true
ok "备份完成"

cleanup_old_releases() {
  find "$APP_DIR/releases" -mindepth 1 -maxdepth 1 -type d -print 2>/dev/null \
    | sort -r | tail -n +$((KEEP_RELEASES + 1)) | xargs -r rm -rf || true
}

rollback() {
  warn "开始回滚到部署前版本……"
  if [ -f "$REL_DIR/app.jar" ]; then
    cp -a "$REL_DIR/app.jar" "$APP_DIR/app.jar"; ok "已恢复旧 JAR"
  else
    warn "没有找到旧 JAR（可能是首次部署），后端无法回滚"
  fi
  if [ -d "$REL_DIR/blog" ]; then
    rm -rf "$WEB_ROOT/blog";  cp -a "$REL_DIR/blog"  "$WEB_ROOT/blog";  ok "已恢复前台静态文件"
  fi
  if [ -d "$REL_DIR/admin" ]; then
    rm -rf "$WEB_ROOT/admin"; cp -a "$REL_DIR/admin" "$WEB_ROOT/admin"; ok "已恢复后台静态文件"
  fi
  sudo systemctl restart "$SERVICE" >/dev/null 2>&1 || warn "回滚后服务重启失败，请手动检查"
}

# 任何未预期失败：打印日志 + 尽量回滚（健康检查失败走同一条路）
on_error() {
  local code=$?
  if [ "$code" -ne 0 ] && [ "$DEPLOY_DONE" -eq 0 ]; then
    printf '\033[1;31m✘ 部署中断（退出码 %s）\033[0m\n' "$code"
    echo "----- 最近的 application.log -----"
    tail -n 100 "$APP_DIR/logs/application.log" 2>/dev/null || true
    rollback || warn "回滚过程中又出错，请手动处理"
  fi
}
trap 'on_error' EXIT

# ---------------------------------------------------------------------------
# 2. 停服务 → 替换 → 启动
# ---------------------------------------------------------------------------
log "停止服务 $SERVICE"
sudo systemctl stop "$SERVICE" >/dev/null 2>&1 || warn "服务当前未运行，忽略"

log "更新后端 JAR → $APP_DIR/app.jar"
cp -f "$JAR_SRC" "$APP_DIR/app.jar.new"
mv -f "$APP_DIR/app.jar.new" "$APP_DIR/app.jar"

log "更新前端静态文件"
rm -rf "$WEB_ROOT/blog.new" "$WEB_ROOT/admin.new"
cp -a "$FE_SRC"    "$WEB_ROOT/blog.new"
cp -a "$ADMIN_SRC" "$WEB_ROOT/admin.new"
rm -rf "$WEB_ROOT/blog" "$WEB_ROOT/admin"
mv "$WEB_ROOT/blog.new"  "$WEB_ROOT/blog"
mv "$WEB_ROOT/admin.new" "$WEB_ROOT/admin"
chmod -R u=rwX,go=rX "$WEB_ROOT"
ok "静态文件更新完成"

log "启动服务 $SERVICE"
sudo systemctl start "$SERVICE"

# ---------------------------------------------------------------------------
# 3. 健康检查（每个地址最多等待约 90 秒）
# ---------------------------------------------------------------------------
wait_url() {
  local url="$1" name="$2" tries="${3:-45}"
  for _ in $(seq 1 "$tries"); do
    if curl -fsS --max-time 3 "$url" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  warn "$name 健康检查失败: $url"
  return 1
}

log "健康检查：$HEALTH_URL"
wait_url "$HEALTH_URL" "后端 /health" || exit 1
ok "后端进程已就绪"

log "数据库连通性检查：$DB_CHECK_URL"
wait_url "$DB_CHECK_URL" "数据库接口" 15 || exit 1
ok "MySQL 连接正常"

DEPLOY_DONE=1
trap - EXIT
cleanup_old_releases

log "部署完成 🎉"
systemctl --no-pager status "$SERVICE" | head -n 6 || true
