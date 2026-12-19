package com.apartment.common;

/**
 * 统一响应码。与论文 3.2.3 控制层设计的错误码保持一致。
 */
public enum ResultCode {

    SUCCESS(200, "成功"),
    BAD_REQUEST(400, "参数不合法"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有访问权限"),
    NOT_FOUND(404, "数据不存在"),
    CONFLICT(409, "业务状态冲突"),
    ERROR(500, "服务器内部错误");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
