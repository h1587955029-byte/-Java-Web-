const WebSocket = require('ws');
const config = require('./config');
const bcrypt = require('bcrypt');
const User = require('./models/user');

// 创建 WebSocket 服务器，使用配置的端口和主机
const wss = new WebSocket.Server({ 
    port: config.server.port,
    host: config.server.host
});

// 监听新的WebSocket连接
wss.on('connection', function connection(ws) {
    console.log('新的客户端已连接');

    // 设置心跳检测,每30秒ping一次客户端
    const heartbeat = setInterval(() => {
        if (ws.readyState === WebSocket.OPEN) {
            ws.ping();
        }
    }, config.websocket.heartbeatInterval);

    // 监听客户端发来的消息
    ws.on('message', function incoming(message) {
        console.log('收到消息：', message.toString());
        // 回复客户端消息已收到
        ws.send(`服务器收到消息：${message}`);
    });

    // 监听连接关闭事件
    ws.on('close', function close() {
        console.log('客户端断开连接');
        // 清除心跳检测定时器
        clearInterval(heartbeat);
    });

    // 监听错误事件
    ws.on('error', function error(err) {
        console.error('WebSocket 错误：', err);
    });

    // 发送欢迎消息给新连接的客户端
    ws.send('欢迎连接到 WebSocket 服务器！');
});

// 监听服务器级别的错误
wss.on('error', function error(error) {
    console.error('服务器错误：', error);
});

// 输出服务器启动信息
console.log(`WebSocket 服务器正在运行，地址：ws://${config.server.host}:${config.server.port}`);

app.post('/login', async (req, res) => {
    const { username, password } = req.body;
    
    try {
        // 验证用户名和密码
        const user = await User.findOne({ username });
        
        if (!user) {
            return res.status(401).json({ error: '用户名不存在' });
        }
        
        const isValidPassword = await bcrypt.compare(password, user.password);
        
        if (!isValidPassword) {
            return res.status(401).json({ error: '密码错误' });
        }
        
        // 登录成功
        res.json({ success: true });
    } catch (error) {
        res.status(500).json({ error: '服务器错误，请稍后重试' });
    }
}); 