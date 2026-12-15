package com.shunlu.dto;

import lombok.Data;

@Data
public class InviteReq {

    /** 从哪一单认识（破冰只从已完成的订单发起） */
    private Long orderId;

    /** 接收方；不传则取这一单的另一方 */
    private Long toId;

    /** 开黑 / 健身 / 约饭 / 自习 / 其他 */
    private String type;

    private String message;
}
