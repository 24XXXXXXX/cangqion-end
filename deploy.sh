#!/bin/bash
# 苍穹外卖项目部署脚本

set -e

echo "========================================="
echo "     苍穹外卖项目自动部署脚本"
echo "========================================="

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 打印带颜色的消息
print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

# 检查命令是否存在
command_exists() {
    command -v "$1" >/dev/null 2>&1
}

# 检查Docker是否安装
check_docker() {
    if command_exists docker; then
        print_success "Docker已安装"
        docker --version
    else
        print_error "Docker未安装，请先安装Docker"
        exit 1
    fi
}

# 检查Docker Compose是否安装
check_docker_compose() {
    if command_exists docker-compose; then
        print_success "Docker Compose已安装"
        docker-compose --version
    else
        print_error "Docker Compose未安装，请先安装Docker Compose"
        exit 1
    fi
}

# 检查Java环境
check_java() {
    if command_exists java; then
        print_success "Java已安装"
        java -version
    else
        print_error "Java未安装，请先安装Java 17"
        exit 1
    fi
}

# 检查Maven环境
check_maven() {
    if command_exists mvn; then
        print_success "Maven已安装"
        mvn -version
    else
        print_error "Maven未安装，请先安装Maven"
        exit 1
    fi
}

# 创建必要的目录
create_directories() {
    echo ""
    echo "创建必要的目录..."
    mkdir -p nginx/html/admin
    mkdir -p nginx/html/user
    mkdir -p nginx/ssl
    mkdir -p nginx/logs
    mkdir -p logs
    mkdir -p pay
    mkdir -p mysql-conf
    print_success "目录创建完成"
}

# 打包后端项目
build_backend() {
    echo ""
    echo "开始打包后端项目..."
    
    if [ -f "pom.xml" ]; then
        mvn clean package -DskipTests
        if [ $? -eq 0 ]; then
            print_success "后端项目打包成功"
        else
            print_error "后端项目打包失败"
            exit 1
        fi
    else
        print_error "未找到pom.xml文件"
        exit 1
    fi
}

# 构建Docker镜像
build_docker_image() {
    echo ""
    echo "构建Docker镜像..."
    
    docker build -t sky-server:latest .
    if [ $? -eq 0 ]; then
        print_success "Docker镜像构建成功"
    else
        print_error "Docker镜像构建失败"
        exit 1
    fi
}

# 停止旧容器
stop_old_containers() {
    echo ""
    echo "停止旧容器..."
    
    docker-compose down
    print_success "旧容器已停止"
}

# 启动服务
start_services() {
    echo ""
    echo "启动服务..."
    
    docker-compose up -d
    if [ $? -eq 0 ]; then
        print_success "服务启动成功"
    else
        print_error "服务启动失败"
        exit 1
    fi
}

# 检查服务状态
check_services_status() {
    echo ""
    echo "检查服务状态..."
    sleep 10
    
    services=("sky-mysql" "sky-redis" "sky-server" "sky-nginx")
    all_running=true
    
    for service in "${services[@]}"; do
        if docker ps --format '{{.Names}}' | grep -q "^${service}$"; then
            print_success "${service} 运行正常"
        else
            print_error "${service} 未运行"
            all_running=false
        fi
    done
    
    if [ "$all_running" = true ]; then
        echo ""
        print_success "所有服务运行正常！"
    else
        echo ""
        print_warning "部分服务未能正常启动，请检查日志"
    fi
}

# 显示服务信息
show_service_info() {
    echo ""
    echo "========================================="
    echo "            服务信息"
    echo "========================================="
    echo "后端服务地址: http://localhost:8080"
    echo "管理后台地址: http://localhost"
    echo "MySQL端口: 3306"
    echo "Redis端口: 6379"
    echo ""
    echo "查看日志命令:"
    echo "  docker-compose logs -f sky-server"
    echo "  docker-compose logs -f sky-mysql"
    echo "  docker-compose logs -f sky-redis"
    echo "  docker-compose logs -f sky-nginx"
    echo "========================================="
}

# 主函数
main() {
    echo ""
    print_warning "开始部署流程..."
    
    # 环境检查
    check_docker
    check_docker_compose
    check_java
    check_maven
    
    # 创建目录
    create_directories
    
    # 询问是否需要重新打包
    read -p "是否需要重新打包后端项目？(y/n): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        build_backend
    fi
    
    # 构建镜像
    build_docker_image
    
    # 停止旧容器
    stop_old_containers
    
    # 启动服务
    start_services
    
    # 检查服务状态
    check_services_status
    
    # 显示服务信息
    show_service_info
    
    print_success "部署完成！"
}

# 执行主函数
main
