package com.example.websocket;

import org.junit.jupiter.api.Test;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ConcurrencyTest {
    private static final int CONCURRENT_USERS = 100;
    private static final int MESSAGES_PER_USER = 5;
    
    @Test
    public void testConcurrentMessages() throws Exception {
        CountDownLatch latch = new CountDownLatch(CONCURRENT_USERS * MESSAGES_PER_USER);
        ExecutorService executorService = Executors.newFixedThreadPool(CONCURRENT_USERS);
        List<WebSocketTestClient> clients = new ArrayList<>();
        
        // 创建并连接WebSocket客户端
        for (int i = 0; i < CONCURRENT_USERS; i++) {
            final int userId = i + 1;
            WebSocketTestClient client = new WebSocketTestClient(
                new URI("ws://localhost:8080/chat"), 
                latch, 
                userId
            );
            clients.add(client);
            client.connect();
        }
        
        // 等待所有客户端连接成功
        Thread.sleep(2000);
        
        // 开始发送消息
        long startTime = System.currentTimeMillis();
        
        for (WebSocketTestClient client : clients) {
            final long userId = client.getUserId();
            executorService.submit(() -> {
                for (int j = 0; j < MESSAGES_PER_USER; j++) {
                    String message = String.format(
                        "{\"type\":\"CHAT\",\"senderId\":%d,\"receiverId\":1,\"content\":\"Test message %d\"}",
                        userId, j
                    );
                    client.send(message);
                }
            });
        }
        
        // 等待所有消息处理完成
        latch.await(30, TimeUnit.SECONDS);
        long endTime = System.currentTimeMillis();
        
        // 关闭资源
        executorService.shutdown();
        for (WebSocketTestClient client : clients) {
            client.close();
        }
        
        // 输出测试结果
        System.out.println("测试完成:");
        System.out.println("并发用户数: " + CONCURRENT_USERS);
        System.out.println("每用户消息数: " + MESSAGES_PER_USER);
        System.out.println("总消息数: " + (CONCURRENT_USERS * MESSAGES_PER_USER));
        System.out.println("总耗时: " + (endTime - startTime) + "ms");
        System.out.println("平均每秒处理消息数: " + 
            (CONCURRENT_USERS * MESSAGES_PER_USER * 1000.0 / (endTime - startTime)));
    }
} 