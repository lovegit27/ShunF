package com.shunlu.common;

/**
 * 业务异常：由全局异常处理器转换为 Result.fail(code, msg)。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(int code, String msg) {
        super(msg);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
