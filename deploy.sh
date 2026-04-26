#!/bin/bash

# ====================思泮博客系统 - 云服务器部署脚本====================
# 使用前请确保：
# 1. 已安装 OpenJDK 17
# 2. 已安装 MySQL 并导入数据库
# 3. 已修改 application-prod.properties 中的配置

APP_NAME="sipanBlogSystem"
APP_VERSION="1.2.4"
JAR_FILE="${APP_NAME}-${APP_VERSION}.jar"
PID_FILE="${APP_NAME}.pid"
LOG_FILE="application.log"

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 检查 Java 环境
check_java() {
    if ! command -v java &> /dev/null; then
        echo -e "${RED}错误: 未找到 Java，请先安装 OpenJDK 17${NC}"
        exit 1
    fi
    
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
    if [ "$JAVA_VERSION" != "17" ]; then
        echo -e "${YELLOW}警告: 当前 Java 版本为 $JAVA_VERSION，建议使用 OpenJDK 17${NC}"
    else
        echo -e "${GREEN}Java 版本检查通过: OpenJDK 17${NC}"
    fi
}

# 检查 JAR 文件
check_jar() {
    if [ ! -f "$JAR_FILE" ]; then
        echo -e "${RED}错误: 找不到 $JAR_FILE${NC}"
        echo "请将打包好的 jar 文件上传到当前目录"
        exit 1
    fi
    echo -e "${GREEN}JAR 文件检查通过: $JAR_FILE${NC}"
}

# 创建必要的目录
create_dirs() {
    mkdir -p /opt/sipanblogapp/upload-files/avatar
    mkdir -p /opt/sipanblogapp/upload-files/postPhoto
    mkdir -p /opt/sipanblogapp/upload-files/postFile
    mkdir -p /opt/sipanblogapp/logs
    echo -e "${GREEN}目录创建完成${NC}"
}

# 启动应用
start() {
    check_java
    check_jar
    create_dirs
    
    if [ -f "$PID_FILE" ]; then
        PID=$(cat "$PID_FILE")
        if ps -p $PID > /dev/null; then
            echo -e "${YELLOW}应用已在运行中 (PID: $PID)${NC}"
            return
        else
            rm -f "$PID_FILE"
        fi
    fi
    
    echo -e "${GREEN}正在启动 ${APP_NAME}...${NC}"
    
    nohup java -Xms256m -Xmx512m \
        -Dspring.profiles.active=prod \
        -jar "$JAR_FILE" \
        > "$LOG_FILE" 2>&1 &
    
    echo $! > "$PID_FILE"
    echo -e "${GREEN}应用已启动 (PID: $!)${NC}"
    echo "日志文件: $LOG_FILE"
    echo "查看日志: tail -f $LOG_FILE"
}

# 停止应用
stop() {
    if [ ! -f "$PID_FILE" ]; then
        echo -e "${YELLOW}未找到 PID 文件，尝试通过进程名停止...${NC}"
        pkill -f "$JAR_FILE"
        return
    fi
    
    PID=$(cat "$PID_FILE")
    if ps -p $PID > /dev/null; then
        echo -e "${GREEN}正在停止应用 (PID: $PID)...${NC}"
        kill $PID
        
        # 等待进程结束
        for i in {1..10}; do
            if ! ps -p $PID > /dev/null; then
                break
            fi
            sleep 1
        done
        
        # 如果还在运行，强制杀死
        if ps -p $PID > /dev/null; then
            echo -e "${YELLOW}强制停止应用...${NC}"
            kill -9 $PID
        fi
        
        echo -e "${GREEN}应用已停止${NC}"
    else
        echo -e "${YELLOW}应用未在运行${NC}"
    fi
    
    rm -f "$PID_FILE"
}

# 重启应用
restart() {
    echo -e "${GREEN}正在重启应用...${NC}"
    stop
    sleep 2
    start
}

# 查看状态
status() {
    if [ -f "$PID_FILE" ]; then
        PID=$(cat "$PID_FILE")
        if ps -p $PID > /dev/null; then
            echo -e "${GREEN}应用正在运行 (PID: $PID)${NC}"
            echo "内存使用:"
            ps -p $PID -o pid,vsz,rss,comm
        else
            echo -e "${YELLOW}应用未运行（PID 文件存在但进程不存在）${NC}"
            rm -f "$PID_FILE"
        fi
    else
        echo -e "${YELLOW}应用未运行${NC}"
    fi
}

# 查看日志
logs() {
    if [ ! -f "$LOG_FILE" ]; then
        echo -e "${YELLOW}日志文件不存在${NC}"
        return
    fi
    
    tail -n ${1:-100} "$LOG_FILE"
}

# 实时查看日志
follow_logs() {
    if [ ! -f "$LOG_FILE" ]; then
        echo -e "${YELLOW}日志文件不存在${NC}"
        return
    fi
    
    tail -f "$LOG_FILE"
}

# 显示使用说明
usage() {
    echo "用法: $0 {start|stop|restart|status|logs|follow}"
    echo ""
    echo "命令说明:"
    echo "  start   - 启动应用"
    echo "  stop    - 停止应用"
    echo "  restart - 重启应用"
    echo "  status  - 查看应用状态"
    echo "  logs    - 查看最近日志（默认100行，可指定行数如: logs 200）"
    echo "  follow  - 实时查看日志"
    echo ""
    echo "示例:"
    echo "  $0 start          # 启动应用"
    echo "  $0 restart        # 重启应用"
    echo "  $0 logs 50        # 查看最近50行日志"
    echo "  $0 follow         # 实时查看日志"
}

# 主逻辑
case "$1" in
    start)
        start
        ;;
    stop)
        stop
        ;;
    restart)
        restart
        ;;
    status)
        status
        ;;
    logs)
        logs "$2"
        ;;
    follow)
        follow_logs
        ;;
    *)
        usage
        exit 1
        ;;
esac

exit 0
