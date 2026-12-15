package com.shunlu.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shunlu.entity.Invite;
import com.shunlu.entity.Order;
import com.shunlu.entity.Thanks;
import com.shunlu.entity.User;
import com.shunlu.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 实时消息推送：维护在线 WebSocket 会话，按用户定向推送业务事件。
 *
 * <p>事件信封：{ "type": "...", "at": 毫秒时间戳, "data": { ... } }
 * 覆盖新单、接单、送达、确认、取消、邀约、感谢、结缘。
 * 新单只推给同楼栋、同性、未拉黑的在线用户，且不包含完整宿舍号。
 */
@Service
public class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);

    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final UserMapper userMapper;
    private final SafetyService safetyService;
    private final NotificationService notificationService;

    public PushService(ObjectMapper objectMapper, UserMapper userMapper,
                       SafetyService safetyService, NotificationService notificationService) {
        this.objectMapper = objectMapper;
        this.userMapper = userMapper;
        this.safetyService = safetyService;
        this.notificationService = notificationService;
    }

    // ==================== 会话管理 ====================

    public void register(Long uid, WebSocketSession session) {
        sessions.computeIfAbsent(uid, k -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public void unregister(Long uid, WebSocketSession session) {
        Set<WebSocketSession> set = sessions.get(uid);
        if (set == null) {
            return;
        }
        set.remove(session);
        if (set.isEmpty()) {
            sessions.remove(uid);
        }
    }

    public void sendToSession(WebSocketSession session, Map<String, Object> payload) {
        sendRaw(session, payload);
    }

    // ==================== 业务事件 ====================

    /** 新单：同楼栋、同性、未被拉黑的在线用户（不含发单者） */
    public void newOrder(Order o) {
        if (o == null) {
            return;
        }
        List<Long> targets = new ArrayList<>(sessions.keySet());
        for (Long uid : targets) {
            if (uid.equals(o.getBuyerId())) {
                continue;
            }
            User u = userMapper.selectById(uid);
            if (u == null
                    || !o.getGender().equals(u.getGender())
                    || !o.getBuilding().equals(u.getBuilding())) {
                continue;
            }
            if (safetyService.isBlocked(uid, o.getBuyerId())) {
                continue;
            }
            send(uid, "order.new", orderData(o));
        }
    }

    public void orderStatus(Long toUid, String type, Order o) {
        orderStatus(toUid, type, o, null);
    }

    public void orderStatus(Long toUid, String type, Order o, Map<String, Object> extra) {
        if (toUid == null || o == null) {
            return;
        }
        Map<String, Object> data = orderData(o);
        if (extra != null) {
            data.putAll(extra);
        }
        send(toUid, type, data);
    }

    public void newInvite(Invite i) {
        if (i == null) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inviteId", i.getId());
        data.put("orderId", i.getOrderId());
        data.put("type", i.getType());
        data.put("message", i.getMessage());
        data.put("status", i.getStatus());
        data.put("fromName", i.getFromName());
        data.put("canteen", i.getCanteen());
        data.put("stallName", i.getStallName());
        send(i.getToId(), "invite.new", data);
    }

    public void inviteResult(Invite i, boolean accepted) {
        if (i == null) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inviteId", i.getId());
        data.put("orderId", i.getOrderId());
        data.put("type", i.getType());
        data.put("status", i.getStatus());
        data.put("toName", i.getToName());
        send(i.getFromId(), accepted ? "invite.accepted" : "invite.declined", data);
    }

    /** 邀约过期：双方都收到，避免界面停留在“待回应” */
    public void inviteExpired(Invite i) {
        if (i == null) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inviteId", i.getId());
        data.put("orderId", i.getOrderId());
        data.put("type", i.getType());
        data.put("status", i.getStatus());
        data.put("fromName", i.getFromName());
        data.put("toName", i.getToName());
        send(i.getFromId(), "invite.expired", data);
        if (i.getToId() != null && !i.getToId().equals(i.getFromId())) {
            send(i.getToId(), "invite.expired", data);
        }
    }

    public void newThanks(Thanks t) {
        if (t == null) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", t.getOrderId());
        data.put("thanksType", t.getType());
        data.put("message", t.getMessage());
        data.put("fromName", t.getFromName());
        send(t.getToId(), "thanks.new", data);
    }

    /** 结缘：通知双方 */
    public void newFriend(Long uid, Long friendId, Long orderId, String stallName) {
        User friend = friendId == null ? null : userMapper.selectById(friendId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("friendId", friendId);
        data.put("friendName", friend == null ? "" : friend.getNickname());
        data.put("orderId", orderId);
        data.put("stallName", stallName);
        send(uid, "friend.new", data);
    }

    private Map<String, Object> orderData(Order o) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", o.getId());
        data.put("status", o.getStatus());
        data.put("canteen", o.getCanteen());
        data.put("stallName", o.getStallName());
        data.put("items", o.getItems());
        data.put("building", o.getBuilding());
        data.put("floor", floorOf(o.getRoom()));
        data.put("expectTime", o.getExpectTime());
        data.put("tip", o.getTip());
        return data;
    }

    private String floorOf(String room) {
        if (room == null || room.trim().isEmpty()) {
            return "";
        }
        return room.trim().substring(0, 1) + "楼";
    }

    // ==================== 发送 ====================

    private void send(Long uid, String type, Map<String, Object> data) {
        // 先持久化（参与当前事务）：事务回滚时通知一起回滚
        notificationService.save(uid, type, data);
        Map<String, Object> snapshot = data == null ? null : new LinkedHashMap<>(data);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 事务提交后再发实时消息，避免“推送已发出但数据库回滚”
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deliver(uid, type, snapshot);
                }
            });
        } else {
            deliver(uid, type, snapshot);
        }
    }

    private void deliver(Long uid, String type, Map<String, Object> data) {
        Set<WebSocketSession> set = sessions.get(uid);
        if (set == null || set.isEmpty()) {
            return;
        }
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("type", type);
        envelope.put("at", System.currentTimeMillis());
        envelope.put("data", data);
        String json;
        try {
            json = objectMapper.writeValueAsString(envelope);
        } catch (Exception e) {
            log.warn("推送序列化失败: type={}", type, e);
            return;
        }
        for (WebSocketSession session : set) {
            sendRaw(session, json);
        }
    }

    private void sendRaw(WebSocketSession session, Map<String, Object> payload) {
        try {
            sendRaw(session, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("推送序列化失败", e);
        }
    }

    private void sendRaw(WebSocketSession session, String json) {
        if (!session.isOpen()) {
            drop(session);
            return;
        }
        try {
            // WebSocketSession 不保证并发安全，同一会话串行发送
            synchronized (session) {
                session.sendMessage(new TextMessage(json));
            }
        } catch (Exception e) {
            log.debug("推送失败，移除会话: {}", session.getId(), e);
            drop(session);
            try {
                session.close();
            } catch (Exception ignored) {
                // 已断开
            }
        }
    }

    private void drop(WebSocketSession session) {
        for (Map.Entry<Long, Set<WebSocketSession>> e : sessions.entrySet()) {
            if (e.getValue().remove(session) && e.getValue().isEmpty()) {
                sessions.remove(e.getKey());
            }
        }
    }
}
