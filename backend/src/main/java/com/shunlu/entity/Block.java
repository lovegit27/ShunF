package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 拉黑：被拉黑的人不再出现在我的公告板里，也不能接我的单 / 发起邀约。
 */
@Data
@TableName("blocks")
public class Block {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 发起拉黑的人 */
    private Long userId;

    /** 被拉黑的人 */
    private Long blockedId;

    private LocalDateTime createdAt;

    // ---------- 展示字段，不落库 ----------

    @TableField(exist = false)
    private String blockedName;

    @TableField(exist = false)
    private String blockedBuilding;
}
