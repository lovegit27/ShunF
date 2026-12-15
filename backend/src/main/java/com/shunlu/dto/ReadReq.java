package com.shunlu.dto;

import lombok.Data;

import java.util.List;

@Data
public class ReadReq {

    /** true = 全部标记已读 */
    private Boolean all;

    /** 指定通知 id 标记已读 */
    private List<Long> ids;
}
