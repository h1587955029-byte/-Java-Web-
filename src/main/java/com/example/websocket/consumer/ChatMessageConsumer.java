package com.example.websocket.consumer;

import com.example.websocket.config.RabbitMQConfig;
import com.example.websocket.service.MessageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ChatMessageConsumer {

    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.CHAT_QUEUE)
    public void handleMessage(String message) {
        try {
            log.debug("收到消息: {}", message);
            
            // 解析JSON
            JsonNode jsonNode = objectMapper.readTree(message);
            
            // 检查必要字段
            String type = jsonNode.path("type").asText("");
            if (type.isEmpty()) {
                log.error("消息类型为空: {}", message);
                return;
            }

            // 根据消息类型处理
            switch (type) {
                case "AUTH":
                    handleAuthMessage(jsonNode);
                    break;
                case "CHAT":
                    handleChatMessage(jsonNode);
                    break;
                case "GROUP_CHAT":
                    handleGroupChatMessage(jsonNode);
                    break;
                default:
                    log.warn("未知的消息类型: {}", type);
            }
        } catch (Exception e) {
            log.error("处理消息时发生错误: {}", message, e);
        }
    }

    private void handleAuthMessage(JsonNode jsonNode) {
        try {
            Long userId = jsonNode.path("userId").asLong();
            if (userId <= 0) {
                log.error("无效的用户ID: {}", jsonNode);
                return;
            }
            log.info("用户 {} 认证成功", userId);
        } catch (Exception e) {
            log.error("处理认证消息时发生错误: {}", jsonNode, e);
        }
    }

    private void handleChatMessage(JsonNode jsonNode) {
        try {
            // 验证必要字段
            Long senderId = jsonNode.path("senderId").asLong();
            Long receiverId = jsonNode.path("receiverId").asLong();
            String content = jsonNode.path("content").asText("");
            int contentType = jsonNode.path("contentType").asInt(0);

            if (senderId <= 0 || receiverId <= 0 || content.isEmpty()) {
                log.error("聊天消息缺少必要字段: {}", jsonNode);
                return;
            }

            messageService.handleChatMessage(jsonNode);
            log.debug("聊天消息处理成功: from={}, to={}, type={}", senderId, receiverId, contentType);
        } catch (Exception e) {
            log.error("处理聊天消息时发生错误: {}", jsonNode, e);
        }
    }

    private void handleGroupChatMessage(JsonNode jsonNode) {
        try {
            // 验证必要字段
            Long senderId = jsonNode.path("senderId").asLong();
            Long groupId = jsonNode.path("receiverId").asLong();
            String content = jsonNode.path("content").asText("");
            int contentType = jsonNode.path("contentType").asInt(0);

            if (senderId <= 0 || groupId <= 0 || content.isEmpty()) {
                log.error("群聊消息缺少必要字段: {}", jsonNode);
                return;
            }

            messageService.handleChatMessage(jsonNode);
            log.debug("群聊消息处理成功: from={}, groupId={}, type={}", senderId, groupId, contentType);
        } catch (Exception e) {
            log.error("处理群聊消息时发生错误: {}", jsonNode, e);
        }
    }
} 