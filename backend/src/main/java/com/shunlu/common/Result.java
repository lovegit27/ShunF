package com.shunlu.common;

import lombok.Data;

/**
 * 统一响应体：code=0 表示成功，非 0 表示失败。
 */
@Data
public class Result<T> {

    private int code;
    private String msg;
    private T data;

    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.code = 0;
        r.msg = "ok";
        r.data = data;
        return r;
    }

    public static Result<Void> ok() {
        Result<Void> r = new Result<>();
        r.code = 0;
        r.msg = "ok";
        return r;
    }

    public static <T> Result<T> fail(int code, String msg) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        return r;
    }
}
