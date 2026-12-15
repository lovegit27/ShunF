package com.shunlu.service;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * WebSocket 端点：握手阶段已由拦截器写入 uid。
 * 客户端每 25s 发一次 {"type":"ping"}，服务端回 pong 保活。
 */
@Component
public class PushWebSocketHandler extends TextWebSocketHandler {

    private final PushService pushService;

    public PushWebSocketHandler(PushService pushService) {
        this.pushService = pushService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long uid = (Long) session.getAttributes().get("uid");
        if (uid == null) {
            try {
                session.close(CloseStatus.NOT_ACCEPTABLE);
            } catch (Exception ignored) {
                // 忽略关闭异常
            }
            return;
        }
        pushService.register(uid, session);
        Map<String, Object> hello = new LinkedHashMap<>();
        hello.put("type", "connected");
        hello.put("at", System.currentTimeMillis());
        hello.put("data", Map.of("userId", uid));
        pushService.sendToSession(session, hello);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String payload = message.getPayload();
        if (payload != null && payload.contains("ping")) {
            Map<String, Object> pong = new LinkedHashMap<>();
            pong.put("type", "pong");
            pong.put("at", System.currentTimeMillis());
            pushService.sendToSession(session, pong);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long uid = (Long) session.getAttributes().get("uid");
        if (uid != null) {
            pushService.unregister(uid, session);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        Long uid = (Long) session.getAttributes().get("uid");
        if (uid != null) {
            pushService.unregister(uid, session);
        }
        try {
            session.close(CloseStatus.SERVER_ERROR);
        } catch (Exception ignored) {
            // 已断开
        }
    }
}
