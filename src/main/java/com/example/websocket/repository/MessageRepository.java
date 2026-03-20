package com.example.websocket.repository;

import com.example.websocket.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    
    // 查找未读消息
    List<Message> findByReceiverIdAndStatus(Long receiverId, Integer status);
    
    // 查找私聊历史消息
    @Query("SELECT m FROM Message m WHERE " +
           "(m.senderId = :userId1 AND m.receiverId = :userId2) OR " +
           "(m.senderId = :userId2 AND m.receiverId = :userId1) " +
           "ORDER BY m.createdAt ASC")
    Page<Message> findChatHistory(
        @Param("userId1") Long userId1,
        @Param("userId2") Long userId2,
        Pageable pageable
    );
    
    // 查找群聊消息
    @Query("SELECT m FROM Message m WHERE " +
           "m.receiverId = :groupId AND m.type = :type " +
           "ORDER BY m.createdAt ASC")
    Page<Message> findByReceiverIdAndType(
        @Param("groupId") Long groupId,
        @Param("type") String type,
        Pageable pageable
    );
    
    // 查找指定时间之后的消息
    @Query("SELECT m FROM Message m WHERE " +
           "m.receiverId = :receiverId AND m.createdAt > :timestamp " +
           "ORDER BY m.createdAt ASC")
    List<Message> findNewMessages(
        @Param("receiverId") Long receiverId,
        @Param("timestamp") Date timestamp
    );
    
    // 将消息标记为已读
    @Query("UPDATE Message m SET m.status = 1 WHERE " +
           "m.receiverId = :receiverId AND m.senderId = :senderId")
    void markAsRead(
        @Param("receiverId") Long receiverId,
        @Param("senderId") Long senderId
    );
} 