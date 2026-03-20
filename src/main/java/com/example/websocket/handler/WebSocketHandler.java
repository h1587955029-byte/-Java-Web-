package com.example.websocket.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.time.LocalDateTime;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.stream.Collectors;

import com.example.websocket.entity.Message;
import com.example.websocket.service.MessageService;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.data.domain.Page;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.example.websocket.config.RabbitMQConfig;

@Component
@Slf4j
public class WebSocketHandler extends TextWebSocketHandler {

    private final Map<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final MessageService messageService;
    private final RabbitTemplate rabbitTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

    @Autowired
    public WebSocketHandler(MessageService messageService, 
                          ObjectMapper objectMapper,
                          RabbitTemplate rabbitTemplate,
                          RedisTemplate<String, Object> redisTemplate) {
        this.messageService = messageService;
        this.objectMapper = objectMapper;
        this.rabbitTemplate = rabbitTemplate;
        this.redisTemplate = redisTemplate;
        log.info("WebSocketHandler已初始化");
    }

    @Async("chatTaskExecutor")
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            JsonNode jsonNode = objectMapper.readTree(message.getPayload());
            
            // 使用Redis进行消息去重
            String messageId = jsonNode.has("id") ? jsonNode.get("id").asText() : 
                UUID.randomUUID().toString();
            String duplicateKey = "msg:duplicate:" + messageId;
            
