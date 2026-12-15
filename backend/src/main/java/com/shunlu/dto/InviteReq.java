package com.shunlu.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class InviteReq {

    /** 从哪一单认识（破冰只从已完成的订单发起） */
    @NotNull(message = "请从带饭完成的订单发起邀约")
    private Long orderId;

    /** 接收方；不传则取这一单的另一方 */
    private Long toId;

    /** 开黑 / 健身 / 约饭 / 自习 / 其他 */
    @Size(max = 20, message = "邀约类型不正确")
    private String type;

    @Size(max = 200, message = "留言最多 200 个字")
    private String message;
}
