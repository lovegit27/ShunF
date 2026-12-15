package com.shunlu.dto;

import lombok.Data;

@Data
public class ThanksReq {

    /** 感谢 / 点赞 / 请喝奶茶 */
    private String type;

    /** 一句话留言，可空 */
    private String message;
}
