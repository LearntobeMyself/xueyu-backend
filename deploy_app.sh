#!/bin/bash

# ========================================
# 学屿后端 & ML 服务 Docker Compose 部署脚本
# 仅部署 xueyu-backend 和 xueyu-ml
# Kafka 由 deploy_kafka.sh 单独部署
# ========================================

set -e

echo "========================================="
echo "  学屿后端 & ML 服务部署脚本"
echo "========================================="
echo ""

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

if [ "$EUID" -ne 0 ]; then
    echo -e "${RED}请使用 sudo 运行此脚本${NC}"
    exit 1
fi

# Step 1: 检查 Docker 环境
echo -e "${YELLOW}[1/6] 检查 Docker 环境...${NC}"
if ! command -v docker &> /dev/null; then
    echo -e "${RED}Docker 未安装，请先安装 Docker${NC}"
    exit 1
fi

if ! command -v docker-compose &> /dev/null; then
    echo -e "${RED}Docker Compose 未安装，请先安装 Docker Compose${NC}"
    exit 1
fi

echo -e "${GREEN}✓ Docker 版本: $(docker --version)${NC}"
echo -e "${GREEN}✓ Docker Compose 版本: $(docker-compose --version)${NC}"
echo ""

# Step 2: 检查 Kafka 是否运行
echo -e "${YELLOW}[2/6] 检查 Kafka 运行状态...${NC}"
KAFKA_RUNNING=$(docker ps --filter "name=xueyu-kafka" --format "{{.Names}}" 2>/dev/null)

if [ -z "$KAFKA_RUNNING" ]; then
    echo -e "${RED}✗ Kafka 未运行！请先运行 deploy_kafka.sh 部署 Kafka${NC}"
    exit 1
fi

echo -e "${GREEN}✓ Kafka 正在运行${NC}"

KAFKA_HEALTHY=$(docker inspect --format='{{.State.Health.Status}}' xueyu-kafka 2>/dev/null)
if [ "$KAFKA_HEALTHY" != "healthy" ]; then
    echo -e "${YELLOW}⚠ Kafka 健康检查未通过，等待 Kafka 就绪...${NC}"
    MAX_WAIT=60
    WAIT_COUNT=0
    while [ $WAIT_COUNT -lt $MAX_WAIT ]; do
        KAFKA_HEALTHY=$(docker inspect --format='{{.State.Health.Status}}' xueyu-kafka 2>/dev/null)
        if [ "$KAFKA_HEALTHY" = "healthy" ]; then
            echo -e "${GREEN}✓ Kafka 已就绪${NC}"
            break
        fi
        sleep 3
        WAIT_COUNT=$((WAIT_COUNT + 3))
        echo -n "."
    done

    if [ $WAIT_COUNT -ge $MAX_WAIT ]; then
        echo -e "${RED}✗ Kafka 启动超时，请检查 Kafka 状态${NC}"
        exit 1
    fi
fi
echo ""

# Step 3: 检查项目文件
echo -e "${YELLOW}[3/6] 检查项目文件...${NC}"

if [ ! -f "docker-compose.yml" ]; then
    echo -e "${RED}✗ 未找到 docker-compose.yml 文件${NC}"
    exit 1
fi

if [ ! -f "xueyu_backend/Dockerfile" ]; then
    echo -e "${RED}✗ 未找到 xueyu_backend/Dockerfile${NC}"
    echo -e "${YELLOW}请将 Dockerfile 放入 xueyu_backend 目录${NC}"
    exit 1
fi

if [ ! -f "xueyu_ml/Dockerfile" ]; then
    echo -e "${RED}✗ 未找到 xueyu_ml/Dockerfile${NC}"
    echo -e "${YELLOW}请将 Dockerfile 放入 xueyu_ml 目录${NC}"
    exit 1
fi

if [ ! -f "xueyu_ml/requirements.txt" ]; then
    echo -e "${RED}✗ 未找到 xueyu_ml/requirements.txt${NC}"
    exit 1
