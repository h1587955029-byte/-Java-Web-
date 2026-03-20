package com.example.websocket.service;

import com.example.websocket.entity.Message;
import com.example.websocket.entity.GroupMember;
import com.example.websocket.repository.MessageRepository;
import com.example.websocket.repository.GroupRepository;
import com.example.websocket.repository.GroupMemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Date;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {

    private final MessageRepository messageRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Transactional(readOnly = true)
    public List<Long> getGroupMembers(Long groupId) {
        log.debug("获取群组 {} 的成员", groupId);
        List<Long> members = groupMemberRepository.findByGroupId(groupId)
                .stream()
                .map(GroupMember::getUserId)
                .collect(Collectors.toList());
        log.debug("群组 {} 的成员: {}", groupId, members);
        return members;
    }

    @Cacheable(value = "groupMessages", key = "#groupId + '-' + #page + '-' + #size")
    @Transactional(readOnly = true)
    public Page<Message> getGroupMessages(Long groupId, int page, int size) {
        log.debug("获取群组 {} 的消息, page: {}, size: {}", groupId, page, size);
        // 修改排序为按时间正序（从上到下）
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        Page<Message> messages = messageRepository.findByReceiverIdAndType(groupId, "GROUP_CHAT", pageRequest);
        log.debug("找到 {} 条群组消息", messages.getContent().size());
        return messages;
    }

    @Cacheable(value = "chatHistory", key = "#userId1 + '-' + #userId2 + '-' + #page + '-' + #size")
    @Transactional(readOnly = true)
    public Page<Message> getChatHistory(Long userId1, Long userId2, int page, int size) {
        log.debug("获取用户 {} 和 {} 的聊天历史", userId1, userId2);
        // 修改排序为按时间正序（从上到下）
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        return messageRepository.findChatHistory(userId1, userId2, pageRequest);
    }

    @CacheEvict(value = {"groupMessages", "chatHistory"}, allEntries = true)
    @Transactional
    public Message saveMessage(Message message) {
        if (message.getCreatedAt() == null) {
            message.setCreatedAt(new Date());
        }
        log.debug("保存消息: {}", message);
        Message savedMessage = messageRepository.save(message);
        log.debug("消息已保存: {}", savedMessage);
        return savedMessage;
    }

    @Transactional
    public void updateMessage(Message message) {
        messageRepository.save(message);
    }

    @Transactional(readOnly = true)
    public List<Message> getUnreadMessages(Long userId) {
        return messageRepository.findByReceiverIdAndStatus(userId, 0);
    }

    @Transactional(readOnly = true)
    public boolean isGroupMember(Long groupId, Long userId) {
        return groupMemberRepository.existsByGroupIdAndUserId(groupId, userId);
    }

    @Transactional
    public void markMessagesAsRead(Long receiverId, Long senderId) {
        messageRepository.markAsRead(receiverId, senderId);
    }

    // 新增方法处理来自消息队列的消息
    public void handleChatMessage(JsonNode jsonNode) {
        // 实现消息处理逻辑
        // 这里可以直接调用现有的保存消息方法
    }
}