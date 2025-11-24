#!/bin/bash
# 苍穹外卖项目管理脚本

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 显示菜单
show_menu() {
    clear
    echo -e "${BLUE}=========================================${NC}"
    echo -e "${BLUE}     苍穹外卖项目管理工具 v1.0${NC}"
    echo -e "${BLUE}=========================================${NC}"
    echo "1. 查看服务状态"
    echo "2. 启动所有服务"
    echo "3. 停止所有服务"
    echo "4. 重启所有服务"
    echo "5. 查看服务日志"
    echo "6. 备份数据库"
    echo "7. 恢复数据库"
    echo "8. 清理缓存"
    echo "9. 更新部署"
    echo "10. 健康检查"
    echo "11. 查看系统资源"
    echo "12. 查看容器资源"
    echo "13. 进入容器Shell"
    echo "14. 导出容器日志"
    echo "0. 退出"
    echo -e "${BLUE}=========================================${NC}"
}

# 查看服务状态
check_status() {
    echo -e "${GREEN}服务状态：${NC}"
    docker-compose ps
    echo ""
    read -p "按任意键继续..." -n 1
}

# 启动所有服务
start_services() {
    echo -e "${YELLOW}正在启动服务...${NC}"
    docker-compose up -d
    echo -e "${GREEN}服务启动完成！${NC}"
    sleep 2
}

# 停止所有服务
stop_services() {
    echo -e "${YELLOW}正在停止服务...${NC}"
    docker-compose down
    echo -e "${GREEN}服务已停止！${NC}"
    sleep 2
}

# 重启所有服务
restart_services() {
    echo -e "${YELLOW}正在重启服务...${NC}"
    docker-compose restart
    echo -e "${GREEN}服务重启完成！${NC}"
    sleep 2
}

# 查看日志
view_logs() {
    echo "选择要查看日志的服务："
    echo "1. sky-server (后端服务)"
    echo "2. sky-mysql (数据库)"
    echo "3. sky-redis (缓存)"
    echo "4. sky-nginx (Web服务器)"
    echo "5. 所有服务"
    read -p "请选择 (1-5): " choice
    
    case $choice in
        1) docker-compose logs -f --tail=100 sky-server ;;
        2) docker-compose logs -f --tail=100 sky-mysql ;;
        3) docker-compose logs -f --tail=100 sky-redis ;;
        4) docker-compose logs -f --tail=100 sky-nginx ;;
        5) docker-compose logs -f --tail=100 ;;
        *) echo -e "${RED}无效选择${NC}" ;;
    esac
}

