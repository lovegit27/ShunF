package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友关系：邀约被接受，或完成带饭后双方互点感谢，即达成「结缘」。
 */
@Data
@TableName("friendships")
public class Friendship {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 约定 user_a &lt; user_b，避免重复建立 */
    private Long userA;

    private Long userB;

    /** 结缘来源订单 */
    private Long orderId;

    /** 结缘来源档口，如「一食堂 · 黄焖鸡米饭」 */
    private String stallName;

    private LocalDateTime createdAt;

    // ---------- 展示字段，不落库 ----------

    @TableField(exist = false)
    private Long partnerId;

    @TableField(exist = false)
    private String partnerName;
}
