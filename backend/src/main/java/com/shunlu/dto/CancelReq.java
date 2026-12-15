package com.shunlu.dto;

import lombok.Data;

@Data
public class CancelReq {

    /** 取消原因：内部记录，不对外展示 */
    private String reason;
}
