package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 推送历史：每条业务推送先落库再发 WebSocket，离线用户回来也能看到。
 */
@Data
@TableName("notifications")
public class Notification {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 接收人 */
    private Long userId;

    /** order.new / order.accepted / ... / invite.new / thanks.new / friend.new */
    private String type;

    /** 事件 data 的 JSON 原文 */
    @JsonIgnore
    private String payload;

    /** 为空表示未读 */
    private LocalDateTime readAt;

    private LocalDateTime createdAt;

    // ---------- 展示字段，不落库 ----------

    @TableField(exist = false)
    private Map<String, Object> data;
}
