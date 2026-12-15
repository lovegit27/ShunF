package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报：作用域为同性纠纷，理由含爽约 / 骚扰 / 虚假信息。
 */
@Data
@TableName("reports")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    /** 举报方 */
    private Long fromId;

    /** 被举报方 */
    private Long toId;

    /** 爽约 / 骚扰 / 虚假信息 / 其他 */
    private String reason;

    private String detail;

    private LocalDateTime createdAt;
}
