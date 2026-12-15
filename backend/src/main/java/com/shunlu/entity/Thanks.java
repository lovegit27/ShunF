package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 感谢 / 点赞 / 请喝奶茶 —— 替代评分，只做正面情感表达。
 */
@Data
@TableName("thanks")
public class Thanks {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    /** 感谢方 */
    private Long fromId;

    /** 被感谢方 */
    private Long toId;

    /** 感谢 / 点赞 / 请喝奶茶 */
    private String type;

    /** 一句话留言，可空 */
    private String message;

    private LocalDateTime createdAt;

    // ---------- 展示字段，不落库 ----------

    @TableField(exist = false)
    private String fromName;

    @TableField(exist = false)
    private String toName;
}
