#!/bin/bash

# 停止现有服务
pid=$(ps -ef | grep websocket-demo | grep -v grep | awk '{print $2}')
if [ -n "$pid" ]; then
    kill -9 $pid
fi

# 等待进程结束
sleep 5

# 创建必要的目录
mkdir -p /home/webimage

# 设置目录权限
chmod 755 /home/webimage

# 启动服务
nohup java -jar websocket-demo-1.0-SNAPSHOT.jar --spring.profiles.active=prod > app.log 2>&1 &

echo "部署完成" 