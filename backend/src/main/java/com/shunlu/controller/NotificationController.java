package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.dto.NotificationsResp;
import com.shunlu.dto.ReadReq;
import com.shunlu.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 通知中心：推送历史、未读数、标记已读。
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** 最近通知 + 未读数；limit 默认 50，最大 100 */
    @GetMapping("/mine")
    public Result<NotificationsResp> mine(@RequestAttribute("uid") Long uid,
                                          @RequestParam(required = false) Integer limit) {
        return Result.ok(notificationService.list(uid, limit));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount(@RequestAttribute("uid") Long uid) {
        return Result.ok(Map.of("count", notificationService.unreadCount(uid)));
    }

    /** {all:true} 全部已读，或 {ids:[...]} 指定通知已读 */
    @PostMapping("/read")
    public Result<Map<String, Object>> read(@RequestAttribute("uid") Long uid,
                                            @Valid @RequestBody ReadReq req) {
        int updated = notificationService.markRead(uid, req);
        return Result.ok(Map.of("updated", updated));
    }
}
