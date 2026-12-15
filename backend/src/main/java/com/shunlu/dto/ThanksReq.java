package com.shunlu.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ThanksReq {

    /** 感谢 / 点赞 / 请喝奶茶 */
    @Size(max = 20, message = "感谢类型不正确")
    private String type;

    /** 一句话留言，可空 */
    @Size(max = 200, message = "留言最多 200 个字")
    private String message;
}
