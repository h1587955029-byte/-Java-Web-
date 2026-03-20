package com.example.websocket.consumer;

import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.websocket.handler.WebSocketHandler;

@Component
@RabbitListener(queues = "#{chatQueue.name}")
public class ChatMessageConsumer {
    
    private static final Logger log = LoggerFactory.getLogger(ChatMessageConsumer.class);
    
    private final ObjectMapper objectMapper;
    private final WebSocketHandler webSocketHandler;
    
    public ChatMessageConsumer(ObjectMapper objectMapper, WebSocketHandler webSocketHandler) {
        this.objectMapper = objectMapper;
        this.webSocketHandler = webSocketHandler;
    }

    @RabbitHandler
    public void handleMessage(String message) {
        try {
            // 打印原始消息内容
            log.info("收到原始消息: {}", message);
            
            // 尝试解析JSON
            JsonNode jsonNode = objectMapper.readTree(message);
            if (jsonNode == null || !jsonNode.isObject()) {
                log.error("消息格式不正确: {}", message);
                return;
            }
            log.debug("解析后的JSON: {}", jsonNode);
            
            // 检查消息类型
            JsonNode typeNode = jsonNode.get("type");
            if (typeNode == null || !typeNode.isTextual()) {
                log.error("消息缺少有效的type字段: {}", message);
                return;
            }
            
            String type = typeNode.asText();
            log.debug("消息类型: {}", type);
            
            switch (type) {
                case "AUTH":
                    handleAuthMessage(jsonNode);
                    break;
                case "CHAT":
                    handleChatMessage(jsonNode);
                    break;
                default:
                    log.error("未知的消息类型: {}", type);
            }
        } catch (Exception e) {
            log.error("处理消息时发生错误: {}", message, e);
        }
    }

    private void handleAuthMessage(JsonNode jsonNode) {
        try {
            JsonNode userIdNode = jsonNode.get("userId");
            if (userIdNode == null || !userIdNode.isNumber()) {
                log.error("AUTH消息缺少有效的userId字段: {}", jsonNode);
                return;
            }
            
            Long userId = userIdNode.asLong();
            log.info("开始处理认证消息，userId: {}", userId);
            webSocketHandler.handleAuthMessage(userId);
            log.info("认证消息处理完成，userId: {}", userId);
        } catch (Exception e) {
            log.error("处理认证消息时发生错误: {}", jsonNode, e);
        }
    }

    private void handleChatMessage(JsonNode jsonNode) {
        try {
            // 检查必要字段
            JsonNode fromNode = jsonNode.get("from");
            JsonNode toNode = jsonNode.get("to");
            JsonNode contentNode = jsonNode.get("content");
            
            if (fromNode == null || !fromNode.isNumber() || 
                toNode == null || !toNode.isNumber() || 
                contentNode == null || !contentNode.isTextual()) {
                log.error("聊天消息格式不正确: {}", jsonNode);
                return;
            }
            
            Long from = fromNode.asLong();
            Long to = toNode.asLong();
            String content = contentNode.asText();
            
            log.info("处理聊天消息: from={}, to={}, content={}", from, to, content);
            webSocketHandler.handleChatMessage(from, to, content);
            log.info("聊天消息处理完成");
        } catch (Exception e) {
            log.error("处理聊天消息时发生错误: {}", jsonNode, e);
        }
    }
} 