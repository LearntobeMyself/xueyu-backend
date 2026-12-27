#!/bin/bash

echo "========================================="
echo "  学屿服务器 IP 一键修改工具"
echo "========================================="
echo ""

cd /opt/apps/xueyu

# 自动检测当前配置的 IP（从 docker-compose.yml 中提取）
OLD_IP=$(grep -oP 'PLAINTEXT_HOST://\K[0-9.]+' docker-compose.yml 2>/dev/null | head -1)

if [ -z "$OLD_IP" ]; then
    echo "❌ 无法自动检测当前 IP，请手动输入当前 IP："
    read OLD_IP
fi

echo "📊 检测到当前配置 IP: $OLD_IP"
echo ""

# 获取新 IP
echo "请输入新的服务器 IP 地址："
read NEW_IP

if [ -z "$NEW_IP" ]; then
    echo "❌ IP 地址不能为空！"
    exit 1
fi

if [ "$OLD_IP" = "$NEW_IP" ]; then
    echo "⚠️  新 IP 与当前 IP 相同，无需修改"
    exit 0
fi

echo ""
echo "✅ 即将修改：$OLD_IP → $NEW_IP"
echo ""

# 确认操作
read -p "是否继续？(y/n): " confirm
if [ "$confirm" != "y" ] && [ "$confirm" != "Y" ]; then
    echo "❌ 操作已取消"
    exit 0
fi

echo ""

# 1. 修改 docker-compose.yml 中所有旧 IP
echo "📝 [1/3] 修改 docker-compose.yml..."
sed -i "s/${OLD_IP//./\\.}/${NEW_IP}/g" docker-compose.yml
echo "✅ docker-compose.yml 已更新"
echo ""

# 3. 修改 ML 服务配置
echo "📝 [2/4] 修改 xueyu_ml/config.py..."
sed -i "s/${OLD_IP//./\\.}/${NEW_IP}/g" xueyu_ml/config.py
echo "✅ xueyu_ml/config.py 已更新"
echo ""

# 4. 更新 Nginx 配置（使用 IP 访问）
echo "📝 [3/4] 更新 Nginx 配置..."
if [ -f "xueyu_frontend/nginx/default.conf" ]; then
    # 如果配置文件存在，确保 server_name 设置为 _ （匹配所有）
    sed -i 's/server_name .*/server_name _;  # 匹配所有域名和IP访问/' xueyu_frontend/nginx/default.conf
    echo "✅ Nginx 配置已更新为 IP 访问模式"
else
    echo "⚠️  xueyu_frontend/nginx/default.conf 不存在，将使用默认配置"
    echo "   如需自定义，请创建该文件并设置 server_name _;"
fi
echo ""

# 5. 提示修改本地配置
echo "📝 [4/4] 需要手动修改本地后端配置："
echo "   文件：C:\\Users\\YiF\\Desktop\\xueyu\\xueyu_backend\\src\\main\\resources\\application.yml"
echo "   搜索：$OLD_IP  替换为：$NEW_IP"
echo ""

# 4. 重启服务
echo "🔄 重启所有 Docker 服务..."
docker-compose down
docker-compose up -d
echo "✅ 服务已重启"
echo ""

# 5. 验证
echo "========================================="
echo "  ✅ IP 修改完成！"
echo "========================================="
echo ""
echo "📋 已修改的配置项："
echo "  ✅ docker-compose.yml（Kafka、MySQL、Redis）"
echo "  ✅ xueyu_ml/config.py（Kafka、MySQL、Redis）"
echo "  ✅ Nginx 配置（server_name 设置为 _ ）"
echo "  ⚠️  application.yml（需手动修改）"
echo ""
echo "🌐 访问地址："
echo "  前端: http://${NEW_IP}:8088/auth/login"
echo "  后端: http://${NEW_IP}:8080/api"
echo "  Kafka UI: http://${NEW_IP}:8081"
echo ""
echo "⚠️  后续操作："
echo "  1. 修改本地 application.yml 中的 $OLD_IP → $NEW_IP"
echo "  2. 更新域名 DNS 解析 A 记录 → $NEW_IP"
echo "  3. 检查阿里云安全组是否放行新 IP"
echo ""

# 显示当前 IP
echo "🔍 验证当前服务器公网 IP："
curl -s ifconfig.me 2>/dev/null || echo "无法获取公网 IP"
echo ""
SCRIPT
