package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 爽约记录：接单后取消（下单方 / 顺路方）都记一次，连续多次限制发单接单。
 */
@Data
@TableName("no_shows")
public class NoShow {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 爽约方 */
    private Long userId;

    private Long orderId;

    /** buyer / runner */
    private String role;

    private String reason;

    private LocalDateTime createdAt;
}
