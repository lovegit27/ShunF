package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 邀约：带饭完成后由一方发起（开黑 / 健身 / 约饭 / 自习 / 其他）。
 */
@Data
@TableName("invites")
public class Invite {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long fromId;

    private Long toId;

    /** 从哪一单认识、发起的邀约 */
    private Long orderId;

    /** 开黑 / 健身 / 约饭 / 自习 / 其他 */
    private String type;

    private String message;

    /** 待回应 / 已接受 / 已婉拒 */
    private String status;

    private LocalDateTime createdAt;

    // ---------- 展示字段，不落库 ----------

    @TableField(exist = false)
    private String fromName;

    @TableField(exist = false)
    private String toName;

    @TableField(exist = false)
    private String stallName;

    @TableField(exist = false)
    private String canteen;
}
