package com.shunlu.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ConfirmReq {

    /** 实付饭钱；不传则用预估饭钱 */
    private BigDecimal actualPrice;
}
