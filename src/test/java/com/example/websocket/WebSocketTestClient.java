package com.example.websocket;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import java.net.URI;
import java.util.concurrent.CountDownLatch;

public class WebSocketTestClient extends WebSocketClient {
    private final CountDownLatch latch;
    private final long userId;
    
    public WebSocketTestClient(URI serverUri, CountDownLatch latch, long userId) {
        super(serverUri);
        this.latch = latch;
        this.userId = userId;
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        // 连接成功后发送登录消息
        String loginMessage = String.format(
            "{\"type\":\"LOGIN\",\"userId\":%d}", userId);
        send(loginMessage);
    }

    @Override
    public void onMessage(String message) {
        latch.countDown();
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
    }

    @Override
    public void onError(Exception ex) {
        ex.printStackTrace();
    }

    public long getUserId() {
        return userId;
    }
} 