package com.shunlu.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelReq {

    /** 取消原因：内部记录，不对外展示 */
    @Size(max = 100, message = "取消原因最多 100 个字")
    private String reason;
}
