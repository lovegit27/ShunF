package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("stalls")
public class Stall {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 食堂，如 一食堂 */
    private String canteen;

    /** 档口名，如 麻辣香锅 */
    private String name;

    private String category;

    private BigDecimal avgPrice;
}
