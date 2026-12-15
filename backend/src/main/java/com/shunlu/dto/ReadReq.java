package com.shunlu.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ReadReq {

    /** true = 全部标记已读 */
    private Boolean all;

    /** 指定通知 id 标记已读 */
    @Size(max = 100, message = "一次最多标记 100 条通知")
    private List<Long> ids;
}