# 备份数据库
backup_database() {
    BACKUP_DIR="./backups"
    mkdir -p $BACKUP_DIR
    
    TIMESTAMP=$(date +%Y%m%d_%H%M%S)
    BACKUP_FILE="$BACKUP_DIR/sky_take_out_$TIMESTAMP.sql"
    
    echo -e "${YELLOW}正在备份数据库...${NC}"
    docker exec sky-mysql mysqldump -uroot -p'@JJ193495.x' sky_take_out > $BACKUP_FILE
    
    if [ $? -eq 0 ]; then
        gzip $BACKUP_FILE
        echo -e "${GREEN}数据库备份成功：${BACKUP_FILE}.gz${NC}"
        
        # 显示备份文件列表
        echo -e "\n${BLUE}现有备份文件：${NC}"
        ls -lh $BACKUP_DIR/*.sql.gz 2>/dev/null
    else
        echo -e "${RED}数据库备份失败！${NC}"
    fi
    
    echo ""
    read -p "按任意键继续..." -n 1
}

# 恢复数据库
restore_database() {
    BACKUP_DIR="./backups"
    
    echo -e "${BLUE}可用的备份文件：${NC}"
    ls -1 $BACKUP_DIR/*.sql.gz 2>/dev/null
    
    echo ""
    read -p "请输入要恢复的备份文件名（包含.sql.gz后缀）: " backup_file
    
    if [ -f "$BACKUP_DIR/$backup_file" ]; then
        echo -e "${YELLOW}正在恢复数据库...${NC}"
        gunzip -c "$BACKUP_DIR/$backup_file" | docker exec -i sky-mysql mysql -uroot -p'@JJ193495.x' sky_take_out
        
        if [ $? -eq 0 ]; then
            echo -e "${GREEN}数据库恢复成功！${NC}"
        else
            echo -e "${RED}数据库恢复失败！${NC}"
        fi
    else
        echo -e "${RED}备份文件不存在！${NC}"
    fi
    
    echo ""
    read -p "按任意键继续..." -n 1
}

# 清理缓存
clear_cache() {
    echo -e "${YELLOW}正在清理Redis缓存...${NC}"
    docker exec sky-redis redis-cli -a '@JJ193495.x' FLUSHALL
    echo -e "${GREEN}缓存清理完成！${NC}"
    
    echo ""
    read -p "按任意键继续..." -n 1
}

# 更新部署
update_deployment() {
    echo -e "${YELLOW}开始更新部署...${NC}"
    
    # 拉取最新代码（如果使用Git）
    if [ -d ".git" ]; then
        echo "拉取最新代码..."
        git pull
    fi
    
    # 重新构建
    read -p "是否需要重新打包后端？(y/n): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        mvn clean package -DskipTests
    fi
    
    # 重新构建镜像
    echo -e "${YELLOW}重新构建Docker镜像...${NC}"
    docker build -t sky-server:latest .
    
    # 重启服务
    echo -e "${YELLOW}重启服务...${NC}"
    docker-compose down
    docker-compose up -d
    
    echo -e "${GREEN}更新完成！${NC}"
    sleep 3
}

# 健康检查
health_check() {
    echo -e "${BLUE}执行健康检查...${NC}"
    echo ""
    
    # 检查后端服务
    echo -n "后端服务: "
    if curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
        echo -e "${GREEN}正常${NC}"
    else
        echo -e "${RED}异常${NC}"
    fi
    
    # 检查MySQL
    echo -n "MySQL数据库: "
    if docker exec sky-mysql mysql -uroot -p'@JJ193495.x' -e "SELECT 1" > /dev/null 2>&1; then
        echo -e "${GREEN}正常${NC}"
    else
        echo -e "${RED}异常${NC}"
    fi
    
    # 检查Redis
    echo -n "Redis缓存: "
    if docker exec sky-redis redis-cli -a '@JJ193495.x' ping > /dev/null 2>&1; then
        echo -e "${GREEN}正常${NC}"
    else
        echo -e "${RED}异常${NC}"
    fi
    
    # 检查Nginx
    echo -n "Nginx服务: "
    if docker exec sky-nginx nginx -t > /dev/null 2>&1; then
        echo -e "${GREEN}正常${NC}"
    else
        echo -e "${RED}异常${NC}"
    fi
    
    echo ""
    read -p "按任意键继续..." -n 1
}

# 查看系统资源
view_system_resources() {
    echo -e "${BLUE}系统资源使用情况：${NC}"
    echo ""
    
    echo -e "${GREEN}CPU使用率：${NC}"
    top -bn1 | head -5
    
    echo ""
    echo -e "${GREEN}内存使用：${NC}"
    free -h
    
    echo ""
    echo -e "${GREEN}磁盘使用：${NC}"
    df -h
    
    echo ""
    echo -e "${GREEN}网络连接：${NC}"
    netstat -tlnp | grep -E '(80|443|8080|3306|6379)'
    
    echo ""
    read -p "按任意键继续..." -n 1
}

# 查看容器资源
view_container_resources() {
    echo -e "${BLUE}容器资源使用情况：${NC}"
    docker stats --no-stream
    echo ""
    read -p "按任意键继续..." -n 1
}

# 进入容器Shell
enter_container() {
    echo "选择要进入的容器："
    echo "1. sky-server (后端服务)"
    echo "2. sky-mysql (数据库)"
    echo "3. sky-redis (缓存)"
    echo "4. sky-nginx (Web服务器)"
    read -p "请选择 (1-4): " choice
    
    case $choice in
        1) docker exec -it sky-server /bin/bash ;;
        2) docker exec -it sky-mysql /bin/bash ;;
        3) docker exec -it sky-redis /bin/sh ;;
        4) docker exec -it sky-nginx /bin/sh ;;
        *) echo -e "${RED}无效选择${NC}" ;;
    esac
}

# 导出容器日志
export_logs() {
    LOG_DIR="./exported_logs"
    mkdir -p $LOG_DIR
    TIMESTAMP=$(date +%Y%m%d_%H%M%S)
    
    echo -e "${YELLOW}正在导出日志...${NC}"
    
    docker-compose logs --no-color sky-server > "$LOG_DIR/sky-server_$TIMESTAMP.log"
    docker-compose logs --no-color sky-mysql > "$LOG_DIR/sky-mysql_$TIMESTAMP.log"
    docker-compose logs --no-color sky-redis > "$LOG_DIR/sky-redis_$TIMESTAMP.log"
    docker-compose logs --no-color sky-nginx > "$LOG_DIR/sky-nginx_$TIMESTAMP.log"
    
    echo -e "${GREEN}日志已导出到 $LOG_DIR 目录${NC}"
    ls -lh $LOG_DIR/*_$TIMESTAMP.log
    
    echo ""
    read -p "按任意键继续..." -n 1
}

# 主循环
while true; do
    show_menu
    read -p "请选择操作 (0-14): " choice
    
    case $choice in
        1) check_status ;;
        2) start_services ;;
        3) stop_services ;;
        4) restart_services ;;
        5) view_logs ;;
        6) backup_database ;;
        7) restore_database ;;
        8) clear_cache ;;
        9) update_deployment ;;
        10) health_check ;;
        11) view_system_resources ;;
        12) view_container_resources ;;
        13) enter_container ;;
        14) export_logs ;;
        0) 
            echo -e "${GREEN}感谢使用，再见！${NC}"
            exit 0 
            ;;
        *)
            echo -e "${RED}无效的选择，请重试${NC}"
            sleep 2
            ;;
    esac
done
