package com.shunlu.dto;

import com.shunlu.entity.Notification;
import lombok.Data;

import java.util.List;

@Data
public class NotificationsResp {

    /** 当前未读数（不限于本次返回的条数） */
    private long unreadCount;

    private List<Notification> notifications;
}
