package com.shunlu.dto;

import lombok.Data;

@Data
public class ReportReq {

    private Long orderId;

    /** 爽约 / 骚扰 / 虚假信息 / 其他 */
    private String reason;

    /** 补充说明，可空 */
    private String detail;
}
