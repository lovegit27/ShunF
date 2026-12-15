package com.shunlu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ConfirmReq {

    /** 实付饭钱；不传则用预估饭钱 */
    @DecimalMin(value = "0", message = "实付饭钱不能为负数")
    @Digits(integer = 8, fraction = 2, message = "实付饭钱格式不正确")
    private BigDecimal actualPrice;
}
