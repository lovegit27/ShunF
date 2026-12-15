package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long buyerId;

    /** 下单方性别：仅同性可见，发单时由用户资料固化 */
    private String gender;

    /** 接单方；为空表示待接单 */
    private Long runnerId;

    private String building;

    /** 宿舍号，如 512；楼层由 room 首字符推导 */
    private String room;

    private Long stallId;

    private String items;

    private BigDecimal estPrice;

    private BigDecimal actualPrice;

    private BigDecimal tip;

    /** 期望送达时间，如 12:00 */
    private String expectTime;

    /** 待接单 / 已接单 / 已送达 / 已完成 / 已取消 */
    private String status;

    private String remark;

    /** 取消原因：内部记录，不对外展示 */
    @JsonIgnore
    private String cancelReason;

    private Boolean showTagsAfter;

    private LocalDateTime createdAt;

    private LocalDateTime acceptedAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime finishedAt;

    // ---------- 以下为联表展示字段，不落库 ----------

    @TableField(exist = false)
    private String buyerName;

    @TableField(exist = false)
    private String runnerName;

    @TableField(exist = false)
    private String stallName;

    @TableField(exist = false)
    private String canteen;
}