fi

if [ ! -f "xueyu_ml/main.py" ]; then
    echo -e "${RED}✗ 未找到 xueyu_ml/main.py${NC}"
    exit 1
fi

echo -e "${GREEN}✓ 项目文件检查通过${NC}"
echo ""

# Step 4: 创建日志目录
echo -e "${YELLOW}[4/6] 创建日志目录...${NC}"
mkdir -p logs/backend
mkdir -p logs/ml
echo -e "${GREEN}✓ 日志目录创建完成${NC}"
echo ""

# Step 5: 构建并启动服务
echo -e "${YELLOW}[5/6] 构建 Docker 镜像（这可能需要几分钟）...${NC}"
docker-compose build xueyu-backend xueyu-ml
echo -e "${GREEN}✓ 镜像构建完成${NC}"
echo ""

echo -e "${YELLOW}启动服务...${NC}"
docker-compose up -d xueyu-backend xueyu-ml
echo -e "${GREEN}✓ 容器启动完成${NC}"
echo ""

# Step 6: 验证服务状态
echo -e "${YELLOW}[6/6] 验证服务状态...${NC}"
echo ""

echo "等待后端服务启动..."
MAX_WAIT=90
WAIT_COUNT=0
while [ $WAIT_COUNT -lt $MAX_WAIT ]; do
    BACKEND_HEALTH=$(docker inspect --format='{{.State.Health.Status}}' xueyu-backend 2>/dev/null)
    if [ "$BACKEND_HEALTH" = "healthy" ]; then
        echo -e "${GREEN}✓ 后端服务已就绪${NC}"
        break
    fi
    sleep 5
    WAIT_COUNT=$((WAIT_COUNT + 5))
    echo -n "."
done

if [ $WAIT_COUNT -ge $MAX_WAIT ]; then
    echo -e "${RED}✗ 后端服务启动超时${NC}"
    echo -e "${YELLOW}查看日志: docker-compose logs xueyu-backend${NC}"
fi

echo ""
echo "等待 ML 服务启动..."
MAX_WAIT=60
WAIT_COUNT=0
while [ $WAIT_COUNT -lt $MAX_WAIT ]; do
    ML_STATUS=$(docker inspect --format='{{.State.Running}}' xueyu-ml 2>/dev/null)
    if [ "$ML_STATUS" = "true" ]; then
        echo -e "${GREEN}✓ ML 服务已启动${NC}"
        break
    fi
    sleep 3
    WAIT_COUNT=$((WAIT_COUNT + 3))
    echo -n "."
done

if [ $WAIT_COUNT -ge $MAX_WAIT ]; then
    echo -e "${RED}✗ ML 服务启动超时${NC}"
    echo -e "${YELLOW}查看日志: docker-compose logs xueyu-ml${NC}"
fi

echo ""
echo "========================================="
echo -e "${GREEN}  ✓ 部署完成！${NC}"
echo "========================================="
echo ""
echo "服务信息："
echo "  - 后端 API: http://localhost:8080/api"
echo "  - Swagger 文档: http://localhost:8080/api/doc.html (仅开发环境)"
echo "  - Kafka UI: http://localhost:8081"
echo ""
echo "容器状态："
docker-compose ps xueyu-backend xueyu-ml
echo ""
echo "常用命令："
echo "  查看日志:       docker-compose logs -f xueyu-backend"
echo "                  docker-compose logs -f xueyu-ml"
echo "  查看状态:       docker-compose ps"
echo "  重启后端:       docker-compose restart xueyu-backend"
echo "  重启 ML:        docker-compose restart xueyu-ml"
echo "  停止服务:       docker-compose stop xueyu-backend xueyu-ml"
echo "  启动服务:       docker-compose start xueyu-backend xueyu-ml"
echo ""
echo "健康检查："
echo "  后端: http://localhost:8080/api/actuator/health"
echo ""
