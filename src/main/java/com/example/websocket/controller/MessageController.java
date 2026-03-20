package com.example.websocket.controller;

import com.example.websocket.entity.Message;
import com.example.websocket.service.MessageService;
import com.example.websocket.model.ApiResponse;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

@RestController
@RequestMapping("/api/messages")
@Slf4j
public class MessageController {
    private final MessageService messageService;
    
    @Autowired
    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }
    
    @GetMapping("/group/{groupId}")
    public ResponseEntity<?> getGroupMessages(
            @PathVariable Long groupId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Page<Message> messages = messageService.getGroupMessages(groupId, page, size);
            return ResponseEntity.ok(new ApiResponse(true, "获取群聊消息成功", messages));
        } catch (Exception e) {
            log.error("获取群聊消息失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiResponse(false, "获取群聊消息失败: " + e.getMessage(), null));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> getChatHistory(
            @RequestParam Long userId1,
            @RequestParam Long userId2,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Page<Message> messages = messageService.getChatHistory(userId1, userId2, page, size);
            return ResponseEntity.ok(new ApiResponse(true, "获取聊天历史成功", messages));
        } catch (Exception e) {
            log.error("获取聊天历史失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiResponse(false, "获取聊天历史失败: " + e.getMessage(), null));
        }
    }
} 