#!/bin/bash

# ========================================
# Docker Compose Kafka 快速部署脚本
# 仅部署 Kafka、ZooKeeper 和 Kafka UI
# ========================================

set -e  # 遇到错误立即退出

echo "========================================="
echo "  Docker Compose Kafka 部署脚本"
echo "========================================="
echo ""

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 检查是否以 root 权限运行
if [ "$EUID" -ne 0 ]; then 
    echo -e "${RED}请使用 sudo 运行此脚本${NC}"
    exit 1
fi

# Step 1: 检查 Docker 和 Docker Compose
echo -e "${YELLOW}[1/7] 检查 Docker 环境...${NC}"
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

# Step 2: 检查端口占用
echo -e "${YELLOW}[2/7] 检查端口占用情况...${NC}"
CONFLICT_PORTS=()

for port in 2181 9092 9093; do
    if netstat -tlnp 2>/dev/null | grep -q ":${port} "; then
        CONFLICT_PORTS+=($port)
        echo -e "${RED}⚠ 端口 ${port} 已被占用${NC}"
        PID=$(netstat -tlnp | grep ":${port} " | awk '{print $7}' | cut -d'/' -f1)
        PROCESS=$(ps -p $PID -o comm= 2>/dev/null || echo "未知")
        echo -e "${YELLOW}  进程: ${PROCESS} (PID: ${PID})${NC}"
    fi
done

if [ ${#CONFLICT_PORTS[@]} -gt 0 ]; then
    echo ""
    echo -e "${YELLOW}发现端口冲突！请选择处理方式：${NC}"
    echo "1) 停止本地服务（推荐）"
    echo "2) 修改 Docker 端口映射"
    echo "3) 退出脚本"
    read -p "请输入选项 (1/2/3): " choice
    
    case $choice in
        1)
            echo -e "${YELLOW}正在停止冲突的服务...${NC}"
            for port in "${CONFLICT_PORTS[@]}"; do
                PID=$(netstat -tlnp | grep ":${port} " | awk '{print $7}' | cut -d'/' -f1)
                if [ -n "$PID" ]; then
                    kill -9 $PID 2>/dev/null || true
                    echo -e "${GREEN}✓ 已停止占用端口 ${port} 的进程 (PID: ${PID})${NC}"
                fi
            done
            ;;
        2)
            echo -e "${YELLOW}请手动修改 docker-compose.yml 中的端口映射${NC}"
            exit 0
            ;;
        3)
            echo "退出脚本"
            exit 0
            ;;
        *)
            echo -e "${RED}无效选项${NC}"
            exit 1
            ;;
    esac
else
    echo -e "${GREEN}✓ 所有端口均未被占用${NC}"
fi
echo ""

# Step 3: 创建数据目录
echo -e "${YELLOW}[3/7] 创建数据目录...${NC}"
mkdir -p data/zookeeper/data
mkdir -p data/zookeeper/log
mkdir -p data/kafka/data
chmod -R 777 data/
echo -e "${GREEN}✓ 数据目录创建完成${NC}"
echo ""

# Step 4: 检查 docker-compose.yml 文件
echo -e "${YELLOW}[4/7] 检查配置文件...${NC}"
if [ ! -f "docker-compose.yml" ]; then
    echo -e "${RED}✗ 未找到 docker-compose.yml 文件${NC}"
    exit 1
fi
echo -e "${GREEN}✓ 配置文件存在${NC}"
echo ""

# Step 5: 拉取最新镜像
echo -e "${YELLOW}[5/7] 拉取 Docker 镜像（这可能需要几分钟）...${NC}"
docker-compose pull
echo -e "${GREEN}✓ 镜像拉取完成${NC}"
echo ""

# Step 6: 启动服务
echo -e "${YELLOW}[6/7] 启动 Docker 容器...${NC}"
docker-compose up -d
echo -e "${GREEN}✓ 容器启动完成${NC}"
echo ""

# Step 7: 等待服务就绪并验证
echo -e "${YELLOW}[7/7] 等待服务就绪...${NC}"
MAX_WAIT=60
WAIT_COUNT=0

echo "等待 ZooKeeper 启动..."
while [ $WAIT_COUNT -lt $MAX_WAIT ]; do
    if docker exec xueyu-zookeeper bash -c "echo ruok | nc localhost 2181 2>/dev/null" | grep -q "imok"; then
        echo -e "${GREEN}✓ ZooKeeper 已就绪${NC}"
        break
    fi
    sleep 2
    WAIT_COUNT=$((WAIT_COUNT + 2))
    echo -n "."
done

if [ $WAIT_COUNT -ge $MAX_WAIT ]; then
    echo -e "${RED}✗ ZooKeeper 启动超时${NC}"
    docker-compose logs zookeeper
    exit 1
fi

WAIT_COUNT=0
echo "等待 Kafka 启动..."
while [ $WAIT_COUNT -lt $MAX_WAIT ]; do
    if docker exec xueyu-kafka kafka-topics --bootstrap-server localhost:9093 --list &>/dev/null; then
        echo -e "${GREEN}✓ Kafka 已就绪${NC}"
        break
    fi
    sleep 3
    WAIT_COUNT=$((WAIT_COUNT + 3))
    echo -n "."
done

if [ $WAIT_COUNT -ge $MAX_WAIT ]; then
    echo -e "${RED}✗ Kafka 启动超时${NC}"
    docker-compose logs kafka
    exit 1
fi

echo ""
echo "========================================="
echo -e "${GREEN}  ✓ 部署成功！${NC}"
echo "========================================="
echo ""
echo "服务信息："
echo "  - ZooKeeper: localhost:2181"
echo "  - Kafka Broker: localhost:9092 (外部访问)"
echo "  - Kafka Internal: localhost:9093 (内部通信)"
echo "  - Kafka UI: http://localhost:8081"
echo ""
echo "常用命令："
echo "  查看日志:     docker-compose logs -f"
echo "  查看状态:     docker-compose ps"
echo "  停止服务:     docker-compose down"
echo "  重启服务:     docker-compose restart"
echo ""
echo "创建 Topic 示例："
echo "  docker exec -it xueyu-kafka kafka-topics \\"
echo "    --create \\"
echo "    --bootstrap-server localhost:9093 \\"
echo "    --replication-factor 1 \\"
echo "    --partitions 3 \\"
echo "    --topic your-topic-name"
echo ""
echo "本地应用配置（连接服务器 Kafka）："
echo "  spring.kafka.bootstrap-servers: 你的服务器IP:9092"
echo ""
echo "注意：后端服务和 ML 服务请在本地运行，使用上述配置连接服务器 Kafka"
