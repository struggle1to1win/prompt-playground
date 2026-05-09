package com.playground.common.exception;

public enum ErrorCode {

    // 1000-1999 通用错误
    SUCCESS(200, "success"),
    BAD_REQUEST(1000, "参数错误"),
    UNAUTHORIZED(1001, "未授权，请检查 API Key"),
    FORBIDDEN(1002, "无访问权限"),
    NOT_FOUND(1003, "资源不存在"),
    METHOD_NOT_ALLOWED(1004, "请求方法不允许"),
    CONFLICT(1005, "资源冲突"),
    INTERNAL_ERROR(1500, "系统内部错误"),
    SERVICE_UNAVAILABLE(1501, "服务暂不可用"),

    // 2000-2999 Provider 错误
    PROVIDER_UNAVAILABLE(2000, "Provider 不可用"),
    PROVIDER_TIMEOUT(2001, "Provider 调用超时"),
    PROVIDER_RESPONSE_ERROR(2002, "Provider 响应异常"),

    // 4000-4999 Chat 错误
    CHAT_STREAM_ERROR(4000, "流式响应异常"),
    CHAT_MODEL_NOT_FOUND(4001, "模型不存在");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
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
