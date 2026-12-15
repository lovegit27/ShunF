package com.shunlu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PostOrderReq {

    @NotNull(message = "请选择档口")
    private Long stallId;

    @NotBlank(message = "请填写菜品")
    @Size(max = 255, message = "菜品最多 255 个字")
    private String items;

    @NotNull(message = "请填写预估饭钱")
    @DecimalMin(value = "0", message = "预估饭钱不能为负数")
    @Digits(integer = 8, fraction = 2, message = "预估饭钱格式不正确")
    private BigDecimal estPrice;

    @DecimalMin(value = "0", message = "小费不能为负数")
    @Digits(integer = 8, fraction = 2, message = "小费格式不正确")
    private BigDecimal tip;

    /** 送达宿舍号，留空则用当前用户宿舍 */
    @Pattern(regexp = "^\\s*$|^\\d{3,5}$", message = "宿舍号格式不正确，如 512")
    private String room;

    @Size(max = 10, message = "期望时间不能超过 10 个字符")
    @Pattern(regexp = "^\\s*$|^([01]\\d|2[0-3]):[0-5]\\d$", message = "期望时间格式为 HH:mm")
    private String expectTime;

    @Size(max = 255, message = "备注最多 255 个字")
    private String remark;

    /** 本单完成后是否向对方展示爱好 */
    private Boolean showTagsAfter;
}
