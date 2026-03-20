-- 用户表
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    avatar_url VARCHAR(255),
    status TINYINT DEFAULT 1,  -- 1:正常 0:禁用
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 用户好友关系表（多对多）
CREATE TABLE user_friends (
    user_id BIGINT NOT NULL,
    friend_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, friend_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (friend_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 群组表
CREATE TABLE chat_groups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    creator_id BIGINT NOT NULL,
    avatar_url VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 群组成员表（多对多）
CREATE TABLE chat_group_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role TINYINT NOT NULL DEFAULT 0, -- 0:普通成员 1:管理员 2:群主
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_member (group_id, user_id),
    FOREIGN KEY (group_id) REFERENCES chat_groups(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 消息表
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL DEFAULT 'CHAT', -- CHAT:私聊 GROUP_CHAT:群聊
    content_type TINYINT NOT NULL DEFAULT 0, -- 0:文本 1:图片 2:文件
    content TEXT NOT NULL,
    status TINYINT NOT NULL DEFAULT 0, -- 0:未读 1:已读
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 添加索引
CREATE INDEX idx_messages_sender ON messages(sender_id);
CREATE INDEX idx_messages_receiver ON messages(receiver_id);
CREATE INDEX idx_messages_created_at ON messages(created_at);
CREATE INDEX idx_user_friends_user ON user_friends(user_id);
CREATE INDEX idx_user_friends_friend ON user_friends(friend_id);
CREATE INDEX idx_group_members_group ON chat_group_members(group_id);
CREATE INDEX idx_group_members_user ON chat_group_members(user_id);

-- 添加测试数据（密码都是123456）
INSERT INTO users (username, password, nickname) VALUES 
('user1', '123456', '用户1'),
('user2', '123456', '用户2'),
('user3', '123456', '用户3'),
('user4', '123456', '用户4');

-- 添加好友关系（双向）
INSERT INTO user_friends (user_id, friend_id) VALUES 
(1, 2), (2, 1),  -- user1 和 user2 互为好友
(1, 3), (3, 1),  -- user1 和 user3 互为好友
(2, 3), (3, 2);  -- user2 和 user3 互为好友

-- 创建测试群组
INSERT INTO chat_groups (name, creator_id) VALUES 
('测试群1', 1),
('测试群2', 2);

-- 添加群组成员
INSERT INTO chat_group_members (group_id, user_id, role) VALUES 
(1, 1, 2),  -- user1 是群1的群主
(1, 2, 0),  -- user2 是群1的普通成员
(1, 3, 0),  -- user3 是群1的普通成员
(2, 2, 2),  -- user2 是群2的群主
(2, 3, 0),  -- user3 是群2的普通成员
(2, 4, 0);  -- user4 是群2的普通成员

-- 添加一些测试消息
INSERT INTO messages (sender_id, receiver_id, type, content_type, content) VALUES 
(1, 2, 'CHAT', 0, '你好，user2'),
(2, 1, 'CHAT', 0, '你好，user1'),
(1, 1, 'GROUP_CHAT', 0, '大家好，这是测试群1'),
(2, 2, 'GROUP_CHAT', 0, '大家好，这是测试群2'); 