            if (Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(duplicateKey, "1", 5, TimeUnit.MINUTES))) {
                // 消息不是重复的,发送到消息队列
                rabbitTemplate.convertAndSend(
                    RabbitMQConfig.CHAT_EXCHANGE,
                    RabbitMQConfig.CHAT_ROUTING_KEY,
                    message.getPayload()
                );
            } else {
                log.info("Duplicate message detected: {}", messageId);
                return;
            }
            
            log.debug("收到消息: {}", message.getPayload());

            // 检查消息格式
            if (!jsonNode.has("type")) {
                // 尝试处理可能的特殊消息
                if (jsonNode.has("content")) {
                    // 假设这是一个聊天消息
                    handleLegacyChat(jsonNode, session);
                    return;
                }
                if (jsonNode.has("_vts")) {
                    // 这可能是一个心跳消息，忽略它
                    return;
                }
                log.warn("收到的消息缺少type字段: {}", message.getPayload());
                return;
            }

            String type = jsonNode.get("type").asText();
            log.debug("处理消息类型: {}", type);
            
            switch (type) {
                case "AUTH":
                    handleAuth(jsonNode, session);
                    break;
                case "CHAT":
                case "GROUP_CHAT":
                    handleChat(jsonNode, session);
                    break;
                case "FILE":
                    handleFileMessage(jsonNode, session);
                    break;
                case "HISTORY":
                    handleHistoryMessage(jsonNode, session);
                    break;
                case "GROUP_HISTORY":
                    handleGroupHistoryMessage(jsonNode, session);
                    break;
                case "TYPING":
                    handleTypingMessage(session, jsonNode);
                    break;
                default:
                    log.warn("未知的消息类型: {}", type);
            }
        } catch (Exception e) {
            log.error("处理WebSocket消息时出错", e);
        }
    }

    private void handleAuth(JsonNode jsonNode, WebSocketSession session) {
        try {
            Long userId = jsonNode.get("userId").asLong();
            sessions.put(userId, session);
            log.info("用户 {} 已认证", userId);
        } catch (Exception e) {
            log.error("处理认证消息时出错", e);
        }
    }

    private void handleChat(JsonNode jsonNode, WebSocketSession session) throws IOException {
        try {
            Long senderId = jsonNode.has("senderId") ? jsonNode.get("senderId").asLong() : null;
            Long receiverId = jsonNode.has("receiverId") ? jsonNode.get("receiverId").asLong() : null;
            String content = jsonNode.has("content") ? jsonNode.get("content").asText() : null;
            String type = jsonNode.has("type") ? jsonNode.get("type").asText() : "CHAT";
            Integer contentType = jsonNode.has("contentType") ? jsonNode.get("contentType").asInt() : 0;

            if (senderId == null || receiverId == null || content == null) {
                log.warn("消息缺少必要信息");
                return;
            }

            // 保存消息到数据库
            Message chatMessage = new Message();
            chatMessage.setSenderId(senderId);
            chatMessage.setReceiverId(receiverId);
            chatMessage.setContent(content);
            chatMessage.setContentType(contentType);
            chatMessage.setType(type);
            chatMessage.setStatus(0);
            chatMessage = messageService.saveMessage(chatMessage);

            // 构建响应消息
            ObjectNode responseMessage = objectMapper.createObjectNode();
            responseMessage.put("id", chatMessage.getId());
            responseMessage.put("type", type);
            responseMessage.put("senderId", senderId);
            responseMessage.put("receiverId", receiverId);
            responseMessage.put("content", content);
            responseMessage.put("contentType", contentType);
            responseMessage.put("createdAt", chatMessage.getCreatedAt().toString());

            TextMessage textMessage = new TextMessage(objectMapper.writeValueAsString(responseMessage));

            if ("GROUP_CHAT".equals(type)) {
                // 获取群组所有成员
                List<Long> groupMembers = messageService.getGroupMembers(receiverId);
                log.debug("群组 {} 的成员: {}", receiverId, groupMembers);
                
                // 发送给所有在线的群组成员（包括发送者）
                for (Long memberId : groupMembers) {
                    WebSocketSession memberSession = sessions.get(memberId);
                    if (memberSession != null && memberSession.isOpen()) {
                        try {
                            memberSession.sendMessage(textMessage);
                            log.debug("已发送群聊消息给用户 {}", memberId);
                        } catch (IOException e) {
                            log.error("发送群聊消息给用户 {} 失败: {}", memberId, e.getMessage());
                        }
                    } else {
                        log.debug("用户 {} 不在线或会话未建立", memberId);
                    }
                }
                
                // 记录发送失败的成员
                if (groupMembers.isEmpty()) {
                    log.warn("群组 {} 没有成员", receiverId);
                }
            } else {
                // 私聊消息发送给接收者和发送者
                WebSocketSession recipientSession = sessions.get(receiverId);
                WebSocketSession senderSession = sessions.get(senderId);
                
                // 发送给接收者
                if (recipientSession != null && recipientSession.isOpen()) {
                    recipientSession.sendMessage(textMessage);
                    log.debug("已发送私聊消息给接收者 {}", receiverId);
                } else {
                    log.debug("接收者 {} 不在线", receiverId);
                }
                
                // 发送给发送者（确保发送者也能看到自己的消息）
                if (senderSession != null && senderSession.isOpen()) {
                    senderSession.sendMessage(textMessage);
                    log.debug("已发送私聊消息给发送者 {}", senderId);
                }
            }
        } catch (Exception e) {
            log.error("处理聊天消息时出错: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("WebSocket连接已建立: {}", session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("WebSocket连接已关闭: {}, 状态: {}", session.getId(), status);
        // 从会话映射中移除
        sessions.entrySet().removeIf(entry -> entry.getValue().equals(session));
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket传输错误: {}", exception.getMessage(), exception);
    }

    private void handleChatMessage(WebSocketSession session, JsonNode jsonMessage) {
        try {
            Long senderId = jsonMessage.get("senderId").asLong();
            Long toUserId = jsonMessage.get("toUserId").asLong();
            String content = jsonMessage.get("content").asText();
            Integer contentType = jsonMessage.has("contentType") ? 
                jsonMessage.get("contentType").asInt() : 0;
            
            Message message = new Message();
            message.setSenderId(senderId);
            message.setReceiverId(toUserId);
            message.setContent(content);
            message.setContentType(contentType);
            message.setType("CHAT");
            message.setCreatedAt(new Date());
            message.setStatus(0);
            
            // 保存消息到数据库
            message = messageService.saveMessage(message);
            
            // 构建发送给接收者的消息
            Map<String, Object> responseMessage = new HashMap<>();
            responseMessage.put("type", "CHAT");
            responseMessage.put("messageId", message.getId());
            responseMessage.put("senderId", senderId);
            responseMessage.put("content", content);
            responseMessage.put("contentType", contentType);
            responseMessage.put("timestamp", message.getCreatedAt());
            
            String responseJson = objectMapper.writeValueAsString(responseMessage);
            
            // 如果接收者在线，立即发送
            WebSocketSession recipientSession = sessions.get(toUserId);
            if (recipientSession != null && recipientSession.isOpen()) {
                recipientSession.sendMessage(new TextMessage(responseJson));
                message.setStatus(1); // 标记为已读
                messageService.updateMessage(message);
            } else {
                log.info("接收者 {} 不在线，消息已保存到数据库", toUserId);
            }
            
        } catch (Exception e) {
            log.error("处理CHAT消息失败", e);
            log.error("消息内容: {}", jsonMessage);
        }
    }

    private void handleGroupChatMessage(WebSocketSession session, JsonNode message) throws IOException {
        Long senderId = message.get("senderId").asLong();
        Long groupId = message.get("groupId").asLong();
        String content = message.get("content").asText();
        Integer contentType = message.has("contentType") ? message.get("contentType").asInt() : 0;
        
        // 创建消息实体
        Message msg = new Message();
        msg.setSenderId(senderId);
        msg.setReceiverId(groupId);
        msg.setContent(content);
        msg.setType("GROUP_CHAT");
        msg.setContentType(contentType);
        msg.setStatus(0);
        msg.setCreatedAt(new Date());
        
        // 保存消息到数据库
        msg = messageService.saveMessage(msg);
        
        // 构建发送的消息
        Map<String, Object> response = new HashMap<>();
        response.put("type", "GROUP_CHAT");
        response.put("senderId", senderId);
        response.put("groupId", groupId);
        response.put("content", content);
        response.put("contentType", contentType);
        response.put("timestamp", msg.getCreatedAt());
        
        // 获取群组所有成员
        List<Long> groupMembers = messageService.getGroupMembers(groupId);
        
        // 发送给群组所有在线成员
        String messageJson = objectMapper.writeValueAsString(response);
        for (Long memberId : groupMembers) {
            WebSocketSession memberSession = sessions.get(memberId);
            if (memberSession != null && memberSession.isOpen()) {
                memberSession.sendMessage(new TextMessage(messageJson));
            }
        }
    }

    private void handleHistoryMessage(JsonNode jsonNode, WebSocketSession session) throws IOException {
        Long userId1 = jsonNode.get("userId1").asLong();
        Long userId2 = jsonNode.get("userId2").asLong();
        int limit = jsonNode.get("limit").asInt();
        int page = 0; // 默认第一页
        
        try {
            Page<Message> history = messageService.getChatHistory(userId1, userId2, page, limit);
            
            Map<String, Object> historyResponse = new HashMap<>();
            historyResponse.put("type", "HISTORY");
            historyResponse.put("messages", history.getContent().stream().map(msg -> {
                Map<String, Object> msgMap = new HashMap<>();
                msgMap.put("id", msg.getId());
                msgMap.put("senderId", msg.getSenderId());
                msgMap.put("content", msg.getContent());
                msgMap.put("createdAt", msg.getCreatedAt());
                msgMap.put("type", msg.getType());
                msgMap.put("contentType", msg.getContentType());
                msgMap.put("status", msg.getStatus());
                return msgMap;
            }).collect(Collectors.toList()));
            
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(historyResponse)));
        } catch (Exception e) {
            log.error("获取聊天历史失败", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("type", "ERROR");
            errorResponse.put("message", "获取聊天历史失败");
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorResponse)));
        }
    }

    private void handleGroupHistoryMessage(JsonNode jsonNode, WebSocketSession session) throws IOException {
        try {
            Long groupId = jsonNode.get("groupId").asLong();
            int limit = jsonNode.has("limit") ? jsonNode.get("limit").asInt() : 20;
            
            // 使用新的分页方法获取群聊历史
            Page<Message> messagesPage = messageService.getGroupMessages(groupId, 0, limit);
            List<Message> messages = messagesPage.getContent();
            
            // 构建响应消息
            ObjectNode response = objectMapper.createObjectNode();
            response.put("type", "GROUP_HISTORY");
            response.put("groupId", groupId);
            response.set("messages", objectMapper.valueToTree(messages));
            
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
            
        } catch (Exception e) {
            log.error("获取群聊历史消息失败", e);
            // 发送错误响应
            ObjectNode errorResponse = objectMapper.createObjectNode();
            errorResponse.put("type", "ERROR");
            errorResponse.put("message", "获取群聊历史消息失败: " + e.getMessage());
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorResponse)));
        }
    }

    private void handleTypingMessage(WebSocketSession session, JsonNode message) throws IOException {
        Long senderId = message.get("senderId").asLong();
        Long toUserId = message.get("toUserId").asLong();
        
        // 构造通知消息
        ObjectNode typingMessage = objectMapper.createObjectNode();
        typingMessage.put("type", "TYPING");
        typingMessage.put("senderId", senderId);
        
        // 发送给接收者
        WebSocketSession recipientSession = sessions.get(toUserId);
        if (recipientSession != null && recipientSession.isOpen()) {
            recipientSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(typingMessage)));
        }
        // 对于 typing 消息，接收者不在线时可以忽略
    }

    private void handleFileMessage(JsonNode jsonNode, WebSocketSession session) throws IOException {
        Long fromUserId = jsonNode.has("fromUserId") ? jsonNode.get("fromUserId").asLong() : null;
        Long toUserId = jsonNode.has("toUserId") ? jsonNode.get("toUserId").asLong() : null;
        String fileUrl = jsonNode.has("fileUrl") ? jsonNode.get("fileUrl").asText() : null;
        String fileName = jsonNode.has("fileName") ? jsonNode.get("fileName").asText() : null;

        if (fromUserId == null || toUserId == null || fileUrl == null) {
            log.warn("文件消息缺少必要信息");
            return;
        }

        // 保存消息
        Message fileMessage = new Message();
        fileMessage.setSenderId(fromUserId);
        fileMessage.setReceiverId(toUserId);
        fileMessage.setContent(fileUrl);
        fileMessage.setContentType(2); // 2表示文件消息
        fileMessage.setType("FILE");
        fileMessage.setCreatedAt(new Date());
        messageService.saveMessage(fileMessage);

        // 构建发送给接收者的消息
        Map<String, Object> responseMessage = new HashMap<>();
        responseMessage.put("type", "FILE");
        responseMessage.put("fromUserId", fromUserId);
        responseMessage.put("fileUrl", fileUrl);
        responseMessage.put("fileName", fileName);
        responseMessage.put("timestamp", fileMessage.getCreatedAt());
        
        String responseJson = objectMapper.writeValueAsString(responseMessage);
        TextMessage textMessage = new TextMessage(responseJson);

        // 发送给接收者
        WebSocketSession recipientSession = sessions.get(toUserId);
        if (recipientSession != null && recipientSession.isOpen()) {
            recipientSession.sendMessage(textMessage);
            log.info("文件消息已发送给用户 {}", toUserId);
        } else {
            log.info("用户 {} 不在线，文件消息已保存到数据库", toUserId);
        }
    }

    private void handleLegacyChat(JsonNode jsonNode, WebSocketSession session) throws IOException {
        try {
            // 从session中获取发送者ID
            String sessionId = session.getId();
            Long fromUserId = null;
            for (Map.Entry<Long, WebSocketSession> entry : sessions.entrySet()) {
                if (entry.getValue().getId().equals(sessionId)) {
                    fromUserId = entry.getKey();
                    break;
                }
            }

            if (fromUserId == null) {
                log.warn("无法确定消息发送者");
                return;
            }

            String content = jsonNode.has("content") ? jsonNode.get("content").asText() : null;
            Long toUserId = jsonNode.has("toUserId") ? jsonNode.get("toUserId").asLong() : null;

            if (content == null || toUserId == null) {
                log.warn("消息格式不完整");
                return;
            }

            // 创建标准格式的消息
            Message chatMessage = new Message();
            chatMessage.setSenderId(fromUserId);
            chatMessage.setReceiverId(toUserId);
            chatMessage.setContent(content);
            chatMessage.setContentType(0); // 0表示文本消息
            chatMessage.setType("CHAT");
            chatMessage.setCreatedAt(new Date());
            messageService.saveMessage(chatMessage);

            // 构建发送给接收者的消息
            Map<String, Object> responseMessage = new HashMap<>();
            responseMessage.put("type", "CHAT");
            responseMessage.put("fromUserId", fromUserId);
            responseMessage.put("content", content);
            responseMessage.put("timestamp", chatMessage.getCreatedAt());
            
            String responseJson = objectMapper.writeValueAsString(responseMessage);
            TextMessage textMessage = new TextMessage(responseJson);

            // 发送给接收者
            WebSocketSession recipientSession = sessions.get(toUserId);
            if (recipientSession != null && recipientSession.isOpen()) {
                recipientSession.sendMessage(textMessage);
                log.info("消息已发送给用户 {}", toUserId);
            } else {
                log.info("用户 {} 不在线，消息已保存到数据库", toUserId);
            }
        } catch (Exception e) {
            log.error("处理聊天消息时出错", e);
        }
    }
} 