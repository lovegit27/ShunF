package com.shunlu.dto;

import lombok.Data;

import java.util.List;

/**
 * 统一分页响应：列表接口返回 items + total/page/size/hasMore。
 */
@Data
public class PageResp<T> {

    private List<T> items;
    private long total;
    private int page;
    private int size;
    private boolean hasMore;

    public static <T> PageResp<T> of(List<T> items, long total, int page, int size) {
        PageResp<T> resp = new PageResp<>();
        resp.items = items == null ? List.of() : items;
        resp.total = total;
        resp.page = page;
        resp.size = size;
        resp.hasMore = (long) page * size < total;
        return resp;
    }
}
