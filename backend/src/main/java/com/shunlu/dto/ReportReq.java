package com.shunlu.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReportReq {

    @NotNull(message = "请选择要举报的订单")
    private Long orderId;

    /** 爽约 / 骚扰 / 虚假信息 / 其他 */
    @Size(max = 20, message = "举报理由不正确")
    private String reason;

    /** 补充说明，可空 */
    @Size(max = 200, message = "补充说明最多 200 个字")
    private String detail;
}
