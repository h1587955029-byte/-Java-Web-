package com.example.websocket.entity;

import lombok.Data;
import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "messages")
@Data
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "type", nullable = false)
    private String type; // "CHAT", "IMAGE", "FILE", "GROUP_CHAT"
    
    @Column(columnDefinition = "TEXT")
    private String content;
    
    @Column(name = "content_type")
    private Integer contentType; // 0=text, 1=image, 2=file
    
    @Column(name = "sender_id", nullable = false)
    private Long senderId;
    
    @Column(name = "receiver_id", nullable = false)
    private Long receiverId;
    
    @Column(name = "created_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;
    
    @Column
    private Integer status = 0; // 0=unread, 1=read
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = new Date();
        }
        if (type == null) {
            type = "CHAT";
        }
        if (status == null) {
            status = 0;
        }
        if (contentType == null) {
            contentType = 0;
        }
    }
} 