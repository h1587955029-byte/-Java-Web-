const config = {
    server: {
        port: 8080,
        host: 'localhost'
    },
    
    // WebSocket 配置
    websocket: {
        // 心跳检测间隔（毫秒）
        heartbeatInterval: 30000,
        // 连接超时时间（毫秒）
        connectionTimeout: 10000
    }
};

module.exports = config; 