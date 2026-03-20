class ChatApp {
    constructor() {
        this.ws = null;
        this.currentUser = null;
        this.currentFriend = null;
        this.init();
    }

    init() {
        // 初始化事件监听
        this.bindEvents();
        // 检查登录状态
        this.checkLoginStatus();
    }

    connectWebSocket() {
        const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const wsUrl = `${wsProtocol}//${window.location.host}/chat`;
        
        this.ws = new WebSocket(wsUrl);
        
        this.ws.onopen = () => {
            console.log('WebSocket连接已建立');
        };
        
        this.ws.onmessage = (event) => {
            const message = JSON.parse(event.data);
            this.handleMessage(message);
        };
        
        this.ws.onclose = () => {
            console.log('WebSocket连接已关闭');
            // 可以在这里添加重连逻辑
            setTimeout(() => this.connectWebSocket(), 3000);
        };
        
        this.ws.onerror = (error) => {
            console.error('WebSocket错误:', error);
        };
    }

    handleMessage(message) {
        // 处理接收到的消息
        const chatContent = document.querySelector('.chat-content');
        const messageDiv = document.createElement('div');
        messageDiv.className = `message ${message.fromUserId === this.currentUser.id ? 'sent' : 'received'}`;
        messageDiv.textContent = message.content;
        chatContent.appendChild(messageDiv);
        chatContent.scrollTop = chatContent.scrollHeight;
    }

    bindEvents() {
        // 绑定登录表单提交事件
        const loginForm = document.getElementById('loginForm');
        if (loginForm) {
            loginForm.addEventListener('submit', (e) => this.handleLogin(e));
        }

        // 绑定发送消息事件
        const sendButton = document.querySelector('.send-button');
        if (sendButton) {
            sendButton.addEventListener('click', () => this.sendMessage());
        }

        // 绑定好友列表点击事件
        const friendsList = document.querySelector('.friends-list');
        if (friendsList) {
            friendsList.addEventListener('click', (e) => this.handleFriendSelect(e));
        }
    }

    async checkLoginStatus() {
        try {
            const response = await fetch('/api/auth/check');
            if (response.ok) {
                const user = await response.json();
                this.onLoginSuccess(user);
            }
        } catch (error) {
            console.error('检查登录状态失败:', error);
        }
    }

    async handleLogin(e) {
        e.preventDefault();
        const username = document.getElementById('username').value;
        const password = document.getElementById('password').value;

        try {
            const response = await fetch('/api/auth/login', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ username, password })
            });

            if (response.ok) {
                const user = await response.json();
                this.onLoginSuccess(user);
            } else {
                alert('登录失败，请检查用户名和密码');
            }
        } catch (error) {
            console.error('登录失败:', error);
            alert('登录失败，请稍后重试');
        }
    }

    onLoginSuccess(user) {
        this.currentUser = user;
        this.connectWebSocket();
        this.loadFriendsList();
        // 切换显示聊天界面
        document.querySelector('.login-container').style.display = 'none';
        document.querySelector('.chat-container').style.display = 'flex';
    }

    async loadFriendsList() {
        try {
            const response = await fetch('/api/users/friends');
            if (response.ok) {
                const friends = await response.json();
                this.updateFriendsList(friends);
            }
        } catch (error) {
            console.error('加载好友列表失败:', error);
        }
    }

    updateFriendsList(friends) {
        const friendsList = document.querySelector('.friends-list');
        friendsList.innerHTML = '';
        
        if (friends.length === 0) {
            const noFriends = document.createElement('div');
            noFriends.className = 'no-friends';
            noFriends.textContent = '暂无好友';
            friendsList.appendChild(noFriends);
            return;
        }

        friends.forEach(friend => {
            const friendDiv = document.createElement('div');
            friendDiv.className = 'friend-item';
            friendDiv.dataset.userId = friend.id;
            friendDiv.textContent = friend.nickname || friend.username;
            friendsList.appendChild(friendDiv);
        });
    }

    handleFriendSelect(e) {
        const friendItem = e.target.closest('.friend-item');
        if (!friendItem) return;

        // 移除其他好友的选中状态
        document.querySelectorAll('.friend-item').forEach(item => {
            item.classList.remove('selected');
        });

        // 添加选中状态
        friendItem.classList.add('selected');
        this.currentFriend = {
            id: friendItem.dataset.userId,
            name: friendItem.textContent
        };

        // 更新聊天标题
        document.querySelector('.chat-header').textContent = `正在与 ${this.currentFriend.name} 聊天`;
        // 清空聊天内容
        document.querySelector('.chat-content').innerHTML = '';
    }

    sendMessage() {
        if (!this.currentFriend) {
            alert('请先选择聊天对象');
            return;
        }

        const messageInput = document.querySelector('.message-input');
        const content = messageInput.value.trim();
        
        if (!content) return;

        const message = {
            toUserId: this.currentFriend.id,
            content: content
        };

        this.ws.send(JSON.stringify(message));
        messageInput.value = '';
    }

    async addFriend(user) {
        try {
            console.log('Adding friend:', user);
            
            const response = await fetch(`/api/users/${this.currentUser.id}/friends/${user.id}`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' }
            });

            if (!response.ok) {
                const error = await response.json();
                throw new Error(error.message || '添加好友失败');
            }

            // 重新加载好友列表
            await this.loadFriends();
            // 重新加载用户列表
            await this.loadUsers();
            
            this.closeDialog('addFriend');
            alert('添加好友成功');
            
        } catch (error) {
            console.error('添加好友失败:', error);
            alert(error.message);
        }
    }

    async loadFriends() {
        try {
            const response = await fetch(`/api/users/${this.currentUser.id}/friends`);
            if (!response.ok) {
                throw new Error('加载好友列表失败');
            }
            const data = await response.json();
            this.friends = data;
        } catch (error) {
            console.error('加载好友列表失败:', error);
        }
    }
}

// 创建并初始化应用
const chatApp = new ChatApp(); 