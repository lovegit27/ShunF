package com.shunlu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shunlu.common.BizException;
import com.shunlu.dto.NotificationsResp;
import com.shunlu.dto.ReadReq;
import com.shunlu.entity.Notification;
import com.shunlu.mapper.NotificationMapper;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 通知中心：推送历史持久化、未读数、已读标记。
 *
 * <p>PushService 在每次定向推送前调用 {@link #save}，因此离线用户也能在
 * 「消息-通知」中看到期间的接单/邀约/感谢等事件。仅保留最近 30 天。
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 100;
    private static final int KEEP_DAYS = 30;

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final NotificationMapper notificationMapper;
    private final ObjectMapper objectMapper;

    public NotificationService(NotificationMapper notificationMapper, ObjectMapper objectMapper) {
        this.notificationMapper = notificationMapper;
        this.objectMapper = objectMapper;
    }

    /** 落库；失败不影响实时推送 */
    public void save(Long userId, String type, Map<String, Object> data) {
        if (userId == null || type == null) {
            return;
        }
        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setType(type);
            n.setPayload(objectMapper.writeValueAsString(data == null ? Map.of() : data));
            n.setCreatedAt(LocalDateTime.now());
            notificationMapper.insert(n);
        } catch (Exception e) {
            log.warn("通知落库失败: userId={}, type={}", userId, type, e);
        }
    }

    public NotificationsResp list(Long uid, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(MAX_LIMIT, limit));
        List<Notification> rows = notificationMapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, uid)
                .orderByDesc(Notification::getCreatedAt)
                .orderByDesc(Notification::getId)
                .last("limit " + size));
        List<Notification> out = new ArrayList<>();
        for (Notification n : rows) {
            n.setData(parse(n.getPayload()));
            out.add(n);
        }
        NotificationsResp resp = new NotificationsResp();
        resp.setUnreadCount(unreadCount(uid));
        resp.setNotifications(out);
        return resp;
    }

    public long unreadCount(Long uid) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, uid)
                .isNull(Notification::getReadAt));
    }

    /** @return 受影响条数 */
    public int markRead(Long uid, ReadReq req) {
        boolean all = req != null && Boolean.TRUE.equals(req.getAll());
        List<Long> ids = req == null ? null : req.getIds();
        if (!all && (ids == null || ids.isEmpty())) {
            throw new BizException(400, "请指定要标记已读的通知");
        }
        LambdaUpdateWrapper<Notification> uw = new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, uid)
                .isNull(Notification::getReadAt)
                .set(Notification::getReadAt, LocalDateTime.now());
        if (!all) {
            uw.in(Notification::getId, ids);
        }
        return notificationMapper.update(null, uw);
    }

    /** 每天清理 30 天前的历史，避免无限增长 */
    @Scheduled(cron = "0 30 3 * * *")
    @SchedulerLock(name = "cleanupNotifications", lockAtMostFor = "PT10M")
    public void cleanup() {
        notificationMapper.delete(new LambdaQueryWrapper<Notification>()
                .lt(Notification::getCreatedAt, LocalDateTime.now().minusDays(KEEP_DAYS)));
    }

    private Map<String, Object> parse(String payload) {
        if (payload == null || payload.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(payload, MAP_TYPE);
        } catch (Exception e) {
            return Map.of();
        }
    }
}
