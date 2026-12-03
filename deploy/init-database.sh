#!/usr/bin/env bash
# ============================================================================
# 思泮博客系统 - MySQL 初始化脚本
# ----------------------------------------------------------------------------
# 作用：
#   1. 创建数据库（utf8mb4）
#   2. 创建/更新应用专用账号并授权（不使用 root 跑应用）
#   3. 导入 src/main/resources/db/init.sql（建表 + 初始数据）
#
# 前提：Ubuntu 上 MySQL 8 已安装并运行，且当前用户能免密登录 MySQL root
#       （Ubuntu 默认使用 auth_socket：sudo mysql 即可；若 root 设置了密码，
#        请通过环境变量 MYSQL_ROOT_PASSWORD 传入）
#
# 用法：
#   sudo bash deploy/init-database.sh \
#        --user sipan --password 'YourDbPass123' --database sipanblogsystem
#
# 可用环境变量：MYSQL_ROOT_PASSWORD（可选）
# ============================================================================
set -euo pipefail

DB_NAME="sipanblogsystem"
DB_USER="sipan"
DB_PASSWORD=""
SQL_FILE=""

die()  { printf '\033[1;31m✘ %s\033[0m\n' "$*" >&2; exit 1; }
ok()   { printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
info() { printf '\033[1;34m▶ %s\033[0m\n' "$*"; }

usage() {
  sed -n '2,20p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
  exit 0
}

while [ $# -gt 0 ]; do
  case "$1" in
    --user|-u)     DB_USER="${2:-}"; shift 2 ;;
    --password|-p) DB_PASSWORD="${2:-}"; shift 2 ;;
    --database|-d) DB_NAME="${2:-}"; shift 2 ;;
    --sql)         SQL_FILE="${2:-}"; shift 2 ;;
    -h|--help)     usage ;;
    *) die "未知参数: $1（--help 查看用法）" ;;
  esac
done

[ "$(id -u)" -eq 0 ] || die "请用 root 运行：sudo bash deploy/init-database.sh ..."
command -v mysql >/dev/null || die "未找到 mysql 客户端，请先安装：sudo apt install -y mysql-server"
[ -n "$DB_PASSWORD" ] || die "必须通过 --password 指定应用数据库密码"

# 防止 SQL 注入式拼错（库名/用户名只允许字母数字下划线）
[[ "$DB_NAME" =~ ^[A-Za-z0-9_]+$ ]] || die "库名只能包含字母/数字/下划线"
[[ "$DB_USER" =~ ^[A-Za-z0-9_]+$ ]] || die "用户名只能包含字母/数字/下划线"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_DIR="$(dirname "$SCRIPT_DIR")"
if [ -z "$SQL_FILE" ]; then
  SQL_FILE="$REPO_DIR/src/main/resources/db/init.sql"
fi
[ -f "$SQL_FILE" ] || die "找不到建表脚本: $SQL_FILE"

# ---------- root 登录方式 ----------
mysql_root() {
  if [ -n "${MYSQL_ROOT_PASSWORD:-}" ]; then
    mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" "$@"
  else
    mysql "$@"   # Ubuntu 默认 auth_socket：root 系统用户免密
  fi
}

# SQL 字符串里的单引号转义（'' 形式）
PWD_SQL="${DB_PASSWORD//\'/\'\'}"

info "创建数据库 $DB_NAME、应用账号 $DB_USER 并授权……"
# 说明：同时创建 localhost 和 127.0.0.1 两个 host 的账号。
# MySQL 在开启/关闭 skip-name-resolve 时，对 127.0.0.1 的匹配规则不同（localhost 或字面 IP），
# 两个都授权可以保证后端用 jdbc:mysql://127.0.0.1:3306 连接时一定能匹配上。
mysql_root <<SQL
CREATE DATABASE IF NOT EXISTS \`$DB_NAME\`
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '$DB_USER'@'localhost' IDENTIFIED BY '$PWD_SQL';
ALTER USER '$DB_USER'@'localhost' IDENTIFIED BY '$PWD_SQL';
GRANT ALL PRIVILEGES ON \`$DB_NAME\`.* TO '$DB_USER'@'localhost';
CREATE USER IF NOT EXISTS '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$PWD_SQL';
ALTER USER '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$PWD_SQL';
GRANT ALL PRIVILEGES ON \`$DB_NAME\`.* TO '$DB_USER'@'127.0.0.1';
FLUSH PRIVILEGES;
SQL
ok "数据库与账号就绪"

info "导入初始数据：$SQL_FILE"
mysql_root "$DB_NAME" < "$SQL_FILE"
ok "init.sql 导入完成"

TABLES=$(mysql_root -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DB_NAME';")
info "当前库内表数量：$TABLES"

info "用应用账号测试连接……"
if mysql -h127.0.0.1 -P3306 -u"$DB_USER" -p"$DB_PASSWORD" -N -B -e "SELECT 1" "$DB_NAME" >/dev/null 2>&1; then
  ok "应用账号可以正常连接 MySQL"
else
  die "应用账号连接失败，请检查 $DB_USER 的密码/权限"
fi

echo
ok "数据库初始化完成（管理员账号 admin / Admin@123456，首次登录后请立即修改）"
