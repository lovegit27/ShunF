package com.shunlu.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PostOrderReq {

    private Long stallId;
    private String items;
    private BigDecimal estPrice;
    private BigDecimal tip;

    /** 送达宿舍号，留空则用当前用户宿舍 */
    private String room;

    private String expectTime;
    private String remark;

    /** 本单完成后是否向对方展示爱好 */
    private Boolean showTagsAfter;
}
